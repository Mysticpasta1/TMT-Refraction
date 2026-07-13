package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The Photonic Constructor. Holds a 16×16×16 blueprint whose cells each name a specific block
 * (assigned in the client grid editor from the blocks stocked in the builder's 27-slot inventory)
 * and places them — consuming matching items — while it receives a strong <b>pink</b> ("place")
 * beam from any side. Placement runs left→right (x), then front→back (z), then bottom→top (layer).
 *
 * <p>Builders are connectable: adjacent builders with the same orientation form a group whose
 * regions tile from the group's anchor corner, so an n×n×n bank of builders raises one contiguous
 * (16·n)³ build. An active builder also shares its beam trigger with its neighbours (with decay),
 * so a single beam drives the whole bank.</p>
 */
public class TileBuilder extends MultipleBeamTile {

	public static final int SIZE = 16;
	/** Ticks between block placements while powered. */
	private static final int BUILD_INTERVAL = 4;
	/** Trigger strength given by a pink beam; propagates to neighbours at strength - 1. */
	private static final int POWER_FULL = 17;
	/** Safety cap on group flood-fill (a 4×4×4 bank). */
	private static final int MAX_GROUP = 64;

	/** Base material slots of a lone builder; a full n³ cube bank exposes n times as many. */
	public static final int BASE_INV_SIZE = 27;
	/** Largest supported cube bank (3×3×3). */
	public static final int MAX_CUBE = 3;

	/**
	 * Blueprint: [layer][x][z] -> block state to place, or null for empty. Sized {@link #SIZE}³ for
	 * a lone builder; a cube bank's anchor holds a full-resolution 32³/64³ grid (see
	 * {@link #desiredGridSize()}) — the array is (re)sized by the editor save packet and NBT load.
	 */
	public BlockState[][][] grid = new BlockState[SIZE][SIZE][SIZE];
	/**
	 * Physically always sized for the largest bank so slots never vanish when a group changes;
	 * only the first {@link #activeInventorySize()} slots are reachable (GUI, pipes, building).
	 */
	public final SimpleContainer inventory = new SimpleContainer(BASE_INV_SIZE * MAX_CUBE);
	/** Whether the client renders the ghost preview of the blueprint. */
	public boolean preview = true;
	/**
	 * A named random pool instance. Any number can exist side by side: R pools roll a random
	 * block but keep the painted facing; RD pools additionally roll a random facing from their own
	 * direction mask. Cells reference a pool by {@link #id}.
	 */
	public static final class RandomPool {
		public final byte id;
		/** true = RD (random block + direction), false = R (random block only). */
		public final boolean dir;
		/** Directions this RD pool may roll (bits 0-5 = D/U/N/S/W/E). */
		public byte dirMask = 0x3F;
		public final List<Block> blocks = new ArrayList<>();

		public RandomPool(byte id, boolean dir) {
			this.id = id;
			this.dir = dir;
		}
	}

	/** All random pools on this builder. */
	public final List<RandomPool> pools = new ArrayList<>();
	/** Pool reference per cell: 0 = fixed (not random), otherwise a {@link RandomPool#id}. */
	public byte[][][] cellPool = new byte[SIZE][SIZE][SIZE];
	/**
	 * Optional per-cell data, null for plain cells. Sign cells carry block-entity NBT (e.g.
	 * {@code front_text}) merged into the placed block. Item-frame cells are an AIR grid state plus
	 * a tag with {@code entity} (frame entity id), {@code facing} and an optional {@code item}.
	 */
	public CompoundTag[][][] cellNbt = new CompoundTag[SIZE][SIZE][SIZE];

	/**
	 * Preview-only cell tag: the {@link Direction} ordinal a Create chain conveyor's chain port
	 * points. The conveyor block carries no facing property — which way a chain leaves it is decided
	 * by where a chain is attached, and that is block-entity data a blueprint cannot hold (a
	 * connection lives on <em>both</em> conveyors, and Create prunes any it can't validate). So the
	 * painted facing exists for the previews alone and is stripped before anything is placed — see
	 * {@link #strippedCellData}.
	 */
	public static final String CHAIN_FACING = "chain_facing";

	/** Create's chain conveyor, matched by id so this never loads (or needs) a Create class. */
	public static boolean isChainConveyor(BlockState state) {
		ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
		return key != null && key.getNamespace().equals("create") && key.getPath().equals("chain_conveyor");
	}

	/**
	 * Cell data with the preview-only tags removed — what placement is allowed to see. Anything
	 * merged into a placed block must survive a save/load round trip of that block, or the
	 * satisfied-check ({@link #cellDataMatches}) will never match and an armed build re-places the
	 * cell forever.
	 */
	@Nullable
	private static CompoundTag strippedCellData(@Nullable CompoundTag data) {
		if (data == null || !data.contains(CHAIN_FACING)) return data;
		CompoundTag copy = data.copy();
		copy.remove(CHAIN_FACING);
		return copy.isEmpty() ? null : copy;
	}

	/** GUI view state: last edited layer, zoom, and pan offset. Persisted so the editor reopens where you left off. */
	public int guiLayer = 0;
	public float guiZoom = 1.0f;
	public int guiPanX = 0, guiPanY = 0;

	/** Connectable trigger: >0 means "build this tick"; refreshed by beams and neighbours. */
	private int power;
	/**
	 * Latched when the GUI saves a blueprint into this tile. Saving is an edit, not a build order:
	 * a trigger already held at that moment (a pink beam parked on the bank's front, a redstone
	 * line left on) must fall silent — including power still drifting in from bank members it
	 * powered — before a signal can start a build again. A confirm-armed build ("Build and close")
	 * is unaffected. See {@link #serverTick}.
	 */
	private boolean awaitFreshTrigger = false;
	private int buildCooldown;
	/** Linear blueprint-cell index the build scan resumes from (progress cursor, not saved). */
	private int buildCursor;
	/**
	 * Armed state: when true the builder builds without a pink beam (armed by the GUI "Confirm
	 * Build" button, or while a redstone signal is held on any side). Persisted so a build in
	 * progress survives a reload; it auto-clears once the blueprint is exhausted.
	 */
	private boolean armed = false;
	/** World positions placed by the current/last armed build, so a fresh "Build & close" can undo it. */
	private final List<BlockPos> placed = new ArrayList<>();
	/** Cells where the current/last armed build put an entity (frame, painting, end crystal), so dismantling can remove it. */
	private final List<BlockPos> placedFrames = new ArrayList<>();
	/** Rolling history of blueprints replaced by a save/build, newest last (capped per tier). */
	private final List<Backup> backups = new ArrayList<>();
	/** Client mirror of the server-side backup count (synced via the update tag, never persisted). */
	public int clientBackupCount = 0;

	/** An immutable snapshot of a blueprint, used for the previous-build backup history. */
	private static final class Backup {
		final BlockState[][][] grid;
		final byte[][][] cellPool;
		final CompoundTag[][][] cellNbt;

		Backup(BlockState[][][] g, byte[][][] c, CompoundTag[][][] n3) {
			int n = g.length;
			grid = new BlockState[n][n][n];
			cellPool = new byte[n][n][n];
			cellNbt = new CompoundTag[n][n][n];
			for (int i = 0; i < n; i++)
				for (int j = 0; j < n; j++) {
					System.arraycopy(g[i][j], 0, grid[i][j], 0, n);
					System.arraycopy(c[i][j], 0, cellPool[i][j], 0, n);
					for (int k = 0; k < n; k++)
						if (n3 != null && n3[i][j][k] != null) cellNbt[i][j][k] = n3[i][j][k].copy();
				}
		}
	}

	@Nullable
	private GroupShape cachedShape;
	/** Game time the cached shape expires; also cleared eagerly when a neighbour changes. */
	private long shapeExpiry;

	/**
	 * Pipes always talk to the group's shared (anchor) inventory, bounded to the active slot
	 * count; the delegation is resolved per call so the cached LazyOptional stays valid across
	 * group changes.
	 */
	private final LazyOptional<net.minecraftforge.items.IItemHandler> inventoryCap =
			LazyOptional.of(() -> new net.minecraftforge.items.IItemHandler() {
				private InvWrapper target() {
					return new InvWrapper(groupInventory());
				}

				@Override
				public int getSlots() {
					return activeInventorySize();
				}

				@Nonnull
				@Override
				public ItemStack getStackInSlot(int slot) {
					return slot < getSlots() ? target().getStackInSlot(slot) : ItemStack.EMPTY;
				}

				@Nonnull
				@Override
				public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
					return slot < getSlots() ? target().insertItem(slot, stack, simulate) : stack;
				}

				@Nonnull
				@Override
				public ItemStack extractItem(int slot, int amount, boolean simulate) {
					return slot < getSlots() ? target().extractItem(slot, amount, simulate) : ItemStack.EMPTY;
				}

				@Override
				public int getSlotLimit(int slot) {
					return 64;
				}

				@Override
				public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
					return true;
				}
			});

	public TileBuilder(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BUILDER.get(), pos, state);
		// Pushing to clients keeps the editor's material palette (read from the client TE's
		// inventory) in step with items added via the GUI/pipes without waiting for a chunk re-sync.
		inventory.addListener(c -> {
			setChanged();
			sync();
		});
	}

	// ─── Geometry ─────────────────────────────────────────────────────────────

	/** The horizontal direction the build region extends in (behind the builder's front). */
	public Direction buildDirection() {
		BlockState state = getBlockState();
		Direction facing = state.hasProperty(BlockStateProperties.FACING)
				? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;
		Direction back = facing.getOpposite();
		return back.getAxis().isHorizontal() ? back : Direction.NORTH;
	}

	/**
	 * The connected group's geometry: anchor (lexicographically smallest member), bounding box,
	 * and — when the members form an exact 2³ or 3³ cube — the cube's edge length ({@code cube},
	 * 0 otherwise). Every member computes the same shape, so behaviour is consistent group-wide.
	 */
	public record GroupShape(BlockPos anchor, BlockPos min, BlockPos max, int cube, int members, Set<BlockPos> positions) {
	}

	/**
	 * Flood-fills adjacent builders (any facing — placement direction shouldn't silently split a
	 * bank; the anchor's facing decides the group's build direction) and classifies the group.
	 * Cached for 2s of game time and invalidated eagerly when a neighbouring block changes.
	 */
	public GroupShape groupShape() {
		if (level == null) return new GroupShape(worldPosition, worldPosition, worldPosition, 0, 1, Set.of(worldPosition));
		if (cachedShape != null && level.getGameTime() < shapeExpiry) return cachedShape;

		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		seen.add(worldPosition);
		queue.add(worldPosition);
		BlockPos best = worldPosition;
		int minX = worldPosition.getX(), minY = worldPosition.getY(), minZ = worldPosition.getZ();
		int maxX = minX, maxY = minY, maxZ = minZ;
		while (!queue.isEmpty() && seen.size() <= MAX_GROUP) {
			BlockPos cur = queue.poll();
			if (cur.compareTo(best) < 0) best = cur;
			minX = Math.min(minX, cur.getX());
			minY = Math.min(minY, cur.getY());
			minZ = Math.min(minZ, cur.getZ());
			maxX = Math.max(maxX, cur.getX());
			maxY = Math.max(maxY, cur.getY());
			maxZ = Math.max(maxZ, cur.getZ());
			for (Direction d : Direction.values()) {
				BlockPos next = cur.relative(d);
				if (seen.contains(next)) continue;
				if (level.getBlockEntity(next) instanceof TileBuilder) {
					seen.add(next);
					queue.add(next);
				}
			}
		}
		int nx = maxX - minX + 1, ny = maxY - minY + 1, nz = maxZ - minZ + 1;
		int cube = (nx == ny && ny == nz && nx >= 2 && nx <= MAX_CUBE && seen.size() == nx * nx * nx) ? nx : 0;
		cachedShape = new GroupShape(best, new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ), cube, seen.size(), new HashSet<>(seen));
		shapeExpiry = level.getGameTime() + 40;
		return cachedShape;
	}

	/** Drops the cached group shape; called when a neighbouring block changes. */
	public void invalidateGroupShape() {
		cachedShape = null;
	}

	/** The direction the group's build region extends in — always the anchor's facing. */
	public Direction groupDirection() {
		if (level != null) {
			BlockPos anchor = groupAnchor();
			if (!anchor.equals(worldPosition) && level.getBlockEntity(anchor) instanceof TileBuilder anchorTile)
				return anchorTile.buildDirection();
		}
		return buildDirection();
	}

	/**
	 * Anchor of this builder's group: the lexicographically smallest position among all connected
	 * builders that share this build direction. Every group member agrees on it, so the members'
	 * regions tile instead of overlapping.
	 */
	public BlockPos groupAnchor() {
		return groupShape().anchor();
	}

	/** Edge length of the bank when it forms a full 2³/3³ cube, else 0. */
	public int groupCube() {
		return groupShape().cube();
	}

	/**
	 * Canvas multiplier of the bank: a full n³ cube acts as one giant builder with a full-resolution
	 * 16·2^(n-1) blueprint — 32³ for a 2³ bank, 64³ for a 3³ bank.
	 */
	public int buildScale() {
		int cube = groupCube();
		return cube == 0 ? 1 : 1 << (cube - 1);
	}

	/** Edge length of the blueprint this builder should offer (16, 32 or 64). */
	public int desiredGridSize() {
		return SIZE * buildScale();
	}

	/** Edge length of the currently allocated blueprint array. */
	public int gridSize() {
		return grid.length;
	}

	/** Replaces the blueprint wholesale (editor save); array size defines the new grid size. */
	public void setGridData(BlockState[][][] newGrid, byte[][][] newCellPool, @Nullable CompoundTag[][][] newCellNbt) {
		pushBackup();
		grid = newGrid;
		cellPool = newCellPool;
		int n = newGrid.length;
		cellNbt = newCellNbt != null ? newCellNbt : new CompoundTag[n][n][n];
		buildCursor = 0;
		// Saving must never start the build itself: kill any trigger decay still ticking down and
		// demand a fresh signal edge (or an explicit "Build and close") before anything is placed.
		power = 0;
		awaitFreshTrigger = true;
	}

	/** Backup capacity: 3 per builder tier (lone builder, 2³ bank, 3³ bank → 3 / 6 / 9). */
	public int maxBackups() {
		return 3 * Math.max(1, groupCube());
	}

	/** Snapshots the current blueprint into the previous-build history before it's overwritten. */
	private void pushBackup() {
		if (grid == null) return;
		backups.add(new Backup(grid, cellPool, cellNbt));
		while (backups.size() > maxBackups()) backups.remove(0);
	}

	/**
	 * Restores a previous blueprint by chronological index: 0 = oldest held backup, highest =
	 * newest. (The list is capped per tier; when full the oldest drops off and everything shifts
	 * down, so the newest always sits in the last slot.) Returns false if out of range.
	 */
	public boolean restoreBackup(int index) {
		if (index < 0 || index >= backups.size()) return false;
		// Swapping the blueprint is an edit like saving one: it must never start a build under a
		// trigger that was already held.
		power = 0;
		awaitFreshTrigger = true;
		Backup b = backups.get(index);
		int n = b.grid.length;
		grid = new BlockState[n][n][n];
		cellPool = new byte[n][n][n];
		cellNbt = new CompoundTag[n][n][n];
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++) {
				System.arraycopy(b.grid[i][j], 0, grid[i][j], 0, n);
				System.arraycopy(b.cellPool[i][j], 0, cellPool[i][j], 0, n);
				for (int k = 0; k < n; k++)
					if (b.cellNbt[i][j][k] != null) cellNbt[i][j][k] = b.cellNbt[i][j][k].copy();
			}
		buildCursor = 0;
		setChanged();
		sync();
		return true;
	}

	/** Number of previous-build backups held (for UI display). */
	public int backupCount() {
		return backups.size();
	}

	/** Slots usable by the GUI, pipes and the build: 27 alone, 54 in a 2³ bank, 81 in a 3³ bank. */
	public int activeInventorySize() {
		int cube = groupCube();
		return BASE_INV_SIZE * Math.max(1, cube);
	}

	/**
	 * The container the group works out of: the anchor's for a cube bank (one shared, expanded
	 * inventory for the whole machine), this builder's own otherwise.
	 */
	public SimpleContainer groupInventory() {
		if (level != null && groupCube() >= 2
				&& level.getBlockEntity(groupAnchor()) instanceof TileBuilder anchor)
			return anchor.inventory;
		return inventory;
	}

	/**
	 * World position of blueprint cell (layer, x, z): {@code layer} is height, {@code z} depth into
	 * the region (row 0 nearest the builders), {@code x} left→right looking into the region. The
	 * cell indices are extended by this builder's offset from the group anchor (×16, measured in
	 * the region's local axes), which is what makes grouped builders' regions tile into one volume.
	 *
	 * <p>For a full n³ cube bank the group instead behaves as one builder with a full-resolution
	 * (16·2^(n-1))³ blueprint on the anchor: cell indices span that larger canvas one world block
	 * each — the region sits behind the bank's back face, bottom at the bank's bottom layer,
	 * roughly centred on the bank.</p>
	 */
	public BlockPos cellPos(int layer, int x, int z) {
		Direction depth = groupDirection();
		Direction right = depth.getClockWise();
		GroupShape shape = groupShape();
		if (shape.cube() >= 2) {
			int region = SIZE * (1 << (shape.cube() - 1));
			int n = shape.cube();
			// Bank corner on the back face (extreme along depth) at the right-axis minimum.
			int cx = depth.getStepX() > 0 ? shape.max().getX()
					: depth.getStepX() < 0 ? shape.min().getX()
					: right.getStepX() > 0 ? shape.min().getX() : shape.max().getX();
			int cz = depth.getStepZ() > 0 ? shape.max().getZ()
					: depth.getStepZ() < 0 ? shape.min().getZ()
					: right.getStepZ() > 0 ? shape.min().getZ() : shape.max().getZ();
			return new BlockPos(cx, shape.min().getY(), cz)
					.above(layer)
					.relative(depth, z + 1)
					.relative(right, x + (n - region) / 2);
		}
		BlockPos anchor = shape.anchor();
		Vec3i rel = worldPosition.subtract(anchor);
		int dUp = rel.getY();
		int dDepth = rel.getX() * depth.getStepX() + rel.getZ() * depth.getStepZ();
		int dRight = rel.getX() * right.getStepX() + rel.getZ() * right.getStepZ();
		return anchor.above(layer + dUp * SIZE)
				.relative(depth, z + dDepth * SIZE + 1)
				.relative(right, x + dRight * SIZE - SIZE / 2);
	}

	private static boolean isPink(Color color) {
		return Math.abs(color.getRed() - Color.PINK.getRed()) <= 12
				&& Math.abs(color.getGreen() - Color.PINK.getGreen()) <= 12
				&& Math.abs(color.getBlue() - Color.PINK.getBlue()) <= 12;
	}

	/** The bank's front (facing) direction — the anchor's facing, which all members build from. */
	private Direction groupFront() {
		BlockPos anchor = groupAnchor();
		if (level != null && level.getBlockEntity(anchor) instanceof TileBuilder a) {
			BlockState s = a.getBlockState();
			if (s.hasProperty(BlockStateProperties.FACING)) return s.getValue(BlockStateProperties.FACING);
		}
		return buildDirection().getOpposite();
	}

	/** True if the beam actually struck the given block face (its trace hit that face). */
	private static boolean hitsFace(Beam b, Direction face) {
		if (!(b.trace instanceof net.minecraft.world.phys.BlockHitResult hr)) return false;
		return hr.getDirection() == face;
	}

	// ─── Ticking ──────────────────────────────────────────────────────────────

	@Override
	public void serverTick() {
		super.serverTick();
		if (level == null || level.isClientSide) return;

		// Keep the FORMED / CONNECTED / facing-flag state props in sync with the neighbourhood.
		// FORMED hides the member models and hands rendering to the anchor's giant-model renderer;
		// CONNECTED and the six direction flags drive the hollow-shell block model. Checked on a
		// slow cadence; the shape cache is invalidated eagerly by neighbour changes, so this converges fast.
		if (level.getGameTime() % 10 == 0) {
			BlockState state = getBlockState();
			boolean formed = groupCube() >= 2;
			boolean n = level.getBlockEntity(worldPosition.north()) instanceof TileBuilder;
			boolean s = level.getBlockEntity(worldPosition.south()) instanceof TileBuilder;
			boolean e = level.getBlockEntity(worldPosition.east()) instanceof TileBuilder;
			boolean w = level.getBlockEntity(worldPosition.west()) instanceof TileBuilder;
			boolean u = level.getBlockEntity(worldPosition.above()) instanceof TileBuilder;
			boolean d = level.getBlockEntity(worldPosition.below()) instanceof TileBuilder;
			boolean connected = n || s || e || w || u || d;

			BlockState update = state;
			BB:
			{
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.FORMED) != formed)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.FORMED, formed);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.CONNECTED) != connected)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.CONNECTED, connected);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.NORTH) != n)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.NORTH, n);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.SOUTH) != s)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.SOUTH, s);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.EAST) != e)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.EAST, e);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.WEST) != w)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.WEST, w);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.UP) != u)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.UP, u);
				if (update.getValue(com.teamwizardry.refraction.common.block.BlockBuilder.DOWN) != d)
					update = update.setValue(com.teamwizardry.refraction.common.block.BlockBuilder.DOWN, d);
			}
			if (update != state) level.setBlockAndUpdate(worldPosition, update);
		}

		// Power comes from pink "place" beams (EffectPlace) hitting the bank's FRONT face. The
		// requirement is the front-face area: a lone builder needs 1, a 2³ bank needs 2² = 4, and a
		// 3³ bank needs 3² = 9 — one beam per front-facing builder. Only beams that strike the
		// group's front (facing) face count; internal/back/side hits don't power it.
		int cube = groupCube();
		int required = cube <= 0 ? 1 : cube * cube;
		Direction front = groupFront();
		int pinkFront = 0;
		for (BlockPos p : groupShape().positions()) {
			if (level.getBlockEntity(p) instanceof TileBuilder m) {
				for (Beam b : m.inputBeams.keySet()) {
					if (b.getAlpha() >= 64 && isPink(b.getColor()) && hitsFace(b, front)) pinkFront++;
				}
			}
		}
		// Redstone requirement: a signal on any side also powers the builder (an alternative to a
		// beam or the GUI "Confirm Build" button), so it builds only while the signal is held.
		boolean triggered = pinkFront >= required || level.getBestNeighborSignal(worldPosition) > 0;

		if (awaitFreshTrigger) {
			// The blueprint was just saved/restored: a trigger held over that edit is spent, not a
			// build order. Wait for full silence — the source gone AND no power still drifting in
			// from members it powered before the latch — then a fresh signal builds as always.
			if (!triggered && power <= 0) awaitFreshTrigger = false;
			else power = 0;
		} else if (triggered) {
			power = POWER_FULL;
		}

		if (power <= 0 && !armed) return;

		// Connectable: share the trigger with adjacent builders (decaying so loops drain).
		for (Direction dir : Direction.values()) {
			BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
			if (be instanceof TileBuilder neighbour && neighbour.power < power - 1)
				neighbour.power = power - 1;
		}

		if (--buildCooldown <= 0) {
			buildCooldown = BUILD_INTERVAL;
			int placed = placeNextBlock();
			// A confirm-armed build stops once it has nothing left to place (complete or out of stock).
			if (armed && placed == 0) disarm();
		}
		power--;
	}

	/**
	 * Places the next blueprint block in build order — x (left→right), then z (front→back), then
	 * layer (bottom→top) — consuming a matching block item from the inventory. Cells whose material
	 * is out of stock are skipped so the rest of the build can continue.
	 *
	 * <p>Cells referencing an R pool roll a random block from that pool at placement time, keeping
	 * the painted facing; cells referencing an RD pool also roll a random facing from the pool's
	 * direction mask. Rolls happen fresh per placement so every build comes out different.</p>
	 */
	/** @return the number of blocks placed this call (0 = nothing placeable). */
	private int placeNextBlock() {
		if (grid == null) return 0;
		int scale = buildScale();
		// A cube bank is one machine: only the anchor builds, from its full-resolution grid.
		if (scale > 1 && !worldPosition.equals(groupAnchor())) return 0;

		// The painted canvas may be smaller than the bank's region (e.g. painted before the bank
		// grew) — build what exists. Bigger banks place proportionally more blocks per interval so
		// a 64³ build doesn't take days.
		int span = Math.min(gridSize(), desiredGridSize());
		int cells = span * span * span;
		int quota = scale * scale * scale;
		int placed = 0;
		for (int step = 0; step < cells; step++) {
			int idx = (buildCursor + step) % cells;
			int layer = idx / (span * span);
			int z = (idx / span) % span;
			int x = idx % span;
			BlockState want = grid[layer][x][z];
			if (want == null) continue;
			// Secondary parts of multi-cell blocks (door tops, bed heads) go down with their base.
			if (isSecondaryState(want)) continue;
			if (placeBlock(layer, x, z, want) == PLACED) {
				// Resume here next interval — an in-progress build never rescans the whole region.
				buildCursor = idx;
				if (++placed >= quota) return placed;
			}
		}
		if (placed > 0) return placed;
		// Nothing placeable anywhere (complete or out of stock): back off so a powered-but-idle
		// bank doesn't rescan the (possibly 64³) region every few ticks.
		buildCursor = 0;
		buildCooldown = 100;
		return 0;
	}

	/** Arms the build so it proceeds without a beam (GUI "Confirm Build" button). */
	public void armBuild() {
		armed = true;
		buildCursor = 0;
		buildCooldown = BUILD_INTERVAL;
		setChanged();
		sync();
	}

	/** Cancels a confirm-armed build (also auto-cleared when the blueprint is exhausted). */
	public void disarm() {
		if (armed) {
			armed = false;
			setChanged();
			sync();
		}
	}

	/**
	 * Removes every block from the previous armed build and refunds one item of each back into the
	 * (group) inventory. Used by the GUI "Build & close" so rebuilding a changed blueprint first
	 * tears down the old structure instead of leaving it behind or fighting existing blocks.
	 */
	public void dismantle() {
		if (level == null) return;
		SimpleContainer inv = groupInventory();
		// Tear down in the reverse of build order: build runs left→right, front→back, bottom→top,
		// so dismantling walks top→bottom, right→left, back→front — the opposite of building it.
		for (int i = placed.size() - 1; i >= 0; i--) {
			BlockPos p = placed.get(i);
			if (!level.isLoaded(p)) continue;
			BlockState s = level.getBlockState(p);
			if (s.isAir()) continue;
			Block block = s.getBlock();
			if (block == getBlockState().getBlock()) continue; // never dismantle a builder block
			// Multi-cell blocks record every part in `placed` but only cost one item, so only the
			// base part refunds; the secondary parts just get cleared.
			if (!isSecondaryState(s)) refund(inv, new ItemStack(block, 1), p);
			level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
		}
		placed.clear();
		for (int i = placedFrames.size() - 1; i >= 0; i--) {
			BlockPos p = placedFrames.get(i);
			if (!level.isLoaded(p)) continue;
			for (net.minecraft.world.entity.decoration.HangingEntity hung
					: level.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new AABB(p))) {
				if (hung instanceof ItemFrame frame) {
					ItemStack held = frame.getItem();
					if (!held.isEmpty()) refund(inv, held.copy(), p);
					refund(inv, new ItemStack(frame instanceof GlowItemFrame ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME), p);
				} else if (hung instanceof net.minecraft.world.entity.decoration.Painting) {
					refund(inv, new ItemStack(Items.PAINTING), p);
				} else {
					continue;
				}
				hung.discard();
			}
			// End crystals stood by the build share the frame ledger but aren't hanging entities.
			for (var crystal : level.getEntitiesOfClass(
					net.minecraft.world.entity.boss.enderdragon.EndCrystal.class, new AABB(p))) {
				refund(inv, new ItemStack(Items.END_CRYSTAL), p);
				crystal.discard();
			}
		}
		placedFrames.clear();
		setChanged();
		sync();
	}

	/** Returns a stack to the (group) inventory, dropping in-world whatever doesn't fit. */
	private void refund(SimpleContainer inv, ItemStack stack, BlockPos p) {
		ItemStack leftover = inv.addItem(stack);
		if (!leftover.isEmpty())
			level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
					level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, leftover));
	}

	/** True while a confirm-armed build is in progress. */
	public boolean isArmed() {
		return armed;
	}

	/** A cell the build actually changed this call — the only outcome that counts as progress. */
	private static final int PLACED = 1;
	/** A cell that needs nothing: already correct, or reserved by a neighbouring multi-cell block. */
	private static final int SATISFIED = 2;
	/** A cell that could not be built: out of stock, or something is in the way. */
	private static final int BLOCKED = 0;

	/**
	 * Places blueprint cell (layer, x, z) if the spot is free and a matching item is stocked.
	 *
	 * <p>Distinguishing {@link #PLACED} from {@link #SATISFIED} is what lets an armed build finish:
	 * a completed structure reports every cell as satisfied, so the build disarms instead of
	 * "placing" the same blocks forever.</p>
	 */
	private int placeBlock(int layer, int x, int z, BlockState want) {
		BlockPos target = cellPos(layer, x, z);
		if (!level.isLoaded(target)) return BLOCKED;

		CompoundTag data = strippedCellData(cellNbt != null ? cellNbt[layer][x][z] : null);

		// If the target already holds the desired block (and matching cell data), leave it be: a
		// block shouldn't be torn out and re-placed (and re-consumed) every scan. Matching on block
		// type — not exact state — also stops state-mutating blocks (redstone wire, repeaters…) that
		// re-wire themselves on placement from being re-placed in an endless loop.
		if (!want.isAir() && level.getBlockState(target).getBlock() == want.getBlock() && cellDataMatches(target, data))
			return SATISFIED;

		if (!level.getBlockState(target).canBeReplaced()) return BLOCKED;

		// AIR grid cells are entity markers (item frames / paintings / end crystals) or reservations
		// held by a neighbouring multi-cell block: no block, just an entity put at the cell (or
		// nothing to do). A bare AIR state (painted via the Replace toggle) clears whatever block is there.
		if (want.isAir()) {
			if (data == null) {
				if (level.getBlockState(target).isAir()) return SATISFIED;
				level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
				return PLACED;
			}
			if (data.getBoolean("occupied")) return SATISFIED; // filled by its owner; nothing to place
			if (!data.contains("entity")) return BLOCKED;
			String entity = data.getString("entity");
			boolean hung = entity.contains("painting") ? placePainting(target, data)
					: entity.contains("end_crystal") ? placeEndCrystal(target)
					: placeItemFrame(target, data);
			return hung ? PLACED : BLOCKED;
		}

		RandomPool pool = getPool(cellPool[layer][x][z]);
		if (pool != null && !pool.blocks.isEmpty()) {
			// Roll the pool from a random start; fall through to stocked entries only.
			int poolSize = pool.blocks.size();
			int startIdx = level.random.nextInt(poolSize);
			for (int n = 0; n < poolSize; n++) {
				Block choice = pool.blocks.get((startIdx + n) % poolSize);
				int slot = findStockedSlot(choice);
				if (slot < 0) continue;
				Direction dir = pool.dir ? randomPoolDirection(pool.dirMask) : extractDirection(want);
				BlockState place = applyDirection(choice.defaultBlockState(), dir);
				if (!companionsFree(target, place)) continue;
				placeAndConsume(target, place, slot, null);
				return PLACED;
			}
			return BLOCKED;
		}
		// A fluid cell is poured from a bucket, not placed from a block item.
		if (!want.getFluidState().isEmpty() && want.getBlock() instanceof LiquidBlock) {
			int bucket = findStockedBucketSlot(want.getFluidState().getType());
			if (bucket < 0) return BLOCKED;
			placeFluidAndConsume(target, want, bucket);
			return PLACED;
		}

		if (!companionsFree(target, want)) return BLOCKED;
		int slot = findStockedSlot(want.getBlock());
		if (slot < 0) return BLOCKED;
		placeAndConsume(target, want, slot, data);
		return PLACED;
	}

	/**
	 * True when the block entity at {@code target} already carries the cell's data (sign text, …),
	 * so a cell whose block AND data match what's there can be left untouched. Cells with no data
	 * only need the blockstate to match.
	 */
	private boolean cellDataMatches(BlockPos target, @Nullable CompoundTag data) {
		if (data == null || data.contains("entity")) return data == null;
		BlockEntity be = level.getBlockEntity(target);
		if (be == null) return false;
		CompoundTag current = be.saveWithoutMetadata();
		CompoundTag merged = current.copy();
		merged.merge(data);
		return merged.equals(current);
	}

	/** True when every companion cell of a multi-cell block is loaded and replaceable. */
	private boolean companionsFree(BlockPos target, BlockState state) {
		for (Vec3i off : companionStates(state).keySet()) {
			BlockPos p = target.offset(off);
			if (!level.isLoaded(p) || !level.getBlockState(p).canBeReplaced()) return false;
		}
		return true;
	}

	private void placeAndConsume(BlockPos target, BlockState state, int slot, @Nullable CompoundTag data) {
		SimpleContainer inv = groupInventory();
		level.setBlockAndUpdate(target, state);
		// Companion parts placed right after the base so its shape updates see a complete block.
		for (Map.Entry<Vec3i, BlockState> e : companionStates(state).entrySet()) {
			BlockPos p = target.offset(e.getKey());
			level.setBlockAndUpdate(p, e.getValue());
			placed.add(p);
		}
		if (data != null) applyCellData(target, data);
		inv.getItem(slot).shrink(1);
		placed.add(target);
		// No inv.setChanged() here: that would fire the sync listener on every placement tick and
		// spam full-TE update packets. The TE setChanged() below still persists the inventory.
		setChanged();
	}

	/** Merges edited cell data (sign text, …) into the freshly placed block's entity. */
	private void applyCellData(BlockPos target, CompoundTag data) {
		BlockEntity be = level.getBlockEntity(target);
		if (be == null) return;
		CompoundTag merged = be.saveWithoutMetadata();
		merged.merge(data);
		be.load(merged);
		be.setChanged();
		BlockState s = level.getBlockState(target);
		level.sendBlockUpdated(target, s, s, Block.UPDATE_ALL);
	}

	/**
	 * Hangs an item frame at the cell, consuming the frame item and — when the cell names a display
	 * item that is stocked — that item too; an unstocked display item leaves the frame empty rather
	 * than stalling the build.
	 */
	private boolean placeItemFrame(BlockPos target, CompoundTag data) {
		boolean glow = data.getString("entity").contains("glow");
		int slot = findStockedItemSlot(glow ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME);
		if (slot < 0) return false;
		Direction dir = Direction.values()[Math.floorMod(data.getByte("facing"), 6)];
		ItemFrame frame = glow ? new GlowItemFrame(level, target, dir) : new ItemFrame(level, target, dir);
		if (!frame.survives()) return false;
		if (data.contains("item")) {
			Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(data.getString("item")));
			if (item != null && item != Items.AIR) {
				int itemSlot = findStockedItemSlot(item);
				if (itemSlot >= 0) {
					frame.setItem(new ItemStack(item), false);
					groupInventory().getItem(itemSlot).shrink(1);
				}
			}
		}
		level.addFreshEntity(frame);
		groupInventory().getItem(slot).shrink(1);
		placedFrames.add(target);
		setChanged();
		return true;
	}

	/**
	 * Hangs a painting of the cell's variant at the target, consuming a stocked painting item.
	 * Built from NBT so the exact variant (and facing) is applied; an empty facing defaults north.
	 */
	private boolean placePainting(BlockPos target, CompoundTag data) {
		int slot = findStockedItemSlot(Items.PAINTING);
		if (slot < 0) return false;
		Direction dir = Direction.values()[Math.floorMod(data.getByte("facing"), 6)];
		if (!dir.getAxis().isHorizontal()) dir = Direction.NORTH;
		// The cell is the canvas's corner; vanilla wants the block the canvas hangs around.
		int[] size = paintingCells(data.contains("variant") ? data.getString("variant") : null);
		BlockPos hang = target.offset(paintingAnchorOffset(dir, size[0], size[1]));
		CompoundTag entTag = new CompoundTag();
		entTag.putString("id", "minecraft:painting");
		entTag.putInt("TileX", hang.getX());
		entTag.putInt("TileY", hang.getY());
		entTag.putInt("TileZ", hang.getZ());
		entTag.putByte("facing", (byte) dir.get2DDataValue());
		if (data.contains("variant")) entTag.putString("variant", data.getString("variant"));
		net.minecraft.world.entity.EntityType.create(entTag, level).ifPresent(e -> {
			e.setPos(hang.getX() + 0.5, hang.getY() + 0.5, hang.getZ() + 0.5);
			level.addFreshEntity(e);
		});
		groupInventory().getItem(slot).shrink(1);
		placedFrames.add(target);
		setChanged();
		return true;
	}

	/**
	 * Stands an end crystal in the cell, consuming a stocked crystal item. Placed the way the item
	 * places one (centred on the cell, no bedrock base plate), but without vanilla's
	 * obsidian/bedrock floor rule — the blueprint says where it goes. A cell already holding a
	 * crystal is left alone so a scan never stacks a second one into it.
	 */
	private boolean placeEndCrystal(BlockPos target) {
		int slot = findStockedItemSlot(Items.END_CRYSTAL);
		if (slot < 0) return false;
		if (!level.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class,
				new AABB(target)).isEmpty()) return false;
		var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(level,
				target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
		crystal.setShowBottom(false);
		level.addFreshEntity(crystal);
		groupInventory().getItem(slot).shrink(1);
		placedFrames.add(target);
		setChanged();
		return true;
	}

	private int findStockedSlot(Block block) {
		SimpleContainer inv = groupInventory();
		int max = Math.min(inv.getContainerSize(), activeInventorySize());
		for (int slot = 0; slot < max; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == block)
				return slot;
		}
		return -1;
	}

	private int findStockedItemSlot(Item item) {
		SimpleContainer inv = groupInventory();
		int max = Math.min(inv.getContainerSize(), activeInventorySize());
		for (int slot = 0; slot < max; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (!stack.isEmpty() && stack.getItem() == item) return slot;
		}
		return -1;
	}

	/**
	 * The slot holding a bucket of {@code fluid}. A fluid has no block item — it is placed out of a
	 * bucket — so a fluid cell never matched anything in {@link #findStockedSlot} and stayed blocked
	 * forever. Any mod's bucket works: what counts is the fluid inside it.
	 */
	private int findStockedBucketSlot(Fluid fluid) {
		SimpleContainer inv = groupInventory();
		int max = Math.min(inv.getContainerSize(), activeInventorySize());
		for (int slot = 0; slot < max; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (!stack.isEmpty() && stack.getItem() instanceof BucketItem bucket && bucket.getFluid().isSame(fluid))
				return slot;
		}
		return -1;
	}

	/**
	 * Empties a bucket into the world: places the fluid and hands the empty bucket back to the builder's
	 * inventory, the way a player's bucket would come back empty. If there is nowhere to put it (a full
	 * inventory), the bucket is dropped rather than swallowed.
	 */
	private void placeFluidAndConsume(BlockPos target, BlockState fluidState, int slot) {
		SimpleContainer inv = groupInventory();
		level.setBlockAndUpdate(target, fluidState);
		inv.getItem(slot).shrink(1);
		ItemStack empty = new ItemStack(Items.BUCKET);
		if (inv.getItem(slot).isEmpty()) inv.setItem(slot, empty);
		else {
			ItemStack left = inv.addItem(empty);
			if (!left.isEmpty())
				net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5,
						worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, left);
		}
		placed.add(target);
		setChanged();
	}

	/** A random direction out of an RD pool's direction mask (bits 0-5 = D/U/N/S/W/E). */
	private Direction randomPoolDirection(byte dirMask) {
		List<Direction> pool = new ArrayList<>(6);
		for (int i = 0; i < 6; i++)
			if ((dirMask & (1 << i)) != 0) pool.add(Direction.values()[i]);
		return pool.isEmpty() ? Direction.NORTH : pool.get(level.random.nextInt(pool.size()));
	}

	/** Looks up a pool by id; 0 (fixed cell) and unknown ids return null. */
	@Nullable
	public RandomPool getPool(byte id) {
		if (id == 0) return null;
		for (RandomPool pool : pools)
			if (pool.id == id) return pool;
		return null;
	}

	/** The next free pool id (1-based). */
	public byte nextPoolId() {
		byte max = 0;
		for (RandomPool pool : pools)
			if (pool.id > max) max = pool.id;
		return (byte) (max + 1);
	}

	/** Display label for a pool: "R1", "R2", ... / "RD1", "RD2", ... numbered within its type. */
	public static String poolLabel(List<RandomPool> pools, RandomPool pool) {
		int n = 0;
		for (RandomPool other : pools) {
			if (other.dir == pool.dir) n++;
			if (other == pool) break;
		}
		return (pool.dir ? "RD" : "R") + n;
	}

	private static Direction extractDirection(BlockState state) {
		if (state.hasProperty(BlockStateProperties.FACING))
			return state.getValue(BlockStateProperties.FACING);
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		return Direction.NORTH;
	}

	private static BlockState applyDirection(BlockState state, Direction dir) {
		if (state.hasProperty(BlockStateProperties.FACING))
			state = state.setValue(BlockStateProperties.FACING, dir);
		else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && dir.getAxis().isHorizontal())
			state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
		if (state.hasProperty(BlockStateProperties.AXIS))
			state = state.setValue(BlockStateProperties.AXIS, dir.getAxis());
		if (state.hasProperty(BlockStateProperties.ROTATION_16) && dir.getAxis().isHorizontal()) {
			int rot = switch (dir) {
				case SOUTH -> 0;
				case WEST -> 4;
				case NORTH -> 8;
				case EAST -> 12;
				default -> 0;
			};
			state = state.setValue(BlockStateProperties.ROTATION_16, rot);
		}
		return state;
	}

	// ─── Multi-cell blocks ────────────────────────────────────────────────────

	/**
	 * The extra cells a multi-cell block occupies, as world-space offsets from its base cell:
	 * the upper half of doors / tall plants ({@code DOUBLE_BLOCK_HALF}), or a bed's head one cell
	 * along its facing ({@code BED_PART}). Empty for ordinary 1×1×1 blocks. One inventory item
	 * covers the whole block; the parts are placed (and painted) together.
	 */
	public static Map<Vec3i, BlockState> companionStates(BlockState base) {
		if (base.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& base.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER)
			return Map.of(new Vec3i(0, 1, 0),
					base.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		if (base.hasProperty(BlockStateProperties.BED_PART)
				&& base.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT
				&& base.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			Direction dir = base.getValue(BlockStateProperties.HORIZONTAL_FACING);
			return Map.of(new Vec3i(dir.getStepX(), 0, dir.getStepZ()),
					base.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
		}
		return Map.of();
	}

	/** A painting's size in cells, from its variant id. Unknown variants count as 1×1. */
	public static int[] paintingCells(@Nullable String variantId) {
		if (variantId != null) {
			net.minecraft.world.entity.decoration.PaintingVariant v =
					net.minecraft.core.registries.BuiltInRegistries.PAINTING_VARIANT.get(new net.minecraft.resources.ResourceLocation(variantId));
			if (v != null) return new int[]{Math.max(1, v.getWidth() / 16), Math.max(1, v.getHeight() / 16)};
		}
		return new int[]{1, 1};
	}

	/**
	 * From the builder's anchor cell to the block a vanilla painting must be hung on, as an offset.
	 *
	 * <p>The two disagree about what the anchor means. The builder anchors a painting at one corner of its
	 * canvas — the cell you paint — and reserves the rest running clockwise along the wall and up the
	 * layers. Vanilla instead hangs the canvas <em>around</em> its block: it grows counter-clockwise and
	 * upward, by half its size in each direction. Hand vanilla the builder's corner and the canvas lands
	 * offset from the cells the blueprint reserved for it — and because "counter-clockwise" turns with the
	 * facing, it lands somewhere different for every direction, which is why only north ever looked right.
	 * This is the offset that lines the two conventions up.</p>
	 */
	public static Vec3i paintingAnchorOffset(Direction facing, int cellsWide, int cellsTall) {
		Direction along = facing.getClockWise();
		int side = cellsWide / 2;                 // vanilla's canvas reaches this far counter-clockwise
		int up = (cellsTall + 1) / 2 - 1;         // ...and this far up
		return new Vec3i(along.getStepX() * side, up, along.getStepZ() * side);
	}

	/** True for the secondary parts of multi-cell blocks (upper half, bed head): placed with their base, never alone. */
	public static boolean isSecondaryState(@Nullable BlockState state) {
		if (state == null) return false;
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return true;
		return state.hasProperty(BlockStateProperties.BED_PART)
				&& state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
	}

	// ─── Save / sync ──────────────────────────────────────────────────────────

	@Override
	protected void saveAdditional(@Nonnull CompoundTag nbt) {
		super.saveAdditional(nbt);
		int span = gridSize();
		nbt.putInt("grid_size", span);
		ListTag list = new ListTag();
		if (grid != null) {
			for (int i = 0; i < span; i++)
				for (int j = 0; j < span; j++)
					for (int k = 0; k < span; k++) {
						BlockState state = grid[i][j][k];
						if (state == null) continue;
						ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
						if (id == null) continue;
						CompoundTag compound = new CompoundTag();
						compound.putString("block", id.toString());
						compound.putInt("layer", i);
						compound.putInt("x", j);
						compound.putInt("y", k);
						if (state.hasProperty(BlockStateProperties.FACING))
							compound.putInt("facing", state.getValue(BlockStateProperties.FACING).ordinal());
						else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
							compound.putInt("facing", state.getValue(BlockStateProperties.HORIZONTAL_FACING).ordinal());
						if (state.hasProperty(BlockStateProperties.AXIS))
							compound.putInt("axis", state.getValue(BlockStateProperties.AXIS).ordinal());
						if (state.hasProperty(BlockStateProperties.ROTATION_16))
							compound.putInt("rotation", state.getValue(BlockStateProperties.ROTATION_16));
						if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))
							compound.putInt("half", state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF).ordinal());
						if (state.hasProperty(BlockStateProperties.BED_PART))
							compound.putInt("bed_part", state.getValue(BlockStateProperties.BED_PART).ordinal());
						// Persist any property beyond facing/rotation/half/bed_part (candles,
						// repeater delay, powered…) via the full BlockState.
						BlockState simple = state.getBlock().defaultBlockState();
						if (state.hasProperty(BlockStateProperties.FACING))
							simple = simple.setValue(BlockStateProperties.FACING, state.getValue(BlockStateProperties.FACING));
						else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
							simple = simple.setValue(BlockStateProperties.HORIZONTAL_FACING, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
						if (state.hasProperty(BlockStateProperties.AXIS))
							simple = simple.setValue(BlockStateProperties.AXIS, state.getValue(BlockStateProperties.AXIS));
						if (state.hasProperty(BlockStateProperties.ROTATION_16))
							simple = simple.setValue(BlockStateProperties.ROTATION_16, state.getValue(BlockStateProperties.ROTATION_16));
						if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))
							simple = simple.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF));
						if (state.hasProperty(BlockStateProperties.BED_PART))
							simple = simple.setValue(BlockStateProperties.BED_PART, state.getValue(BlockStateProperties.BED_PART));
						if (!simple.equals(state)) compound.put("state", NbtUtils.writeBlockState(state));
						compound.putByte("pool", cellPool[i][j][k]);
						if (cellNbt != null && cellNbt[i][j][k] != null)
							compound.put("data", cellNbt[i][j][k].copy());
						list.add(compound);
					}
		}
		nbt.put("grid_saver", list);
		nbt.put("inventory", inventory.createTag());
		nbt.putBoolean("preview", preview);
		nbt.putBoolean("armed", armed);
		nbt.putBoolean("await_fresh_trigger", awaitFreshTrigger);
		ListTag placedList = new ListTag();
		for (BlockPos p : placed)
			placedList.add(new net.minecraft.nbt.IntArrayTag(new int[]{p.getX(), p.getY(), p.getZ()}));
		nbt.put("placed", placedList);
		ListTag frameList = new ListTag();
		for (BlockPos p : placedFrames)
			frameList.add(new net.minecraft.nbt.IntArrayTag(new int[]{p.getX(), p.getY(), p.getZ()}));
		nbt.put("placed_frames", frameList);
		nbt.putInt("gui_layer", guiLayer);
		nbt.putFloat("gui_zoom", guiZoom);
		nbt.putInt("gui_pan_x", guiPanX);
		nbt.putInt("gui_pan_y", guiPanY);
		ListTag poolList = new ListTag();
		for (RandomPool pool : pools) {
			CompoundTag c = new CompoundTag();
			c.putByte("id", pool.id);
			c.putBoolean("dir", pool.dir);
			c.putByte("dir_mask", pool.dirMask);
			ListTag blockList = new ListTag();
			for (Block b : pool.blocks) {
				ResourceLocation id = ForgeRegistries.BLOCKS.getKey(b);
				if (id == null) continue;
				CompoundTag bc = new CompoundTag();
				bc.putString("block", id.toString());
				blockList.add(bc);
			}
			c.put("blocks", blockList);
			poolList.add(c);
		}
		nbt.put("pools", poolList);

		ListTag backupList = new ListTag();
		for (Backup backup : backups) {
			CompoundTag compound = new CompoundTag();
			compound.putInt("grid_size", backup.grid.length);
			compound.put("cells", writeBackupCells(backup));
			backupList.add(compound);
		}
		nbt.put("backups", backupList);
	}

	/**
	 * A backup's cells, written as full block states (no need for the main grid's field-by-field
	 * layout — nothing has to read these but us). Sparse: only painted cells are stored.
	 */
	private static ListTag writeBackupCells(Backup backup) {
		ListTag list = new ListTag();
		int span = backup.grid.length;
		for (int i = 0; i < span; i++)
			for (int j = 0; j < span; j++)
				for (int k = 0; k < span; k++) {
					BlockState state = backup.grid[i][j][k];
					if (state == null) continue;
					CompoundTag compound = new CompoundTag();
					compound.put("state", NbtUtils.writeBlockState(state));
					compound.putInt("layer", i);
					compound.putInt("x", j);
					compound.putInt("y", k);
					compound.putByte("pool", backup.cellPool[i][j][k]);
					if (backup.cellNbt[i][j][k] != null) compound.put("data", backup.cellNbt[i][j][k].copy());
					list.add(compound);
				}
		return list;
	}

	/**
	 * Backups are persisted (they survive a world reload) but never synced: up to nine full
	 * blueprints would ride every tile update. Clients only need the count, for the editor's backup
	 * chips, so the update tag carries that and drops the rest.
	 */
	@Nonnull
	@Override
	public CompoundTag getUpdateTag() {
		CompoundTag tag = super.getUpdateTag();
		tag.remove("backups");
		tag.putInt("backup_count", backups.size());
		return tag;
	}

	@Override
	public void load(@Nonnull CompoundTag nbt) {
		super.load(nbt);
		if (nbt.contains("backup_count", Tag.TAG_INT)) clientBackupCount = nbt.getInt("backup_count");
		int span = nbt.contains("grid_size", Tag.TAG_INT)
				? Math.max(SIZE, Math.min(SIZE * (1 << (MAX_CUBE - 1)), nbt.getInt("grid_size"))) : SIZE;
		grid = new BlockState[span][span][span];
		cellPool = new byte[span][span][span];
		cellNbt = new CompoundTag[span][span][span];

		ListTag list = nbt.getList("grid_saver", Tag.TAG_COMPOUND);
		for (int q = 0; q < list.size(); q++) {
			CompoundTag compound = list.getCompound(q);
			int layer = compound.getInt("layer");
			int x = compound.getInt("x");
			int y = compound.getInt("y");
			if (layer < 0 || layer >= span || x < 0 || x >= span || y < 0 || y >= span) continue;
			Block block = null;
			if (compound.contains("block")) {
				block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(compound.getString("block")));
			} else if ("PLACED".equals(compound.getString("type"))) {
				block = Blocks.QUARTZ_BLOCK;
			}
			// AIR is normally an empty cell, except entity marker cells (item frames / paintings)
			// and painting-footprint reservations (both carry cell data).
			boolean airMarker = block == Blocks.AIR && compound.contains("data", Tag.TAG_COMPOUND)
					&& (compound.getCompound("data").contains("entity")
					|| compound.getCompound("data").getBoolean("occupied"));
			if (block != null && (block != Blocks.AIR || airMarker)) {
				BlockState state = block.defaultBlockState();
				if (compound.contains("facing", Tag.TAG_INT)) {
					int facingOrd = compound.getInt("facing");
					if (facingOrd >= 0 && facingOrd < Direction.values().length) {
						Direction facing = Direction.values()[facingOrd];
						if (state.hasProperty(BlockStateProperties.FACING))
							state = state.setValue(BlockStateProperties.FACING, facing);
						else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && facing.getAxis().isHorizontal())
							state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
					}
				}
				if (compound.contains("axis", Tag.TAG_INT)) {
					if (state.hasProperty(BlockStateProperties.AXIS))
						state = state.setValue(BlockStateProperties.AXIS, Direction.Axis.values()[compound.getInt("axis")]);
				}
				if (compound.contains("rotation", Tag.TAG_INT) && state.hasProperty(BlockStateProperties.ROTATION_16)) {
					int rot = compound.getInt("rotation");
					if (rot >= 0 && rot <= 15) state = state.setValue(BlockStateProperties.ROTATION_16, rot);
				}
				if (compound.contains("half", Tag.TAG_INT) && state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
					int ord = compound.getInt("half");
					if (ord >= 0 && ord < DoubleBlockHalf.values().length)
						state = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.values()[ord]);
				}
				if (compound.contains("bed_part", Tag.TAG_INT) && state.hasProperty(BlockStateProperties.BED_PART)) {
					int ord = compound.getInt("bed_part");
					if (ord >= 0 && ord < BedPart.values().length)
						state = state.setValue(BlockStateProperties.BED_PART, BedPart.values()[ord]);
				}
				if (compound.contains("state", Tag.TAG_COMPOUND))
					state = readBlockStateNbt(compound.getCompound("state"));
				grid[layer][x][y] = state;
				if (compound.contains("pool", Tag.TAG_BYTE))
					cellPool[layer][x][y] = compound.getByte("pool");
				else if (compound.contains("random", Tag.TAG_BYTE))
					// Legacy 1=R / 2=RD map straight onto migrated pool ids 1 and 2 (below).
					cellPool[layer][x][y] = compound.getByte("random");
				if (compound.contains("data", Tag.TAG_COMPOUND))
					cellNbt[layer][x][y] = compound.getCompound("data").copy();
			}
		}
		if (nbt.contains("inventory", Tag.TAG_LIST))
			inventory.fromTag(nbt.getList("inventory", Tag.TAG_COMPOUND));
		if (nbt.contains("preview")) preview = nbt.getBoolean("preview");
		if (nbt.contains("armed")) armed = nbt.getBoolean("armed");
		if (nbt.contains("await_fresh_trigger")) awaitFreshTrigger = nbt.getBoolean("await_fresh_trigger");
		placed.clear();
		if (nbt.contains("placed", Tag.TAG_LIST)) {
			ListTag pl = nbt.getList("placed", Tag.TAG_INT_ARRAY);
			for (int q = 0; q < pl.size(); q++) {
				int[] arr = pl.getIntArray(q);
				if (arr.length == 3) placed.add(new BlockPos(arr[0], arr[1], arr[2]));
			}
		}
		placedFrames.clear();
		if (nbt.contains("placed_frames", Tag.TAG_LIST)) {
			ListTag pl = nbt.getList("placed_frames", Tag.TAG_INT_ARRAY);
			for (int q = 0; q < pl.size(); q++) {
				int[] arr = pl.getIntArray(q);
				if (arr.length == 3) placedFrames.add(new BlockPos(arr[0], arr[1], arr[2]));
			}
		}
		guiLayer = Math.max(0, Math.min(grid.length - 1, nbt.getInt("gui_layer")));
		guiZoom = nbt.contains("gui_zoom") ? nbt.getFloat("gui_zoom") : 1.0f;
		guiPanX = nbt.getInt("gui_pan_x");
		guiPanY = nbt.getInt("gui_pan_y");
		pools.clear();
		if (nbt.contains("pools", Tag.TAG_LIST)) {
			ListTag poolList = nbt.getList("pools", Tag.TAG_COMPOUND);
			for (int q = 0; q < poolList.size(); q++) {
				CompoundTag c = poolList.getCompound(q);
				RandomPool pool = new RandomPool(c.getByte("id"), c.getBoolean("dir"));
				if (c.contains("dir_mask")) pool.dirMask = c.getByte("dir_mask");
				readPoolBlocks(c.getList("blocks", Tag.TAG_COMPOUND), pool);
				pools.add(pool);
			}
		} else {
			// Legacy migration: the old single/typed pools become pool ids 1 (R) and 2 (RD) —
			// exactly the ids legacy cells' 1/2 "random" bytes now reference through cellPool.
			RandomPool r = new RandomPool((byte) 1, false);
			RandomPool rd = new RandomPool((byte) 2, true);
			if (nbt.contains("random_pool_r", Tag.TAG_LIST)) readPoolBlocks(nbt.getList("random_pool_r", Tag.TAG_COMPOUND), r);
			if (nbt.contains("random_pool_rd", Tag.TAG_LIST)) readPoolBlocks(nbt.getList("random_pool_rd", Tag.TAG_COMPOUND), rd);
			if (nbt.contains("random_pool", Tag.TAG_LIST)) {
				readPoolBlocks(nbt.getList("random_pool", Tag.TAG_COMPOUND), r);
				readPoolBlocks(nbt.getList("random_pool", Tag.TAG_COMPOUND), rd);
			}
			if (nbt.contains("random_dir_pool")) rd.dirMask = nbt.getByte("random_dir_pool");
			if (!r.blocks.isEmpty()) pools.add(r);
			if (!rd.blocks.isEmpty()) pools.add(rd);
		}

		// Only the server's copy carries backups; the update tag replaces them with a bare count.
		if (nbt.contains("backups", Tag.TAG_LIST)) {
			backups.clear();
			ListTag backupList = nbt.getList("backups", Tag.TAG_COMPOUND);
			for (int q = 0; q < backupList.size(); q++) backups.add(readBackup(backupList.getCompound(q)));
			clientBackupCount = backups.size();
		}
	}

	/** Rebuilds one blueprint snapshot written by {@link #writeBackupCells}. */
	private static Backup readBackup(CompoundTag nbt) {
		int span = Math.max(SIZE, Math.min(SIZE * (1 << (MAX_CUBE - 1)), nbt.getInt("grid_size")));
		BlockState[][][] grid = new BlockState[span][span][span];
		byte[][][] cellPool = new byte[span][span][span];
		CompoundTag[][][] cellNbt = new CompoundTag[span][span][span];
		ListTag cells = nbt.getList("cells", Tag.TAG_COMPOUND);
		for (int q = 0; q < cells.size(); q++) {
			CompoundTag compound = cells.getCompound(q);
			int layer = compound.getInt("layer"), x = compound.getInt("x"), y = compound.getInt("y");
			if (layer < 0 || layer >= span || x < 0 || x >= span || y < 0 || y >= span) continue;
			grid[layer][x][y] = readBlockStateNbt(compound.getCompound("state"));
			cellPool[layer][x][y] = compound.getByte("pool");
			if (compound.contains("data", Tag.TAG_COMPOUND)) cellNbt[layer][x][y] = compound.getCompound("data").copy();
		}
		return new Backup(grid, cellPool, cellNbt);
	}

	/** Reads a BlockState written by {@link net.minecraft.nbt.NbtUtils#writeBlockState}. */
	public static BlockState readBlockStateNbt(CompoundTag nbt) {
		ResourceLocation id = new ResourceLocation(nbt.getString("Name"));
		Block block = ForgeRegistries.BLOCKS.getValue(id);
		if (block == null) return Blocks.AIR.defaultBlockState();
		BlockState state = block.defaultBlockState();
		if (nbt.contains("Properties", Tag.TAG_COMPOUND)) {
			CompoundTag props = nbt.getCompound("Properties");
			StateDefinition<Block, BlockState> def = block.getStateDefinition();
			for (String key : props.getAllKeys()) {
				Property<?> p = def.getProperty(key);
				if (p != null) {
					java.util.Optional<?> pval = p.getValue(props.getString(key));
					if (pval.isPresent()) state = state.setValue((Property) p, (Comparable) pval.get());
				}
			}
		}
		return state;
	}

	private static void readPoolBlocks(ListTag list, RandomPool into) {
		for (int q = 0; q < list.size(); q++) {
			Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(list.getCompound(q).getString("block")));
			if (b != null && b != Blocks.AIR && !into.blocks.contains(b)) into.blocks.add(b);
		}
	}

	// ─── Capabilities / rendering ─────────────────────────────────────────────

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction facing) {
		if (capability == ForgeCapabilities.ITEM_HANDLER) return inventoryCap.cast();
		return super.getCapability(capability, facing);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		inventoryCap.invalidate();
	}

	@Nonnull
	@Override
	public AABB getRenderBoundingBox() {
		// Wide enough for the ghost preview: the region reaches ~4×SIZE for a lone builder and
		// up to ~8×SIZE (a 64³ region behind the bank) for a 3³ cube.
		return new AABB(worldPosition).inflate(SIZE * 2 * Math.max(2, buildScale()) + 2);
	}
}
