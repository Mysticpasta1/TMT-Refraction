package com.teamwizardry.refraction.client.gui.builder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.core.BlockPreviewHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.data.ModelData;
import com.teamwizardry.refraction.common.network.PacketBuilderArm;
import com.teamwizardry.refraction.common.network.PacketBuilderGridSaver;
import com.teamwizardry.refraction.common.network.PacketBuilderRestoreBackup;
import com.teamwizardry.refraction.common.network.PacketHandler;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import com.teamwizardry.refraction.common.tile.TileBuilder.RandomPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.client.color.block.BlockColors;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Blueprint editor for the Photonic Constructor: paint a 16×16×16 pattern layer by layer. Painting
 * happens either in <b>Fixed</b> mode (the selected material with the chosen facing) or with one of
 * any number of <b>random pools</b> — R pools roll a random member block per placement (painted
 * facing), RD pools roll block and facing. Pools are created, selected and deleted from the mode
 * row; each pool has its own member blocks (Ctrl+click the palette) and, for RD pools, its own
 * facing pool. "Fill layer" fills with whatever is active — Fixed material or the active pool.
 */
@OnlyIn(Dist.CLIENT)
public class GuiBuilder extends Screen {

	/** Grid pixel budget; cells shrink as the canvas grows: 16³ → 16px, 32³ → 8px, 64³ → 4px. */
	private static final int GRID_PX = 256;
	/** Blueprint edge length (16 alone, 32/64 for cube banks — from the tile's group shape). */
	private final int size;
	/** Pixel size of one cell. */
	private final int cell;

	private static final int PALETTE_COLS = 6;
	private static final int PALETTE_ROWS = 9;
	private static final int PALETTE_SLOT = 21;
	private static final int PALETTE_VISIBLE = PALETTE_COLS * PALETTE_ROWS;

	private static final int COLOR_BG = 0xE8101418;
	private static final int COLOR_GRID_LINE = 0x40FFFFFF;
	private static final int COLOR_BTN = 0xFF26313B;
	private static final int COLOR_BTN_HOVER = 0xFF3A4A58;
	private static final int COLOR_BTN_DISABLED = 0xFF1A2128;
	private static final int COLOR_SELECT = 0xFF53D7FF;
	private static final int COLOR_R_POOL = 0xFF4CAF50;
	private static final int COLOR_RD_POOL = 0xFFFF9800;
	private static final int MAX_POOLS = 12;

	private static final Direction[] FACINGS = Direction.values();
	private static final String[] FACING_LABELS = {"D", "U", "N", "S", "W", "E"};
	private static final String[] FACING_NAMES = {"Down", "Up", "North", "South", "West", "East"};
	private static final String[] REPLACE_LABELS = {"Air"};

	private final BlockPos location;
	private final TileBuilder builder;
	private final BlockState[][][] grid;
	private final byte[][][] cellPool;
	/** Per-cell data tags (sign text, item-frame markers); null for plain cells. */
	private final CompoundTag[][][] cellNbt;
	/** Client copies of the builder's random pools. */
	private final List<RandomPool> pools = new ArrayList<>();
	/** Paint target: 0 = Fixed mode, otherwise the active pool's id. */
	private byte activePool = 0;

	/** Paintable materials: block items from the builder's stock, plus item frames. */
	private final List<Item> palette = new ArrayList<>();
	private int selected = 0;
	private int layer = 0;
	private int paletteScroll = 0;
	private boolean preview = true;
	private Direction paintFacing = Direction.NORTH;
	/** Replace-paint mode: 0 = off (selected block / pool), 1 = air. Fluids go via bucket items. */
	private int replaceMode = 0;
	/** Half toggle for stairs / trapdoors / slabs: 0 = bottom, 1 = top, 2 = double (slabs only). */
	private int paintHalf = 0;
	/** Non-direction blockstate property overrides applied to the painted (Fixed) block. */
	private final CompoundTag propOverrides = new CompoundTag();
	/** True when the blockstate-property sub-menu is open (drawn top-most, like help). */
	private boolean propOpen = false;
	/** Blockstate-property sub-menu panel + close-button rects (gui-space). */
	private int propPx, propPy, propPw = 240, propPh, propCloseX, propCloseY, propCloseW = 54, propCloseH = 16;
	/** Cached property rows of the open sub-menu, for hit-testing. */
	private final List<int[]> propRects = new ArrayList<>();
	private final List<Property<?>> propList = new ArrayList<>();
	private static final Random RANDOM = new Random();
	private float guiScale = 1.0f;

	/** Grid zoom factor; 1 = fit the whole canvas in the 256px window, >1 magnifies (pannable). */
	private float gridZoom = 1.0f;
	private static final float ZOOM_MIN = 1.0f;
	private static final float ZOOM_MAX = 25.5f;

	/** Pan offset (gui px) applied to the centred grid; only meaningful when zoomed past 100%. */
	private int panX = 0, panY = 0;
	/** Scroll-bar drag state: 0 = none, 1 = vertical, 2 = horizontal. */
	private int dragBar = 0;
	private double dragStartMouse;
	/** Current centre-grid scrollbar thumb rects (gui-space), for hit-testing. */
	private int vThumbX, vThumbY, vThumbW = 4, vThumbH;
	private int hThumbX, hThumbY, hThumbW, hThumbH = 4;

	/** Transient export/import result line shown in the title row; null when expired. */
	private String status = null;
	private long statusUntil = 0;

	/** Tile grid array instance last copied into the editor; a sync swaps the array, marking fresh data. */
	@Nullable
	private BlockState[][][] seenTileGrid;
	/** Set after sending a backup-restore request; cleared when the restored grid syncs back. */
	private boolean awaitingRestore = false;

	/** When true, the help overlay is shown on top of the editor. */
	private boolean helpOpen = false;

	// ── Cell sub-editors (Shift+click a painted cell) ──
	/** Cell a sub-editor is currently editing. */
	private int editLayer, editX, editZ;
	/** Sign text editor overlay: one box per front-text line. */
	private boolean signOpen = false;
	private final List<EditBox> signBoxes = new ArrayList<>();
	/** Item picker overlay for item-frame cells: unique stocked items. */
	private boolean pickerOpen = false;
	private final List<Item> pickerItems = new ArrayList<>();
	/** Painting-variant picker overlay for painting cells. */
	private boolean paintingOpen = false;
	private final List<ResourceLocation> paintingVariants = new ArrayList<>();
	/** Shared sub-editor panel rect (gui-space), recomputed each frame. */
	private int subPx, subPy, subPw, subPh;
	/** Help-overlay panel + close-button rects (gui-space), for drawing and hit-testing. */
	private int helpPx, helpPy, helpPw = 480, helpPh = 360, helpCloseX, helpCloseY, helpCloseW = 90, helpCloseH = 18;

	/** Lines shown in the help sub-menu. */
	private static final String[] HELP_LINES = {
			"Left-drag: paint    Right-drag: erase    Scroll: change layer",
			"Ctrl + wheel: zoom the grid in / out",
			"Shift + click a sign / item-frame cell: edit its text / item.",
			"   In the sign editor: Enter saves, Esc discards.",
			"Shift + click a painting cell: choose its variant.",
			"A block bigger than one cell (door, bed, painting, banner)",
			"   is painted once; each cell draws its own part, and",
			"   erasing any part removes the whole block.",
			"Facing row: Bottom / Top button appears for stairs,",
			"   trapdoors and slabs (slabs also offer Double).",
			"Water bucket: paints water, or waterlogs a waterloggable",
			"   cell. Painting a block into a water cell floods it.",
			"",
			"Palette (right): click a block to select it.",
			"Ctrl + click a palette block to add / remove it",
			"   from the currently active random pool.",
			"",
			"Mode row (bottom-left): Fixed, or +R / +RD to add pools.",
			"   R  pool: rolls a random member block, painted facing.",
			"   RD pool: rolls a random block AND facing.",
			"   Ctrl + click a palette block: add / remove from the pool.",
			"   Right-click a pool chip to delete the pool.",
			"   Pools are saved with your blueprint.",
			"",
			"Facing row: choose the facing used when painting",
			"   (or the facing set for RD pools).",
			"",
			"Below / Above grids show the layer behind / in",
			"   front of the current one (they pan with you).",
			"Fill / Clear layer: fill or wipe this layer.",
			"Preview: toggle the in-world ghost preview.",
			"Build and close: first tears down the last build",
			"   (refunding its blocks), then builds this blueprint",
			"   and closes. A held redstone signal also builds",
			"   (without resetting the previous build).",
			"Save progress: save the blueprint and keep editing.",
			"Save & close: save the blueprint, then close.",
			"   Saving never builds: a beam or signal already held",
			"   must drop and re-fire before it triggers a build.",
			"Export / Import: save or load the blueprint as a file.",
			"Backups (below grids): every save adds one, filling",
			"   1 → 9 oldest to newest (3 slots per builder tier).",
			"   When full the oldest drops off. Click a chip to restore."
	};

	/** Pixel size of one cell including the current zoom. */
	private int gridCell() {
		return Math.max(1, (int) (cell * gridZoom));
	}

	private void zoomBy(int dir) {
		float factor = dir > 0 ? 1.2f : 1.0f / 1.2f;
		gridZoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, gridZoom * factor));
		clampPan();
	}

	/** Keeps the panned grid covering the window; zeroed out when fully zoomed out. */
	private void clampPan() {
		int gc = gridCell();
		int drawW = size * gc;
		if (drawW <= GRID_PX) { panX = 0; panY = 0; return; }
		int max = (drawW - GRID_PX) / 2;
		panX = Math.max(-max, Math.min(max, panX));
		panY = Math.max(-max, Math.min(max, panY));
	}

	/** Chip rects of the mode row, rebuilt each frame for click handling. */
	private record Chip(int x, int y, int w, int h, byte poolId, boolean add, boolean addDir) {
		boolean hover(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final List<Chip> chips = new ArrayList<>();

	private record Btn(int x, int y, int w, int h, String label, Runnable action) {
		boolean hover(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final List<Btn> buttons = new ArrayList<>();

	public GuiBuilder(BlockPos location) {
		super(Component.translatable("gui.refraction.builder"));
		this.location = location;

		Minecraft mc = Minecraft.getInstance();
		TileBuilder builder = mc.level != null && mc.level.getBlockEntity(location) instanceof TileBuilder b ? b : null;
		this.builder = builder;
		this.size = builder != null ? builder.desiredGridSize() : TileBuilder.SIZE;
		this.cell = Math.max(4, GRID_PX / this.size);
		this.grid = new BlockState[size][size][size];
		this.cellPool = new byte[size][size][size];
		this.cellNbt = new CompoundTag[size][size][size];

		if (builder != null) {
			preview = builder.preview;
			layer = Math.min(size - 1, builder.guiLayer);
			gridZoom = Math.max(1.0f, builder.guiZoom);
			panX = builder.guiPanX;
			panY = builder.guiPanY;
			clampPan();

			var stock = builder.groupInventory();
			for (int slot = 0; slot < Math.min(stock.getContainerSize(), builder.activeInventorySize()); slot++) {
				ItemStack stack = stock.getItem(slot);
				Item item = stack.getItem();
				if (!stack.isEmpty() && (item instanceof BlockItem || isFrameItem(item)
						|| isPaintingItem(item) || isEndCrystalItem(item) || isBucketItem(item))
						&& !palette.contains(item))
					palette.add(item);
			}
			reloadFromTile();
			// Reopening the editor cancels a build in progress: you are about to change the
			// blueprint out from under it, and "Build and close" re-arms it anyway.
			if (builder.isArmed())
				PacketHandler.sendToServer(new PacketBuilderArm(location, false, false));
		}
	}

	/**
	 * (Re-)copies the tile's blueprint, pools and their palette blocks into the editor — on open,
	 * and again after a backup restore syncs a fresh grid. The tile's canvas may be smaller
	 * (painted before the bank grew) or larger (bank shrank) than the editor's — the overlapping
	 * corner is copied.
	 */
	private void reloadFromTile() {
		if (builder == null) return;
		for (int i = 0; i < size; i++)
			for (int j = 0; j < size; j++) {
				Arrays.fill(grid[i][j], null);
				Arrays.fill(cellPool[i][j], (byte) 0);
				Arrays.fill(cellNbt[i][j], null);
			}
		int overlap = Math.min(size, builder.gridSize());
		if (builder.grid != null) {
			for (int i = 0; i < overlap; i++)
				for (int j = 0; j < overlap; j++)
					System.arraycopy(builder.grid[i][j], 0, grid[i][j], 0, overlap);
		}
		for (int i = 0; i < overlap; i++)
			for (int j = 0; j < overlap; j++)
				for (int k = 0; k < overlap; k++) {
					cellPool[i][j][k] = builder.cellPool[i][j][k];
					CompoundTag tag = builder.cellNbt != null ? builder.cellNbt[i][j][k] : null;
					cellNbt[i][j][k] = tag != null ? tag.copy() : null;
				}

		pools.clear();
		for (RandomPool pool : builder.pools) {
			RandomPool copy = new RandomPool(pool.id, pool.dir);
			copy.dirMask = pool.dirMask;
			copy.blocks.addAll(pool.blocks);
			pools.add(copy);
		}
		if (getPool(activePool) == null) activePool = 0;

		for (int i = 0; i < size; i++)
			for (int j = 0; j < size; j++)
				for (int k = 0; k < size; k++)
					addToPalette(grid[i][j][k], cellNbt[i][j][k]);
		for (RandomPool pool : pools)
			for (Block b : pool.blocks) {
				Item item = b.asItem();
				if (item != Items.AIR && !palette.contains(item)) palette.add(item);
			}
		seenTileGrid = builder.grid;
	}

	/** Adds a cell's paintable item to the palette: the block's item, the frame item, or a fluid bucket. */
	private void addToPalette(@Nullable BlockState state, @Nullable CompoundTag tag) {
		if (tag != null && tag.contains("entity")) {
			Item entityItem = isPaintingTag(tag) ? Items.PAINTING
					: tag.getString("entity").contains("end_crystal") ? Items.END_CRYSTAL
					: tag.getString("entity").contains("glow") ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME;
			if (!palette.contains(entityItem)) palette.add(entityItem);
			return;
		}
		if (tag != null && tag.getBoolean("occupied")) return;
		if (state == null || state.isAir()) return;
		Item item = state.getBlock().asItem();
		if (item != Items.AIR) {
			if (item instanceof BucketItem && !palette.contains(item)) palette.add(item);
			else if (item instanceof BlockItem && !palette.contains(item)) palette.add(item);
		}
	}

	private static boolean isFrameItem(@Nullable Item item) {
		return item == Items.ITEM_FRAME || item == Items.GLOW_ITEM_FRAME;
	}

	private static boolean isPaintingItem(@Nullable Item item) {
		return item == Items.PAINTING;
	}

	/** End crystals paint as entity marker cells, like frames and paintings — they are not blocks. */
	private static boolean isEndCrystalItem(@Nullable Item item) {
		return item == Items.END_CRYSTAL;
	}

	/** True for any bucket item (water / lava / mod fluids) — painting one places its fluid. */
	private static boolean isBucketItem(@Nullable Item item) {
		return item instanceof BucketItem;
	}

	/** True if a cell's data marks it a painting anchor (entity id contains "painting"). */
	private static boolean isPaintingTag(@Nullable CompoundTag tag) {
		return tag != null && tag.contains("entity") && tag.getString("entity").contains("painting");
	}

	/** True for a cell reserved by a painting's art: empty space the canvas hangs across. */
	private boolean isPaintingFootprint(@Nullable CompoundTag tag) {
		if (tag == null || !tag.getBoolean("occupied") || !tag.contains("own_l")) return false;
		int l = tag.getInt("own_l"), x = tag.getInt("own_x"), z = tag.getInt("own_z");
		if (l < 0 || l >= size || x < 0 || x >= size || z < 0 || z >= size) return false;
		return isPaintingTag(cellNbt[l][x][z]);
	}

	/**
	 * Draws the piece of a painting's canvas that belongs to one cell: the cell {@code dx/dz} steps
	 * along the wall and {@code dl} layers up from the painting's anchor. Every cell blits the whole
	 * canvas, positioned so its own piece lands in the cell, and scissors away the rest — so the cells
	 * of one painting together show the whole picture, each holding its own part.
	 *
	 * <p>The canvas is also turned to run the way the wall runs on screen. A painting's art always reads
	 * left-to-right along its own wall, but which way that wall points across a top-down grid depends on
	 * the facing: it can run right-to-left, or up and down the grid instead of across it. Blitting the
	 * canvas left-to-right regardless — as this did — lines the pieces up only for a north-facing
	 * painting and scrambles every other one. The turn is always a quarter of a circle, so a cell's
	 * square maps onto itself and the piece still lands inside it.</p>
	 *
	 * @return false if the variant has no texture to slice, so the caller can fall back to an icon.
	 */
	private boolean drawPaintingSlice(GuiGraphics graphics, @Nullable CompoundTag owner, int dx, int dz, int dl,
									  int cx, int cy, int cs) {
		if (!isPaintingTag(owner) || !owner.contains("variant")) return false;
		net.minecraft.core.Registry<PaintingVariant> variants = Minecraft.getInstance().level.registryAccess()
				.registryOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT);
		PaintingVariant variant = variants.get(ResourceLocation.parse(owner.getString("variant")));
		if (variant == null) return false;

		int w = Math.max(1, variant.width() / 16);
		int h = Math.max(1, variant.height() / 16);

		// Which piece of the canvas this cell holds. The art runs along the wall from the anchor, so the
		// column is however many steps along that run this cell sits; the row counts up the layers, and
		// the texture's rows run the other way (top down).
		Direction dir = Direction.values()[Math.floorMod(owner.getByte("facing"), 6)];
		if (!dir.getAxis().isHorizontal()) dir = Direction.NORTH;
		int[] step = gridDelta(dir.getClockWise().getNormal());
		int col = step[0] != 0 ? dx / step[0] : step[2] != 0 ? dz / step[2] : 0;
		int row = h - 1 - dl;
		if (col < 0 || col >= w || row < 0 || row >= h) return false;

		// Where the next column sits on screen. A grid row is drawn back-to-front, so the grid's z axis
		// runs up the screen while its x axis runs across it.
		float runX = step[0], runY = -step[2];
		float angle = (float) Math.toDegrees(Math.atan2(runY, runX));

		TextureAtlasSprite sprite = Minecraft.getInstance().getPaintingTextures().get(variant);
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(0, 0, 150);
		float midX = cx + cs / 2.0f, midY = cy + cs / 2.0f;
		pose.translate(midX, midY, 0);
		pose.mulPose(Axis.ZP.rotationDegrees(angle));
		pose.translate(-midX, -midY, 0);
		// The grid already scissors itself to its window; this nests inside it. Both pre-multiply by the
		// screen's extra gui scale, which enableScissor() does not apply itself. The scissor stays square
		// to the screen, which is fine — the cell is square, and the turn maps it onto itself.
		graphics.enableScissor((int) (cx * guiScale), (int) (cy * guiScale),
				(int) ((cx + cs) * guiScale), (int) ((cy + cs) * guiScale));
		graphics.blit(cx - col * cs, cy - row * cs, 0, w * cs, h * cs, sprite);
		graphics.disableScissor();
		pose.popPose();
		return true;
	}

	/**
	 * Blocks that keep the grid's top-down tilt even though they aren't solid cubes. A grid layer is
	 * a horizontal slice, so anything that lies flat on the floor reads correctly from above and is
	 * an unusable sliver from the side: redstone dust and the components that sit on it, rails,
	 * pressure plates, carpets, and the stackables you count from above (candles, sea pickles,
	 * turtle eggs). A bed is here too — seen from above its foot and head join up across their two
	 * cells, and the facing tells you which way the head lies.
	 */
	private static boolean isTopDownBlock(BlockState state) {
		Block b = state.getBlock();
		return b instanceof BedBlock
				|| b instanceof RedStoneWireBlock || b instanceof DiodeBlock
				|| b instanceof BasePressurePlateBlock || b instanceof BaseRailBlock
				|| b instanceof ButtonBlock || b instanceof LeverBlock
				|| b instanceof DaylightDetectorBlock
				|| b instanceof AbstractCandleBlock || b instanceof CarpetBlock
				|| countProperty(state) != null;
	}

	/**
	 * Blocks drawn side-on (upright, no top-down tilt) in the grid: anything that isn't a solid cube
	 * and doesn't lie flat. Seen from above a lantern, a sign or a flower's crossed planes is a bare
	 * sliver — a cross model viewed exactly edge-on disappears entirely — so the grid shows the face.
	 */
	private static boolean isSideOnBlock(BlockState state) {
		return !isTopDownBlock(state) && !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	/**
	 * Uniform scale that keeps a block-entity-rendered block inside its cell. Signs are the odd one
	 * out: vanilla draws their board up to y ≈ 1.083 (see {@code SignRenderer.translateSign}), so at
	 * 1:1 they spill over the cell above.
	 */
	static float berFitScale(BlockState state) {
		if (state.getBlock() instanceof SignBlock) return 0.86f;
		// Banners never reach here: they are drawn full-size across their two cells (see drawBannerSlice).
		return 1.0f;
	}

	/** Extra downward nudge (in block units) a block-entity model needs to sit in its cell. */
	private static float berDropOffset(BlockState state) {
		return state.getBlock() instanceof SignBlock ? 0.09f : 0.0f;
	}

	/**
	 * Cells a block covers on the layer below it: a banner's cloth hangs into the one underneath.
	 * The banner's upper half is drawn in its own cell, the lower half in the reserved cell — see
	 * {@link #drawBannerSlice}.
	 */
	private static boolean reservesBelow(BlockState state) {
		return state.getBlock() instanceof AbstractBannerBlock;
	}

	/** A standing banner's visual height in block units: pole top at y ≈ 1.83 (42/16 · ⅔ pole + base). */
	private static final float BANNER_HEIGHT = 1.83f;

	/** True for a cell reserved by a banner one layer up — the cell that holds the cloth's lower half. */
	private boolean isBannerFootprint(@Nullable CompoundTag tag) {
		if (tag == null || !tag.getBoolean("occupied") || !tag.contains("own_l")) return false;
		int ol = tag.getInt("own_l"), ox = tag.getInt("own_x"), oz = tag.getInt("own_z");
		if (ol < 0 || ol >= size || ox < 0 || ox >= size || oz < 0 || oz >= size) return false;
		BlockState owner = grid[ol][ox][oz];
		return owner != null && owner.getBlock() instanceof AbstractBannerBlock;
	}

	/**
	 * Draws one cell's half of a banner. A standing banner is nearly two blocks tall, so — like a
	 * painting's canvas — it is spread over its cells instead of being shrunk into one: the banner
	 * is drawn full-size, stretched to exactly two cells (scale 2/{@link #BANNER_HEIGHT}), and each
	 * cell scissors away the half that belongs to the other. {@code top} picks the anchor's (upper)
	 * half; the reserved cell below draws the lower one. The scissor works on batched BER geometry
	 * because {@code enableScissor}/{@code disableScissor} both flush the pending batch before
	 * changing the scissor state.
	 */
	private void drawBannerSlice(GuiGraphics graphics, @Nullable BlockState state, int cx, int cy, int cs, boolean top) {
		if (state == null || !(state.getBlock() instanceof EntityBlock eb)) return;
		BlockEntity be = eb.newBlockEntity(BlockPos.ZERO, state);
		if (be == null) return;
		be.setLevel(BlockPreviewHelper.previewLevel(Minecraft.getInstance().level));
		var ber = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be);
		if (ber == null) return;
		PoseStack pose = graphics.pose();
		// BER geometry is batched and only drawn at the next endBatch — a scissor around the render
		// call alone clips nothing (see drawGrid's endBatch). Flush what other cells queued first,
		// so the narrowed scissor can't eat it, then flush the banner while its cell scissor holds.
		graphics.bufferSource().endBatch();
		graphics.enableScissor((int) (cx * guiScale), (int) (cy * guiScale),
				(int) ((cx + cs) * guiScale), (int) ((cy + cs) * guiScale));
		pose.pushPose();
		pose.translate(cx + cs / 2.0f, cy + cs / 2.0f, 150.0F);
		pose.scale(cs, -cs, cs);
		pose.translate(-0.5F, -0.5F, -0.5F);
		// Stretch pole-plus-cloth (block-space y 0..BANNER_HEIGHT) onto two cells and slide the
		// wanted half into this cell's 0..1 window: y' = s·y − 1 shows the top half, y' = s·y the
		// bottom, meeting seamlessly at y = BANNER_HEIGHT/2.
		float s = 2.0F / BANNER_HEIGHT;
		pose.translate(0.5F, top ? -1.0F : 0.0F, 0.5F);
		pose.scale(s, s, s);
		pose.translate(-0.5F, 0.0F, -0.5F);
		BlockPreviewHelper.renderBlockEntity(be, ber, 0.0F, pose, graphics.bufferSource(),
				0xF000F0, OverlayTexture.NO_OVERLAY);
		graphics.bufferSource().endBatch();
		pose.popPose();
		graphics.disableScissor();
	}

	/** Properties the property sub-menu excludes: direction + multi-cell structural parts. */
	private static boolean isDirectionOrStructural(Property<?> p) {
		String n = p.getName();
		return n.equals("facing") || n.equals("horizontal_facing") || n.equals("axis")
				|| n.equals("rotation") || n.equals("bed_part") || n.equals("half");
	}

	/** Applies the stored non-direction overrides to a base state (used when painting Fixed blocks). */
	private BlockState stateWithOverrides(BlockState state) {
		if (propOverrides.isEmpty()) return state;
		BlockState s = state;
		for (String name : propOverrides.getAllKeys()) {
			Property<?> p = null;
			for (Property<?> pr : s.getProperties())
				if (pr.getName().equals(name)) { p = pr; break; }
			if (p == null) continue;
			try {
				Optional<?> v = p.getValue(propOverrides.getString(name));
				if (v.isPresent()) s = (BlockState) s.setValue((Property) p, (Comparable) v.get());
			} catch (Exception ignored) { }
		}
		return s;
	}

	private int gridX() {
		return Math.round(width / guiScale / 2.0f) - 191;
	}

	private int gridY() {
		return Math.round(height / guiScale / 2.0f) - GRID_PX / 2 - 8;
	}

	private static final int GRID_GAP = 6;
	/** Pixels the bottom (width) scroll bar is nudged below the current grid. */
	private static final int SCROLL_H_DOWN = 3;

	private int leftGridX() {
		return gridX() - GRID_PX - GRID_GAP;
	}

	private int rightGridX() {
		return gridX() + GRID_PX + GRID_GAP;
	}

	private int infoBaseY() {
		return gridY() + GRID_PX;
	}

	/** Top of the material palette, right under the button cluster that follows Export/Import. */
	private int paletteY() {
		return gridY() + 60;
	}

	@Nullable
	private Item selectedItem() {
		return selected >= 0 && selected < palette.size() ? palette.get(selected) : null;
	}

	@Nullable
	private Block selectedBlock() {
		return selectedItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;
	}

	/** Total count of {@code item} currently stocked in the builder's group inventory. */
	private int stockCount(Item item) {
		if (builder == null || item == Items.AIR) return 0;
		var inv = builder.groupInventory();
		int total = 0;
		int n = Math.min(inv.getContainerSize(), builder.activeInventorySize());
		for (int s = 0; s < n; s++) {
			ItemStack st = inv.getItem(s);
			if (st.getItem() == item) total += st.getCount();
		}
		return total;
	}

	@Nullable
	private RandomPool getPool(byte id) {
		if (id == 0) return null;
		for (RandomPool pool : pools)
			if (pool.id == id) return pool;
		return null;
	}

	@Nullable
	private RandomPool activePool() {
		return getPool(activePool);
	}

	private byte nextPoolId() {
		byte max = 0;
		for (RandomPool pool : pools)
			if (pool.id > max) max = pool.id;
		return (byte) (max + 1);
	}

	/**
	 * Whether the current selection can actually be painted facing {@code dir}. A block with only
	 * {@code HORIZONTAL_FACING} (or a rotation, like a standing sign) cannot point up or down, and a
	 * block with no direction property at all takes none of them — those buttons are drawn dead.
	 *
	 * <p>Random pools cover many blocks at once, so their facing mask stays fully editable.</p>
	 */
	private boolean facingSupported(Direction dir) {
		if (activePool() != null) return true;
		Item sel = selectedItem();
		if (isFrameItem(sel)) return true;                       // frames hang on any of the six faces
		if (isPaintingItem(sel)) return dir.getAxis().isHorizontal();
		Block block = selectedBlock();
		if (block == null) return false;                          // buckets, and an empty selection
		BlockState def = block.defaultBlockState();
		// A chain conveyor has no facing property, but its chain port points somewhere — the painted
		// facing is kept as a preview-only cell tag (see TileBuilder.CHAIN_FACING).
		if (TileBuilder.isChainConveyor(def)) return dir.getAxis().isHorizontal();
		if (def.hasProperty(BlockStateProperties.FACING) || def.hasProperty(BlockStateProperties.AXIS)) return true;
		if (def.hasProperty(BlockStateProperties.HORIZONTAL_FACING) || def.hasProperty(BlockStateProperties.ROTATION_16))
			return dir.getAxis().isHorizontal();
		return false;
	}

	/** True when the selection takes a facing at all. */
	private boolean hasAnyFacing() {
		for (Direction dir : FACINGS)
			if (facingSupported(dir)) return true;
		return false;
	}

	/** Snaps the painted facing onto one the selection can take, after the selection changes. */
	private void clampPaintFacing() {
		if (facingSupported(paintFacing)) return;
		for (Direction dir : FACINGS)
			if (facingSupported(dir)) {
				paintFacing = dir;
				return;
			}
	}

	private BlockState stateWithFacing(@Nullable Block block) {
		return block == null ? null : stateWithOverrides(applyHalf(applyFacing(block.defaultBlockState(), paintFacing)));
	}

	/**
	 * Applies the half toggle to blocks that share a cell top-and-bottom — stairs and trapdoors use
	 * {@code HALF}, slabs use {@code SLAB_TYPE} (which also has a double-height value). Direction
	 * alone can't say which side of the cell they sit on, and the Props menu excludes the property,
	 * so the facing row carries a dedicated button for it.
	 */
	private BlockState applyHalf(BlockState state) {
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE))
			return state.setValue(BlockStateProperties.SLAB_TYPE,
					paintHalf == 2 ? SlabType.DOUBLE : paintHalf == 1 ? SlabType.TOP : SlabType.BOTTOM);
		if (state.hasProperty(BlockStateProperties.HALF))
			return state.setValue(BlockStateProperties.HALF, paintHalf == 1 ? Half.TOP : Half.BOTTOM);
		return state;
	}

	/** True when the selected block is one the half toggle applies to. */
	private boolean selectionHasHalf() {
		Block block = selectedBlock();
		if (block == null) return false;
		BlockState def = block.defaultBlockState();
		return def.hasProperty(BlockStateProperties.SLAB_TYPE) || def.hasProperty(BlockStateProperties.HALF);
	}

	/** True when the selected block is a slab, which adds a third "double" value to the toggle. */
	private boolean selectionIsSlab() {
		Block block = selectedBlock();
		return block != null && block.defaultBlockState().hasProperty(BlockStateProperties.SLAB_TYPE);
	}

	private String halfLabel() {
		if (selectionIsSlab()) return paintHalf == 2 ? "Double" : paintHalf == 1 ? "Top" : "Bottom";
		return paintHalf == 1 ? "Top" : "Bottom";
	}

	/** Rect of the half toggle, tucked in after the six facing buttons. */
	private int[] halfButtonRect() {
		int dirY = infoBaseY() + 50;
		int dirX = leftGridX() + 50;
		return new int[]{dirX + FACINGS.length * 16 + 4, dirY, 54, 14};
	}

	private static BlockState applyFacing(BlockState state, Direction dir) {
		if (state.hasProperty(BlockStateProperties.FACING)) {
			state = state.setValue(BlockStateProperties.FACING, dir);
		} else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			if (dir.getAxis().isHorizontal())
				state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
		}
		if (state.hasProperty(BlockStateProperties.AXIS)) {
			state = state.setValue(BlockStateProperties.AXIS, dir.getAxis());
		}
		if (state.hasProperty(BlockStateProperties.ROTATION_16)) {
			int rot = switch (dir) {
				case SOUTH -> 0;
				case WEST -> 4;
				case NORTH -> 8;
				case EAST -> 12;
				default -> 0;
			};
			if (dir.getAxis().isHorizontal())
				state = state.setValue(BlockStateProperties.ROTATION_16, rot);
		}
		return state;
	}

	@Nullable
	private static Direction directionFromState(@Nullable BlockState state, @Nullable CompoundTag tag) {
		if (tag != null && tag.contains("entity") && tag.contains("facing")) {
			return Direction.values()[Math.floorMod(tag.getByte("facing"), 6)];
		}
		// A chain conveyor's painted port facing — the block itself has no facing property to read.
		if (tag != null && tag.contains(TileBuilder.CHAIN_FACING)) {
			return Direction.values()[Math.floorMod(tag.getByte(TileBuilder.CHAIN_FACING), 6)];
		}
		if (state == null) return null;
		if (state.hasProperty(BlockStateProperties.FACING))
			return state.getValue(BlockStateProperties.FACING);
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		if (state.hasProperty(BlockStateProperties.ROTATION_16)) {
			int rot = state.getValue(BlockStateProperties.ROTATION_16);
			return switch ((rot + 2) / 4) {
				case 0 -> Direction.SOUTH;
				case 1 -> Direction.WEST;
				case 2 -> Direction.NORTH;
				case 3 -> Direction.EAST;
				default -> Direction.SOUTH;
			};
		}
		return null;
	}

	/**
	 * The axis label for a block that has an axis and nothing else — a pillar, a Create cog or shaft.
	 *
	 * <p>These are not directional: an axis is a line, not an arrow. North and south are the same Z, east
	 * and west the same X, up and down the same Y, so labelling such a cell with one of the six compass
	 * letters names only half of each pair and makes the other half look like it did nothing. The axis is
	 * what the cell actually holds, so the axis is what it shows.</p>
	 */
	@Nullable
	private static String axisLabel(@Nullable BlockState state) {
		if (state == null || !state.hasProperty(BlockStateProperties.AXIS)) return null;
		if (state.hasProperty(BlockStateProperties.FACING) || state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return null; // it has a real facing; that is the more useful thing to show
		return switch (state.getValue(BlockStateProperties.AXIS)) {
			case X -> "X";
			case Y -> "Y";
			case Z -> "Z";
		};
	}

	@Override
	protected void init() {
		super.init();
		int contentW = 3 * GRID_PX + 2 * GRID_GAP + 152;
		int contentH = GRID_PX + 134;
		float sx = (float) width / contentW;
		float sy = (float) height / contentH;
		guiScale = Math.min(1.0f, Math.min(sx, sy) * 0.96f);

		buttons.clear();
		int gy = gridY();
		int gx = gridX();
		int bx = rightGridX() + GRID_PX + 8;

		// Uniform button width so "Build and close" fits its label and every button matches.
		int btnW = 0;
		for (String l : new String[]{"▲ Layer +", "▼ Layer −", "Fill layer", "Clear layer",
				"Preview", "Build and close", "Save progress", "Save & close", "Help"})
			btnW = Math.max(btnW, font.width(l));
		btnW += 12;
		int btnH = 14;
		int gap = 6;

		buttons.add(new Btn(gx + GRID_PX - 32, gy - 44, 16, 14, "+", () -> zoomBy(1)));
		buttons.add(new Btn(gx + GRID_PX - 16, gy - 44, 16, 14, "−", () -> zoomBy(-1)));

		// Blueprint file export / import, side by side above the button column.
		int half = (btnW - 4) / 2;
		buttons.add(new Btn(bx, gy - 44, half, btnH, "Export", this::exportBlueprint));
		buttons.add(new Btn(bx + half + 4, gy - 44, btnW - half - 4, btnH, "Import", this::importBlueprint));

		// Top cluster, tucked a few px under the Export/Import row.
		int topY = gy - 26;
		buttons.add(new Btn(bx, topY, btnW, btnH, "▲ Layer +", () -> layer = Math.min(size - 1, layer + 1)));
		buttons.add(new Btn(bx, topY + 16, btnW, btnH, "▼ Layer −", () -> layer = Math.max(0, layer - 1)));
		buttons.add(new Btn(bx, topY + 32, btnW, btnH, "Fill layer", this::fillLayer));
		buttons.add(new Btn(bx, topY + 48, btnW, btnH, "Clear layer", this::clearLayer));
		buttons.add(new Btn(bx, topY + 64, btnW, btnH, "Preview", () -> preview = !preview));

		// Bottom cluster: pinned to the panel bottom, equal gaps up to Build & close.
		int helpY = gy + GRID_PX + 80 - btnH - 6; // 6px above the panel's bottom edge
		int saveCloseY = helpY - btnH - gap;
		int saveProgY = saveCloseY - btnH - gap;
		int buildY = saveProgY - btnH - gap;
		buttons.add(new Btn(bx, buildY, btnW, btnH, "Build and close", () -> {
			PacketHandler.sendToServer(new PacketBuilderArm(location, true, true));
			onClose();
		}));
		buttons.add(new Btn(bx, saveProgY, btnW, btnH, "Save progress", this::saveProgress));
		buttons.add(new Btn(bx, saveCloseY, btnW, btnH, "Save & close", this::onClose));
		buttons.add(new Btn(bx, helpY, btnW, btnH, "Help", () -> helpOpen = true));
	}

	/** Saves the blueprint to the tile without leaving the editor; each save also adds a backup. */
	private void saveProgress() {
		sendGrid();
		status("Progress saved");
	}

	/** Fills the current layer with whatever is active: the Fixed material or the active pool. */
	private void fillLayer() {
		for (int x = 0; x < size; x++)
			for (int z = 0; z < size; z++)
				paintCell(x, z);
	}

	private void clearLayer() {
		for (int x = 0; x < size; x++)
			for (int z = 0; z < size; z++)
				eraseCell(layer, x, z);
	}

	/** Paints one cell of the current layer according to the active mode. */
	private void paintCell(int x, int z) {
		// Cells claimed by a neighbouring bed head or painting are reserved: erase the owner first.
		if (isOccupied(layer, x, z)) return;
		// Replace-paint toggle (air) overrides the selected block and pools; fluids use buckets.
		if (replaceMode == 1) { setCell(x, z, Blocks.AIR.defaultBlockState(), (byte) 0, null); return; }
		RandomPool pool = activePool();
		if (pool != null) {
			BlockState state = randomPreviewState(pool);
			if (state == null) return;
			setCell(x, z, state, pool.id, null);
			return;
		}
		Item item = selectedItem();
		if (isEndCrystalItem(item)) {
			// End-crystal cells: AIR grid state + an entity marker tag, no facing (a crystal just
			// stands in its cell).
			CompoundTag tag = new CompoundTag();
			tag.putString("entity", "minecraft:end_crystal");
			clearReserved(layer, x, z);
			grid[layer][x][z] = Blocks.AIR.defaultBlockState();
			cellPool[layer][x][z] = 0;
			cellNbt[layer][x][z] = tag;
			return;
		}
		if (isFrameItem(item)) {
			// Item-frame cells: AIR grid state + an entity marker tag; the framed item (set via
			// Shift+click) survives repainting so changing the facing doesn't clear it.
			CompoundTag tag = new CompoundTag();
			tag.putString("entity", item == Items.GLOW_ITEM_FRAME ? "minecraft:glow_item_frame" : "minecraft:item_frame");
			tag.putByte("facing", (byte) paintFacing.ordinal());
			CompoundTag prev = cellNbt[layer][x][z];
			if (prev != null && prev.contains("item")) tag.putString("item", prev.getString("item"));
			clearReserved(layer, x, z);
			grid[layer][x][z] = Blocks.AIR.defaultBlockState();
			cellPool[layer][x][z] = 0;
			cellNbt[layer][x][z] = tag;
			return;
		}
		if (isPaintingItem(item)) {
			paintPainting(x, z);
			return;
		}
		BlockState here = grid[layer][x][z];
		if (item instanceof BucketItem bucket) {
			// A bucket paints the fluid it holds (water, lava, or any mod fluid).
			Fluid fluid = bucket.content;
			// A water bucket over a waterloggable block waterlogs it rather than washing it away.
			// Idempotent: painting the same cell again (or dragging across it) must not fall through
			// and replace the block with a water source. Only water waterlogs; lava always paints.
			if (fluid.isSame(Fluids.WATER) && here != null
					&& here.hasProperty(BlockStateProperties.WATERLOGGED)) {
				if (!here.getValue(BlockStateProperties.WATERLOGGED))
					setCell(x, z, here.setValue(BlockStateProperties.WATERLOGGED, true),
							cellPool[layer][x][z], cellNbt[layer][x][z]);
				return;
			}
			// Always paint the fluid's *source* state. Vanilla encodes a full fluid as level = 0;
			// level 15 is a nearly-empty falling fluid that drains away as soon as it is placed.
			if (fluid instanceof net.minecraft.world.level.material.FlowingFluid flowing)
				fluid = flowing.getSource();
			BlockState fluidState = fluid.defaultFluidState().createLegacyBlock();
			if (fluidState != null && !fluidState.isAir()) {
				if (fluidState.hasProperty(BlockStateProperties.LEVEL))
					fluidState = fluidState.setValue(BlockStateProperties.LEVEL, 0);
				setCell(x, z, fluidState, (byte) 0, null);
				return;
			}
		}
		BlockState state = stateWithFacing(selectedBlock());
		if (state == null) return;
		// Painting a waterloggable block into a cell that already holds water floods it, the way
		// placing a block in water does. Nothing else in the editor sets waterlogging.
		if (here != null && isWaterBlock(here) && state.hasProperty(BlockStateProperties.WATERLOGGED))
			state = state.setValue(BlockStateProperties.WATERLOGGED, true);
		CompoundTag data = null;
		// A chain conveyor's facing can't live in the blockstate (it has no facing property), so the
		// painted facing rides along as a preview-only tag; placement strips it (TileBuilder).
		if (TileBuilder.isChainConveyor(state) && paintFacing.getAxis().isHorizontal()) {
			data = new CompoundTag();
			data.putByte(TileBuilder.CHAIN_FACING, (byte) paintFacing.ordinal());
		}
		setCell(x, z, state, (byte) 0, data);
	}

	/** True for a water (not lava) fluid cell — the thing a block painted over it gets logged with. */
	private static boolean isWaterBlock(BlockState state) {
		return state.getBlock() == Blocks.WATER;
	}

	/** Default painting variant id used when a painting cell is first placed (a 1×1 art). */
	private static final String DEFAULT_PAINTING = "minecraft:kebab";

	/** Cell size (width, height) in blocks of a painting variant; falls back to 1×1 if unknown. */
	private static int[] paintingCells(@Nullable String variantId) {
		// One definition of a painting's footprint, shared with the tile that places it — the editor and
		// the placement must agree on how many cells a canvas covers, or the two drift apart.
		return TileBuilder.paintingCells(Minecraft.getInstance().level, variantId);
	}

	/**
	 * Paints a painting anchored at (x, z) on the current layer: the anchor cell carries the
	 * painting entity marker + variant, and the remaining cells it covers (its width along the
	 * wall, its height up the layers) are reserved so nothing else is painted through the art.
	 */
	private void paintPainting(int x, int z) {
		CompoundTag prev = cellNbt[layer][x][z];
		String variant = prev != null && prev.contains("variant") ? prev.getString("variant") : DEFAULT_PAINTING;
		Direction dir = paintFacing.getAxis().isHorizontal() ? paintFacing : Direction.NORTH;
		clearReserved(layer, x, z); // free the previous occupant's cells (an older art, a bed…)
		CompoundTag tag = new CompoundTag();
		tag.putString("entity", "minecraft:painting");
		tag.putByte("facing", (byte) dir.ordinal());
		tag.putString("variant", variant);
		grid[layer][x][z] = Blocks.AIR.defaultBlockState();
		cellPool[layer][x][z] = 0;
		cellNbt[layer][x][z] = tag;
		writeReserved(layer, x, z, (byte) 0);
	}

	/**
	 * One cell claimed by the block at another cell. {@code state} is the real blockstate that goes
	 * there (a door's upper half, a bed's head) or null when the cell is only visually covered (a
	 * painting's art, the space a banner's cloth hangs into).
	 */
	private record Reserved(int l, int x, int z, @Nullable BlockState state) {
	}

	/** A cell whose content belongs to the block at another cell: drawn dim, and not paintable. */
	private boolean isOccupied(int l, int x, int z) {
		CompoundTag tag = cellNbt[l][x][z];
		return tag != null && tag.getBoolean("occupied");
	}

	/** Marks a cell as filled by the block at (l, x, z), remembering that owner so erasing works. */
	private static CompoundTag occupiedTag(int l, int x, int z) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("occupied", true);
		tag.putInt("own_l", l);
		tag.putInt("own_x", x);
		tag.putInt("own_z", z);
		return tag;
	}

	/**
	 * Every cell beyond its own that the block at (l, x, z) fills: a door's or tall plant's upper
	 * half, a bed's head, the cells a painting's art covers, and the cell a banner's cloth hangs
	 * into below it. Empty for ordinary one-cell blocks.
	 */
	private List<Reserved> reservedCells(int l, int x, int z) {
		List<Reserved> out = new ArrayList<>();
		BlockState state = grid[l][x][z];
		CompoundTag tag = cellNbt[l][x][z];
		if (isPaintingTag(tag)) {
			int[] wh = paintingCells(tag.getString("variant"));
			Direction dir = Direction.values()[Math.floorMod(tag.getByte("facing"), 6)];
			if (!dir.getAxis().isHorizontal()) dir = Direction.NORTH;
			int[] step = gridDelta(dir.getClockWise().getNormal());
			for (int i = 0; i < wh[0]; i++)
				for (int j = 0; j < wh[1]; j++)
					if (i != 0 || j != 0)
						addReserved(out, l + j, x + step[0] * i, z + step[2] * i, null);
			return out;
		}
		if (state == null || state.isAir()) return out;
		for (var e : TileBuilder.companionStates(state).entrySet()) {
			int[] d = gridDelta(e.getKey());
			addReserved(out, l + d[1], x + d[0], z + d[2], e.getValue());
		}
		// A banner's cloth hangs into the cell on the layer below, which nothing else may fill.
		if (reservesBelow(state)) addReserved(out, l - 1, x, z, null);
		return out;
	}

	private void addReserved(List<Reserved> out, int l, int x, int z, @Nullable BlockState state) {
		if (l < 0 || l >= size || x < 0 || x >= size || z < 0 || z >= size) return;
		out.add(new Reserved(l, x, z, state));
	}

	/** Stamps the reserved cells of the block at (l, x, z), pointing each back at that owner. */
	private void writeReserved(int l, int x, int z, byte poolId) {
		for (Reserved r : reservedCells(l, x, z)) {
			grid[r.l()][r.x()][r.z()] = r.state() != null ? r.state() : Blocks.AIR.defaultBlockState();
			cellPool[r.l()][r.x()][r.z()] = r.state() != null ? poolId : 0;
			cellNbt[r.l()][r.x()][r.z()] = occupiedTag(l, x, z);
		}
	}

	/** Frees the reserved cells of the block at (l, x, z). The owner cell itself is left alone. */
	private void clearReserved(int l, int x, int z) {
		for (Reserved r : reservedCells(l, x, z))
			if (isOccupied(r.l(), r.x(), r.z())) {
				grid[r.l()][r.x()][r.z()] = null;
				cellPool[r.l()][r.x()][r.z()] = 0;
				cellNbt[r.l()][r.x()][r.z()] = null;
			}
	}

	/** Writes one cell of the current layer, then stamps every extra cell that block fills. */
	private void setCell(int x, int z, BlockState state, byte poolId, @Nullable CompoundTag data) {
		clearReserved(layer, x, z); // painting over a door / bed / banner frees what it held
		grid[layer][x][z] = state;
		cellPool[layer][x][z] = poolId;
		cellNbt[layer][x][z] = data;
		writeReserved(layer, x, z, poolId);
	}

	/**
	 * Clears a cell. Erasing a reserved cell erases the block that owns it, and erasing a block
	 * frees everything it reserved, so a door, bed, painting or banner always leaves together.
	 */
	private void eraseCell(int l, int x, int z) {
		CompoundTag tag = cellNbt[l][x][z];
		if (tag != null && tag.getBoolean("occupied") && tag.contains("own_l")) {
			int ol = tag.getInt("own_l"), ox = tag.getInt("own_x"), oz = tag.getInt("own_z");
			boolean inBounds = ol >= 0 && ol < size && ox >= 0 && ox < size && oz >= 0 && oz < size;
			if (inBounds && (ol != l || ox != x || oz != z)) {
				eraseOwner(ol, ox, oz);
				return;
			}
		}
		BlockState state = grid[l][x][z];
		// Blueprints painted before cells recorded their owner: walk back from a door's upper half
		// or a bed's head to the base that placed it.
		if (state != null && (tag == null || !tag.contains("own_l")) && TileBuilder.isSecondaryState(state)) {
			Vec3i off = state.hasProperty(BlockStateProperties.BED_PART)
					? state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite().getNormal()
					: new Vec3i(0, -1, 0);
			int[] d = gridDelta(off);
			int bl = l + d[1], bx = x + d[0], bz = z + d[2];
			if (bl >= 0 && bl < size && bx >= 0 && bx < size && bz >= 0 && bz < size
					&& grid[bl][bx][bz] != null && grid[bl][bx][bz].is(state.getBlock())) {
				eraseOwner(bl, bx, bz);
				grid[l][x][z] = null;
				cellPool[l][x][z] = 0;
				cellNbt[l][x][z] = null;
				return;
			}
		}
		eraseOwner(l, x, z);
	}

	/** Clears a block and every cell it reserved. */
	private void eraseOwner(int l, int x, int z) {
		clearReserved(l, x, z);
		grid[l][x][z] = null;
		cellPool[l][x][z] = 0;
		cellNbt[l][x][z] = null;
	}

	/**
	 * Converts a world-space companion offset into grid deltas {x, layer, z}: the canvas x axis
	 * runs along the region's "right", z along its depth, both derived from the build direction.
	 */
	private int[] gridDelta(Vec3i off) {
		Direction depth = builder != null ? builder.groupDirection() : Direction.NORTH;
		Direction right = depth.getClockWise();
		int dx = off.getX() * right.getStepX() + off.getZ() * right.getStepZ();
		int dz = off.getX() * depth.getStepX() + off.getZ() * depth.getStepZ();
		return new int[]{dx, off.getY(), dz};
	}

	/** A representative state for painting/ghosting a pool cell (placement re-rolls for real). */
	@Nullable
	private BlockState randomPreviewState(RandomPool pool) {
		Block block = pool.blocks.isEmpty()
				? selectedBlock()
				: pool.blocks.get(RANDOM.nextInt(pool.blocks.size()));
		if (block == null) return null;
		Direction dir = pool.dir ? randomDirFromMask(pool.dirMask) : paintFacing;
		return applyFacing(block.defaultBlockState(), dir);
	}

	private static Direction randomDirFromMask(byte mask) {
		List<Direction> dirs = new ArrayList<>(6);
		for (int i = 0; i < 6; i++)
			if ((mask & (1 << i)) != 0) dirs.add(FACINGS[i]);
		return dirs.isEmpty() ? Direction.NORTH : dirs.get(RANDOM.nextInt(dirs.size()));
	}

	private int poolColor(RandomPool pool) {
		return pool.dir ? COLOR_RD_POOL : COLOR_R_POOL;
	}

	/**
	 * Draws one {@code size×size} blueprint layer into the 256px window at (gx, gy). The canvas is
	 * centred within the window and panned by ({@code panX}, {@code panY}); zooming in magnifies
	 * cells and, once past 100%, scroll bars let you pan around the cropped view.
	 */
	private void drawGrid(GuiGraphics graphics, int gx, int gy, int layer, @Nullable String label, int labelColor, int gridLineW, boolean drawScroll, int px, int py) {
		if (label != null) graphics.drawString(font, label, gx, gy - 12, labelColor, false);
		// Clip every grid to its own window so the 3D block models (drawn as real rotated
		// cubes) can't bleed past the edges into the neighbouring side grids.
		// enableScissor() multiplies by the window's gui scale but NOT this screen's extra
		// guiScale, so pre-multiply the coords by guiScale to land in the right screen rect.
		graphics.enableScissor((int) (gx * guiScale), (int) (gy * guiScale),
				(int) ((gx + GRID_PX) * guiScale), (int) ((gy + GRID_PX) * guiScale));
		int gc = gridCell();
		int drawW = size * gc;
		int ox = gx + (GRID_PX - drawW) / 2 + px;
		int oy = gy + (GRID_PX - drawW) / 2 + py;
		for (int x = 0; x < size; x++)
			for (int row = 0; row < size; row++) {
				int d = size - 1 - row;
				int cx = ox + x * gc, cy = oy + row * gc;
				if (cx + gc <= gx || cx >= gx + GRID_PX || cy + gc <= gy || cy >= gy + GRID_PX) continue;
				renderCell(graphics, grid[layer][x][d], cx, cy, cellPool[layer][x][d], gc, cellNbt[layer][x][d], x, d);
			}
		graphics.bufferSource().endBatch();
		for (int i = 0; i <= size; i++) {
			int lx = ox + i * gc;
			if (lx >= gx && lx <= gx + GRID_PX)
				graphics.fill(lx, gy, lx + gridLineW, gy + GRID_PX, COLOR_GRID_LINE);
			int ly = oy + i * gc;
			if (ly >= gy && ly <= gy + GRID_PX)
				graphics.fill(gx, ly, gx + GRID_PX, ly + gridLineW, COLOR_GRID_LINE);
		}
		graphics.disableScissor();
		// Scroll bars are drawn outside the grid's scissor so the vertical one can sit in the
		// gap between the current and next grids and the bottom one can hang below the window.
		if (drawScroll && drawW > GRID_PX) drawScrollBars(graphics, gx, gy, drawW);
	}

	/** Draws (and records hit rects for) the centre grid's scroll bars when the view overflows. */
	private void drawScrollBars(GuiGraphics graphics, int gx, int gy, int drawW) {
		int max = (drawW - GRID_PX) / 2;
		double t = (panY + max) / (2.0 * max); // 0..1
		double frac = (double) GRID_PX / drawW;
		int thumbLen = Math.max(6, (int) (GRID_PX * frac));
		// Vertical bar, parked in the gap between the current and next grids.
		int vBarX = gx + GRID_PX + (GRID_GAP - vThumbW) / 2;
		graphics.fill(vBarX, gy, vBarX + vThumbW, gy + GRID_PX, 0x66000000);
		vThumbX = vBarX;
		vThumbY = gy + (int) (t * (GRID_PX - thumbLen));
		vThumbH = thumbLen;
		graphics.fill(vThumbX, vThumbY, vThumbX + vThumbW, vThumbY + vThumbH, COLOR_SELECT);
		t = (panX + max) / (2.0 * max);
		hThumbX = gx + (int) (t * (GRID_PX - thumbLen));
		hThumbY = gy + GRID_PX + SCROLL_H_DOWN;
		hThumbW = thumbLen;
		graphics.fill(gx, hThumbY, gx + GRID_PX, hThumbY + hThumbH, 0x66000000);
		graphics.fill(hThumbX, hThumbY, hThumbX + hThumbW, hThumbY + hThumbH, COLOR_SELECT);
	}

	/** BlockState properties that left-click cycles (stacked count, repeater delay). */
	private static final java.util.Set<String> CYCLE_INT = java.util.Set.of("candles", "pickles", "eggs", "delay");
	/** BlockState booleans that left-click toggles (powered / inverted / comparator). */
	private static final java.util.Set<String> CYCLE_BOOL = java.util.Set.of("powered", "inverted", "comparator");

	/** Biome tint of the block at the builder's position (-1 when the block has no tint). */
	private int biomeColor(BlockState state) {
		if (builder == null) return -1;
		BlockColors bc = Minecraft.getInstance().getBlockColors();
		return bc.getColor(state, builder.getLevel(), builder.getBlockPos(), 0);
	}

	/** The stacked-count property of a block (candles / sea pickles / turtle eggs), or null. */
	@Nullable
	private static IntegerProperty countProperty(@Nullable BlockState state) {
		if (state == null) return null;
		for (Property<?> p : state.getProperties())
			if (p instanceof IntegerProperty ip
					&& (p.getName().equals("candles") || p.getName().equals("pickles") || p.getName().equals("eggs")))
				return ip;
		return null;
	}

	/** The stacked-block count to show on a cell (candles/pickles/eggs), or 0. */
	private static int countValue(@Nullable BlockState state) {
		IntegerProperty p = countProperty(state);
		if (p == null) return 0;
		int v = state.getValue(p);
		return v > 1 ? v : 0;
	}

	/** Cycles a left-clickable property of the block (count, repeater delay, on/off…). */
	@Nullable
	private static BlockState cycleState(BlockState s) {
		for (Property<?> p : s.getProperties()) {
			String name = p.getName();
			if (p instanceof IntegerProperty ip && CYCLE_INT.contains(name)) {
				int v = s.getValue(ip);
				int max = Collections.max(ip.getPossibleValues());
				return s.setValue(ip, v >= max ? Collections.min(ip.getPossibleValues()) : v + 1);
			}
			if (p instanceof BooleanProperty bp && CYCLE_BOOL.contains(name))
				return s.setValue(bp, !s.getValue(bp));
		}
		return null;
	}

	private void renderCell(GuiGraphics graphics, BlockState state, int cx, int cy, byte poolId, int cs,
							@Nullable CompoundTag tag, int gridX, int gridZ) {
		PoseStack pose = graphics.pose();
		// Reserved cells draw whatever they actually hold — a bed's head, a door's upper half, the
		// top of a rose bush — so a multi-cell block reads as one object. Cells that a painting's art
		// or a banner's cloth merely cover hold AIR, which has no block model of its own: asking the
		// dispatcher for one yields the missing-texture model, quads and all.
		if (isPaintingFootprint(tag)) {
			// A cell the canvas hangs across shows its own piece of the art, so the painting reads as one
			// picture spread over its cells. If the variant has no texture to slice, every cell falls back
			// to the same painting icon the anchor uses — never a red X, which read as an error rather
			// than "this cell is part of a painting".
			int ol = tag.getInt("own_l"), ox = tag.getInt("own_x"), oz = tag.getInt("own_z");
			if (!drawPaintingSlice(graphics, cellNbt[ol][ox][oz], gridX - ox, gridZ - oz, layer - ol, cx, cy, cs)) {
				pose.pushPose();
				pose.translate(cx, cy, 100);
				pose.scale(cs / 16.0f, cs / 16.0f, 1);
				graphics.renderItem(new ItemStack(Items.PAINTING), 0, 0);
				pose.popPose();
			}
			return;
		}
		// The cell a banner's cloth hangs into shows the banner's lower half, so the banner reads
		// as one two-cell object rather than a shrunken icon over a blank reserved cell.
		if (isBannerFootprint(tag)) {
			drawBannerSlice(graphics, grid[tag.getInt("own_l")][tag.getInt("own_x")][tag.getInt("own_z")],
					cx, cy, cs, false);
			return;
		}
		if (isPaintingTag(tag)) {
			// The anchor cell is the painting's bottom-left piece.
			if (!drawPaintingSlice(graphics, tag, 0, 0, 0, cx, cy, cs)) {
				pose.pushPose();
				pose.translate(cx, cy, 100);
				pose.scale(cs / 16.0f, cs / 16.0f, 1);
				graphics.renderItem(new ItemStack(Items.PAINTING), 0, 0);
				pose.popPose();
			}
		} else if (tag != null && tag.contains("entity")) {
			String ent = tag.getString("entity");
			Item icon = ent.contains("end_crystal") ? Items.END_CRYSTAL
					: ent.contains("glow") ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME;
			pose.pushPose();
			pose.translate(cx, cy, 100);
			pose.scale(cs / 16.0f, cs / 16.0f, 1);
			graphics.renderItem(new ItemStack(icon), 0, 0);
			pose.popPose();
			if (tag.contains("item")) {
				Item framed = BuiltInRegistries.ITEM.get(ResourceLocation.parse(tag.getString("item")));
				if (framed != null && framed != Items.AIR) {
					pose.pushPose();
					pose.translate(cx + cs * 0.25f, cy + cs * 0.25f, 250);
					pose.scale(cs / 32.0f, cs / 32.0f, 1);
					graphics.renderItem(new ItemStack(framed), 0, 0);
					pose.popPose();
				}
			}
		} else if (state != null && !state.isAir()) {
			if (state.getBlock() instanceof AbstractBannerBlock) {
				// The banner's own cell holds its upper half; the reserved cell below draws the rest.
				drawBannerSlice(graphics, state, cx, cy, cs, true);
			} else if (BlockPreviewHelper.isFluid(state)) {
				// Fluids have no block model: fill the cell with the fluid's own still sprite, tinted the
				// way the fluid tints itself. A flat colour made every mod fluid look like water.
				int tint = BlockPreviewHelper.fluidTint(state, null, null);
				pose.pushPose();
				pose.translate(0, 0, 150);
				RenderSystem.setShaderColor(((tint >> 16) & 0xFF) / 255f, ((tint >> 8) & 0xFF) / 255f, (tint & 0xFF) / 255f, 1f);
				graphics.blit(cx + 1, cy + 1, 0, cs - 2, cs - 2, BlockPreviewHelper.fluidSprite(state, null, null));
				RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
				pose.popPose();
			} else {
				BlockRenderDispatcher brd = Minecraft.getInstance().getBlockRenderer();
				BakedModel model = brd.getBlockModel(state);
				ModelData modelData = BlockPreviewHelper.modelData(model, state, null, null);

				// The block's own renderer goes first, and whether it draws anything decides the rest.
				//
				// A block-entity renderer is not only for blocks with no model: it is also where the parts a
				// model cannot hold live — a chest's whole body, but equally a Create press's head, a deployer's
				// pole, the shaft inside a casing. Those renderers bow out entirely when Flywheel is on (Flywheel
				// draws them, and only for blocks really in the world), so they draw nothing here, and the block
				// model on its own is a machine with its moving parts missing. When that happens the whole shape
				// is in the block's item model — Create ships a separate, complete one for exactly this — so the
				// cell draws that instead of the half-a-machine block model.
				Block block = state.getBlock();
				BlockEntity be = block instanceof EntityBlock eb ? eb.newBlockEntity(BlockPos.ZERO, state) : null;
				// The ghost gets a stand-in for the client level, not the client level itself. It needs *a*
				// level (a level-less BedRenderer draws both halves of the bed facing south, and Create's
				// renderers skip a level-less entity outright), but if it were the client's own level,
				// Flywheel would claim Create's machines and draw nothing here. See BlockPreviewHelper.
				if (be != null) be.setLevel(BlockPreviewHelper.previewLevel(Minecraft.getInstance().level));
				var ber = be != null ? Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be) : null;

				boolean berDrew = false;
				if (ber != null) {
					if (tag != null && tag.contains("front_text", Tag.TAG_COMPOUND)) {
						try {
							CompoundTag beTag = be.saveWithoutMetadata(Minecraft.getInstance().level.registryAccess());
							beTag.merge(tag);
							be.loadWithComponents(beTag, Minecraft.getInstance().level.registryAccess());
						} catch (Exception ignored) {
						}
					}
					// Centre the block's 0..1 cube on the cell, flip Y (GUI space is Y-down) and tilt top-down
					// unless the block is one of the upright ones, so beds lie flat while signs face the camera.
					pose.pushPose();
					pose.translate(cx + cs / 2.0f, cy + cs / 2.0f, 150.0F);
					pose.scale(cs, -cs, cs);
					if (!isSideOnBlock(state)) pose.mulPose(Axis.XP.rotationDegrees(90));
					float fit = berFitScale(state);
					if (fit != 1.0F) pose.scale(fit, fit, fit);
					float drop = berDropOffset(state);
					if (drop != 0.0F) pose.translate(0.0F, -drop, 0.0F);
					pose.translate(-0.5F, -0.5F, -0.5F);
					berDrew = BlockPreviewHelper.renderBlockEntity(be, ber, 0.0F, pose, graphics.bufferSource(),
							0xF000F0, OverlayTexture.NO_OVERLAY);
					// A chain conveyor's chain port, turned to the painted facing — Create only draws
					// it per chain connection, which a blueprint cell doesn't have.
					if (tag != null && tag.contains(TileBuilder.CHAIN_FACING) && TileBuilder.isChainConveyor(state))
						BlockPreviewHelper.renderChainGuard(pose, graphics.bufferSource(), state,
								Direction.values()[Math.floorMod(tag.getByte(TileBuilder.CHAIN_FACING), 6)],
								0xF000F0, OverlayTexture.NO_OVERLAY);
					pose.popPose();
				}

				// The renderer draws the parts a model cannot hold (a press's head, a conveyor's wheel); the
				// block model draws the base. A machine needs both, so both are drawn.
				boolean hasModel = BlockPreviewHelper.hasQuads(model, state, modelData);
				// Only when neither had anything to show is the item model worth a try.
				boolean useItemModel = !berDrew && !hasModel;
				ItemStack itemStack = useItemModel ? new ItemStack(block) : ItemStack.EMPTY;
				if (hasModel) {
					pose.pushPose();
					pose.translate(cx + cs / 2.0f, cy + cs / 2.0f, 150.0F);
					pose.scale(cs, -cs, cs);
					// Anything that isn't a solid cube stands on the Y axis instead of being tilted flat, so its
					// silhouette is visible rather than edge-on.
					if (!isSideOnBlock(state)) pose.mulPose(Axis.XP.rotationDegrees(90));
					pose.translate(-0.5F, -0.5F, -0.5F);
					VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.cutoutMipped());
					// Tint only the block's tinted quads (grass, foliage) to the builder's biome colour.
					float tr = 1.0F, tg = 1.0F, tb = 1.0F;
					int bc = biomeColor(state);
					if (bc != -1) {
						tr = ((bc >> 16) & 0xFF) / 255.0F;
						tg = ((bc >> 8) & 0xFF) / 255.0F;
						tb = (bc & 0xFF) / 255.0F;
					}
					// Through the model's own render types and model data — a dynamic model (connected textures,
					// Create's) builds its quads from those, and the vanilla overload passes neither.
					BlockPreviewHelper.render(pose, consumer, state, model, modelData,
							tr, tg, tb, 0xF000F0, OverlayTexture.NO_OVERLAY);
					pose.popPose();
				} else if (useItemModel && !itemStack.isEmpty()) {
					// Last resort, for a block with no model and a renderer that gave us nothing. Drawn as a 3-D
					// block in the cell rather than a flat inventory icon, and turned to the cell's facing by hand:
					// an item model has none of the blockstate's rotation baked in.
					pose.pushPose();
					pose.translate(cx + cs / 2.0f, cy + cs / 2.0f, 150.0F);
					pose.scale(cs, -cs, cs);
					if (!isSideOnBlock(state)) pose.mulPose(Axis.XP.rotationDegrees(90));
					BlockPreviewHelper.applyStateRotation(pose, state);
					var itemRenderer = Minecraft.getInstance().getItemRenderer();
					itemRenderer.render(itemStack, ItemDisplayContext.NONE, false, pose, graphics.bufferSource(),
							0xF000F0, OverlayTexture.NO_OVERLAY,
							itemRenderer.getModel(itemStack, Minecraft.getInstance().level, null, 0));
					pose.popPose();
				}
				// Waterlogged blocks: tint the cell with a thin sheet of water over the block.
				if (state.hasProperty(BlockStateProperties.WATERLOGGED)
						&& state.getValue(BlockStateProperties.WATERLOGGED)) {
					pose.pushPose();
					pose.translate(0, 0, 160);
					graphics.fill(cx + 1, cy + 1, cx + cs - 1, cy + cs - 1, 0x802E6FB0);
					pose.popPose();
				}
			}
		}
		// Edited-cell marker (sign text / framed item): a small accent square in the corner.
		// Reservation tags aren't edits, so they don't earn one.
		if (tag != null && !tag.getBoolean("occupied") && cs >= 6) {
			pose.pushPose();
			pose.translate(0, 0, 300);
			graphics.fill(cx + cs - 4, cy + 1, cx + cs - 1, cy + 4, COLOR_SELECT);
			pose.popPose();
		}
		// Every glyph laid over a cell reads against that cell's own colour, so it stays legible on
		// white concrete and on coal blocks alike.
		int ink = contrastColor(state);
		// A pressure plate is a flat square from above, indistinguishable from the block it copies.
		if (state != null && state.getBlock() instanceof BasePressurePlateBlock && cs >= 8) {
			pose.pushPose();
			pose.translate(0, 0, 360);
			graphics.drawString(font, "P", cx + (cs - font.width("P")) / 2, cy + (cs - 8) / 2, ink, false);
			pose.popPose();
		}
		// Direction overlay (and a "W" when waterlogged) for frames, signs and blocks. An axis-only block
		// (a cog, a shaft, a pillar) shows its axis instead — it has no facing to show.
		Direction cellDir = directionFromState(state, tag);
		String axis = cellDir == null ? axisLabel(state) : null;
		boolean waterlogged = state != null && state.hasProperty(BlockStateProperties.WATERLOGGED)
				&& state.getValue(BlockStateProperties.WATERLOGGED);
		if ((cellDir != null || axis != null || waterlogged) && cs >= 6) {
			String dir = cellDir != null ? FACING_LABELS[cellDir.ordinal()] : axis != null ? axis : "";
			String combo = dir + (waterlogged ? "W" : "");
			pose.pushPose();
			pose.translate(0, 0, 350);
			graphics.drawString(font, combo, cx + cs - font.width(combo) - 6, cy + 2, ink, false);
			pose.popPose();
		}
		// Stacked-block count (candles / pickles / eggs).
		int cnt = countValue(state);
		if (cnt > 1 && cs >= 8) {
			pose.pushPose();
			pose.translate(0, 0, 360);
			graphics.drawString(font, String.valueOf(cnt), cx + 1, cy + cs - 9, ink, false);
			pose.popPose();
		}
		RandomPool pool = getPool(poolId);
		if (pool != null && cs >= 10) {
			String label = TileBuilder.poolLabel(pools, pool);
			int lw = font.width(label);
			pose.pushPose();
			pose.translate(0, 0, 200);
			graphics.drawString(font, label, cx + (cell - lw) / 2, cy + (cell - 7) / 2, ink, false);
			pose.popPose();
		}
	}

	/**
	 * Builds the hover tooltip for the hovered grid cell, in the same style as the R-pool tooltip:
	 * pool members for pool cells; a sign's text lines for sign cells; and, for any ordinary block
	 * with non-direction blockstate properties (candles=3, powered=true…), those properties.
	 * Returns an empty list when the cell has nothing worth showing.
	 */
	private List<Component> cellTooltip(int x, int z) {
		List<Component> lines = new ArrayList<>();
		BlockState state = grid[layer][x][z];
		CompoundTag tag = cellNbt[layer][x][z];
		RandomPool pool = getPool(cellPool[layer][x][z]);
		if (pool != null) {
			lines.add(Component.literal("§c" + TileBuilder.poolLabel(pools, pool) + " §7- pool"));
			for (Block b : pool.blocks)
				lines.add(Component.literal(" §7- ").append(b.getName()));
			return lines;
		}
		if (tag != null && tag.contains("front_text", Tag.TAG_COMPOUND)) {
			lines.add(Component.literal("§eSign text"));
			ListTag messages = tag.getCompound("front_text").getList("messages", Tag.TAG_STRING);
			boolean any = false;
			for (int i = 0; i < Math.min(4, messages.size()); i++) {
				try {
					Component c = Component.Serializer.fromJson(messages.getString(i), Minecraft.getInstance().level.registryAccess());
					if (c != null && !c.getString().isEmpty()) {
						lines.add(Component.literal(" §7> ").append(c));
						any = true;
					}
				} catch (Exception ignored) {
				}
			}
			if (!any) lines.add(Component.literal(" §7(empty)"));
			return lines;
		}
		if (state != null) {
			boolean added = false;
			for (Property<?> p : state.getProperties()) {
				if (isDirectionOrStructural(p)) continue;
				if (p.getName().equals("waterlogged")) continue;
				lines.add(Component.literal(" §7" + p.getName() + " = " + state.getValue(p)));
				added = true;
			}
			if (added) {
				lines.add(0, Component.literal("§b" + state.getBlock().getName().getString()));
				return lines;
			}
		}
		return lines;
	}

	/**
	 * The inverse of the cell texture's representative colour (its map colour); when the inverse
	 * lands too close to the original to read (mid greys), falls back to black/white by luminance.
	 */
	private static int contrastColor(@Nullable BlockState state) {
		int base = state != null ? state.getBlock().defaultMapColor().col & 0xFFFFFF : 0x000000;
		int inv = ~base & 0xFFFFFF;
		int lumBase = luminance(base);
		if (Math.abs(luminance(inv) - lumBase) < 64)
			inv = lumBase < 128 ? 0xFFFFFF : 0x000000;
		return 0xFF000000 | inv;
	}

	private static int luminance(int rgb) {
		return (299 * ((rgb >> 16) & 0xFF) + 587 * ((rgb >> 8) & 0xFF) + 114 * (rgb & 0xFF)) / 1000;
	}

	@Override
	public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics, 0, 0, 0);

		graphics.pose().pushPose();
		graphics.pose().scale(guiScale, guiScale, 1.0f);
		float mx = mouseX / guiScale, my = mouseY / guiScale;

		int gx = gridX(), gy = gridY();
		int ix = leftGridX();
		int bx = rightGridX() + GRID_PX + 8;
		int gridLineW = Math.max(1, Math.round(1.0f / guiScale));

		int bgTop = gy - 52;
		int bgBottom = infoBaseY() + 80;
		graphics.fill(leftGridX() - 14, bgTop, rightGridX() + GRID_PX + 146, bgBottom, COLOR_BG);

		graphics.drawString(font, "Builder — Layer " + (layer + 1) + " / " + size, gx, gy - 38, 0xFFFFFF, false);
		// Parked over the left grid: the centre grid's title row already carries the zoom readout
		// and the +/− buttons, which this used to sit underneath.
		if (builder != null && builder.isArmed())
			graphics.drawString(font, "● Building", ix, gy - 38, COLOR_SELECT, false);
		if (status != null && System.currentTimeMillis() < statusUntil)
			graphics.drawString(font, status, gx + 280, gy - 38,
					status.contains("failed") ? 0xFF7070 : 0x80E8A0, false);

		// Screen rows run back(top) -> front(bottom): the bottom row of each grid is the row of
		// blocks nearest the builder, as if you were standing at the builder looking in.
		// Zoom indicator, right next to the +/− zoom buttons.
		String zoomLabel = "Zoom " + (int) (gridZoom * 100) + "%";
		graphics.drawString(font, zoomLabel, gx + GRID_PX - 36 - font.width(zoomLabel), gy - 41, 0x909090, false);

		// --- Left grid (layer - 1, bottom) ---
		if (layer > 0) {
			drawGrid(graphics, leftGridX(), gy, layer - 1, "↓ Below (Layer " + layer + ")", 0xA0A0A0, gridLineW, false, panX, panY);
		}

		// --- Center grid (layer, current) ---
		graphics.drawString(font, "▶ Current (Layer " + (layer + 1) + ")  —  bottom row = front", gx, gy - 12, 0xFFFFFF, false);
		drawGrid(graphics, gx, gy, layer, null, 0xFFFFFF, gridLineW, true, panX, panY);

		// --- Right grid (layer + 1, top) ---
		if (layer < size - 1) {
			drawGrid(graphics, rightGridX(), gy, layer + 1, "↑ Above (Layer " + (layer + 2) + ")", 0xA0A0A0, gridLineW, false, panX, panY);
		}

		for (Btn btn : buttons) {
			graphics.fill(btn.x, btn.y, btn.x + btn.w, btn.y + btn.h, btn.hover(mx, my) ? COLOR_BTN_HOVER : COLOR_BTN);
			String label = btn.label.equals("Preview") ? "Preview: " + (preview ? "ON" : "OFF") : btn.label;
			graphics.drawString(font, label, btn.x + 4, btn.y + 3, 0xE0E0E0, false);
		}

		// Material palette
		int py = paletteY();
		RandomPool active = activePool();
		graphics.drawString(font, "Materials:", bx, py - 6, 0xE0E0E0, false);
		if (palette.isEmpty()) {
			graphics.drawString(font, "(stock the builder's", bx, py + 6, 0x909090, false);
			graphics.drawString(font, " inventory first)", bx, py + 16, 0x909090, false);
		} else {
			int totalRows = (int) Math.ceil((double) palette.size() / PALETTE_COLS);
			int maxScroll = Math.max(0, totalRows - PALETTE_ROWS);
			int start = Math.min(paletteScroll, maxScroll) * PALETTE_COLS;
			int end = Math.min(palette.size(), start + PALETTE_VISIBLE);
			for (int i = start; i < end; i++) {
				int idx = i - start;
				int px = bx + (idx % PALETTE_COLS) * PALETTE_SLOT;
				int pyy = py + (idx / PALETTE_COLS) * PALETTE_SLOT + 4;
				Block palBlock = palette.get(i) instanceof BlockItem bi ? bi.getBlock() : null;
				boolean inActivePool = active != null && palBlock != null && active.blocks.contains(palBlock);
				if (active == null && i == selected)
					graphics.fill(px - 1, pyy - 1, px + PALETTE_SLOT - 2, pyy + PALETTE_SLOT - 2, COLOR_SELECT);
				else if (inActivePool)
					graphics.fill(px - 1, pyy - 1, px + PALETTE_SLOT - 2, pyy + PALETTE_SLOT - 2, poolColor(active));
				else
					graphics.fill(px - 1, pyy - 1, px + PALETTE_SLOT - 2, pyy + PALETTE_SLOT - 2, COLOR_BTN);
				int stock = stockCount(palette.get(i));
				graphics.renderItem(new ItemStack(palette.get(i)), px, pyy);
				// renderItem() draws the model and nothing else — the stack count comes from
				// renderItemDecorations(), which was never called, so no number ever appeared. Drawn by
				// hand instead of through the decorations: this shows the real stock (which can run past
				// a stack) and shows a lone "1", which the vanilla overlay deliberately hides.
				String count = stock >= 1000 ? (stock / 1000) + "k" : String.valueOf(stock);
				graphics.pose().pushPose();
				graphics.pose().translate(0, 0, 250);
				graphics.drawString(font, count, px + 17 - font.width(count), pyy + 9,
						stock > 0 ? 0xFFFFFF : 0xFF6060, true);
				// Pool tag sits top-left, clear of the count in the bottom-right corner.
				if (inActivePool)
					graphics.drawString(font, TileBuilder.poolLabel(pools, active), px, pyy, poolColor(active), true);
				graphics.pose().popPose();
			}
			if (maxScroll > 0) {
				int arrowX = bx + PALETTE_COLS * PALETTE_SLOT + 2;
				if (paletteScroll > 0) {
					int arrowY = py + 2;
					boolean hover = mx >= arrowX && mx < arrowX + 10 && my >= arrowY && my < arrowY + 10;
					if (hover) graphics.fill(arrowX, arrowY, arrowX + 10, arrowY + 10, COLOR_BTN_HOVER);
					graphics.drawString(font, "▲", arrowX + 1, arrowY, 0xE0E0E0, false);
				}
				if (paletteScroll < maxScroll) {
					int arrowY = py + PALETTE_ROWS * PALETTE_SLOT - 8;
					boolean hover = mx >= arrowX && mx < arrowX + 10 && my >= arrowY && my < arrowY + 10;
					if (hover) graphics.fill(arrowX, arrowY, arrowX + 10, arrowY + 10, COLOR_BTN_HOVER);
					graphics.drawString(font, "▼", arrowX + 1, arrowY, 0xE0E0E0, false);
				}
			}
		}

		// Mode row: Fixed + one chip per pool + add buttons.
		chips.clear();
		int modeY = infoBaseY() + 34;
		graphics.drawString(font, "Mode:", ix, modeY + 2, 0x909090, false);
		int chipX = ix + 40;
		chipX = drawChip(graphics, chipX, modeY, "Fixed", activePool == 0, COLOR_SELECT, (byte) 0, false, false, mx, my);
		for (RandomPool pool : pools)
			chipX = drawChip(graphics, chipX, modeY, TileBuilder.poolLabel(pools, pool),
					activePool == pool.id, poolColor(pool), pool.id, false, false, mx, my);
		if (pools.size() < MAX_POOLS) {
			chipX = drawChip(graphics, chipX, modeY, "+R", false, COLOR_R_POOL, (byte) 0, true, false, mx, my);
			drawChip(graphics, chipX, modeY, "+RD", false, COLOR_RD_POOL, (byte) 0, true, true, mx, my);
		}

		// Facing row.
		Item sel = selectedItem();
		if (sel != null || active != null) {
			// Selection name, then the Props button right beside it, then the mode's hint text.
			graphics.drawString(font, selectionName(), ix, infoBaseY() + 20, 0xB0D8FF, false);
			int[] pr = propButtonRect();
			boolean propHover = mx >= pr[0] && mx < pr[0] + pr[2] && my >= pr[1] && my < pr[1] + pr[3];
			graphics.fill(pr[0], pr[1], pr[0] + pr[2], pr[1] + pr[3], propOpen ? COLOR_SELECT : (propHover ? COLOR_BTN_HOVER : COLOR_BTN));
			graphics.drawString(font, "Props", pr[0] + 4, pr[1] + 3, propOpen ? 0xFF10181F : 0xE0E0E0, false);
			String hint = selectionHint();
			if (!hint.isEmpty())
				graphics.drawString(font, hint, pr[0] + pr[2] + 8, infoBaseY() + 20, 0xB0D8FF, false);

			int dirY = infoBaseY() + 50;
			graphics.drawString(font, "Facing:", ix, dirY + 3, 0x909090, false);
			int dirX = ix + 50;
			boolean showDirPool = active != null && active.dir;
			for (int i = 0; i < FACINGS.length; i++) {
				int dx = dirX + i * 16;
				boolean usable = facingSupported(FACINGS[i]);
				boolean selectedDir = paintFacing == FACINGS[i];
				boolean hoverDir = usable && mx >= dx && mx < dx + 14 && my >= dirY && my < dirY + 14;
				int color;
				if (!usable)
					color = COLOR_BTN_DISABLED;
				else if (showDirPool)
					color = (active.dirMask & (1 << i)) != 0 ? COLOR_RD_POOL : 0xFF555555;
				else if (selectedDir)
					color = COLOR_SELECT;
				else
					color = hoverDir ? COLOR_BTN_HOVER : COLOR_BTN;
				graphics.fill(dx, dirY, dx + 14, dirY + 14, color);
				graphics.drawString(font, FACING_LABELS[i], dx + 3, dirY + 3, usable ? 0xE0E0E0 : 0x505860, false);
			}
			int noteX = dirX + FACINGS.length * 16 + 4;
			// Stairs, trapdoors and slabs get a half toggle right after the facing buttons.
			if (selectionHasHalf()) {
				int[] hr = halfButtonRect();
				boolean halfHover = mx >= hr[0] && mx < hr[0] + hr[2] && my >= hr[1] && my < hr[1] + hr[3];
				graphics.fill(hr[0], hr[1], hr[0] + hr[2], hr[1] + hr[3], halfHover ? COLOR_BTN_HOVER : COLOR_BTN);
				graphics.drawString(font, halfLabel(), hr[0] + 4, hr[1] + 3, 0xE0E0E0, false);
				noteX = hr[0] + hr[2] + 6;
			}
			String facingNote = showDirPool ? "click: toggle pool facing"
					: hasAnyFacing() ? FACING_NAMES[paintFacing.ordinal()] : "(no facing)";
			graphics.drawString(font, facingNote, noteX, dirY + 3, hasAnyFacing() ? 0xB0D8FF : 0x707070, false);
		} else if (palette.isEmpty()) {
			graphics.drawString(font, "Stock the builder's inventory with blocks to get started.", gx, infoBaseY() + 20, 0x909090, false);
		}

		// Replace-paint row: directly under the current grid, a few pixels below it. Toggles
		// between painting the selected block and replacing with air instead.
		// (Fluids are painted by selecting a bucket item, not via this row.)
		graphics.drawString(font, "Replace:", gx, infoBaseY() + 10, 0x909090, false);
		for (int i = 0; i < REPLACE_LABELS.length; i++) {
			int[] r = replaceRect(i);
			boolean on = replaceMode == i + 1;
			boolean hover = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
			graphics.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], on ? COLOR_SELECT : (hover ? COLOR_BTN_HOVER : COLOR_BTN));
			graphics.drawString(font, REPLACE_LABELS[i], r[0] + 4, r[1] + 3, on ? 0xFF10181F : 0xE0E0E0, false);
		}

		// Backups row: chips fill 1 → n chronologically (1 = oldest); when the capacity (3 per
		// tier) is reached the oldest drops off and the newest lands in the last slot.
		if (builder != null) {
			int bkX = rightGridX(), bkY = infoBaseY() + 20;
			int maxB = 3 * Math.max(1, builder.groupCube());
			int count = Math.min(builder.clientBackupCount, maxB);
			graphics.drawString(font, "Backups:", bkX, bkY + 3, 0x909090, false);
			int bkChipX = bkX + 50;
			for (int i = 0; i < maxB; i++) {
				int dx = bkChipX + i * 16;
				boolean filled = i < count;
				boolean hover = filled && !helpOpen && mx >= dx && mx < dx + 14 && my >= bkY && my < bkY + 14;
				graphics.fill(dx, bkY, dx + 14, bkY + 14, filled ? (hover ? COLOR_BTN_HOVER : COLOR_BTN) : 0xFF1A2128);
				graphics.drawString(font, String.valueOf(i + 1), dx + 5, bkY + 3, filled ? 0xE0E0E0 : 0x505860, false);
				if (hover)
					graphics.renderTooltip(font, List.of(
									Component.literal("Restore backup " + (i + 1)
											+ (i == count - 1 ? " (newest)" : i == 0 ? " (oldest)" : "")),
									Component.literal("§7Replaces the current blueprint.")),
							Optional.empty(), mouseX, mouseY);
			}
		}

		// Hover tooltip: pool cells, sign text, or a block's non-direction blockstate props.
		int[] hit = new int[2];
		if (!helpOpen && gridHit(gx, gy, mx, my, hit)) {
			List<Component> lines = cellTooltip(hit[0], hit[1]);
			if (!lines.isEmpty())
				graphics.renderTooltip(font, lines, Optional.empty(), (int) mouseX, (int) mouseY);
		}

		// Help and blockstate-property sub-menus sit on top of everything. The grid's 3-D models and
		// item icons are batched and only reach the screen at the next endBatch, so flush them here
		// first — otherwise they are drawn *after* the panel and punch straight through it.
		if (helpOpen || propOpen) {
			graphics.flush();
			RenderSystem.disableDepthTest();
			graphics.pose().pushPose();
			graphics.pose().translate(0.0f, 0.0f, 500.0f);
			if (helpOpen) drawHelp(graphics, mx, my);
			if (propOpen) drawPropMenu(graphics, mx, my);
			graphics.pose().popPose();
			graphics.flush();
			RenderSystem.enableDepthTest();
		}

		graphics.pose().popPose();
		super.render(graphics, mouseX, mouseY, partialTick);

		// Sub-editors draw last, in the scaled space, with depth test off so they always
		// sit in front of the grid textures and any 3-D block models.
		if (signOpen || pickerOpen || paintingOpen) {
			// Drawn in the identity pose (the panel centres off width/height, which are
			// already gui-scaled) with depth test off and a high Z so it always
			// sits above the grid and any 3-D block models.
			graphics.flush();
			RenderSystem.disableDepthTest();
			graphics.pose().pushPose();
			graphics.pose().translate(0.0f, 0.0f, 500.0f);
			if (signOpen) drawSignEditor(graphics, mouseX, mouseY);
			if (pickerOpen) drawItemPicker(graphics, mouseX, mouseY);
			if (paintingOpen) drawPaintingPicker(graphics, mouseX, mouseY);
			graphics.pose().popPose();
			RenderSystem.enableDepthTest();
		}
	}

	/** Draws the help sub-menu overlay (dim + panel + lines + Close button). */
	private void drawHelp(GuiGraphics graphics, float mx, float my) {
		int w = (int) (width / guiScale), h = (int) (height / guiScale);
		graphics.fill(0, 0, w, h, 0xC0101418);
		helpPw = Math.min(520, w - 40);
		helpPh = Math.min(HELP_LINES.length * 12 + 62, h - 40);
		helpPx = (w - helpPw) / 2;
		helpPy = (h - helpPh) / 2;
		graphics.fill(helpPx, helpPy, helpPx + helpPw, helpPy + helpPh, COLOR_BG);
		graphics.fill(helpPx, helpPy, helpPx + helpPw, helpPy + 2, COLOR_SELECT);
		graphics.drawString(font, "Builder Help", helpPx + 14, helpPy + 10, 0xFFFFFF, false);
		int lx = helpPx + 16, ly = helpPy + 30;
		for (String line : HELP_LINES) {
			graphics.drawString(font, line, lx, ly, 0xC8D8E0, false);
			ly += 12;
		}
		helpCloseX = helpPx + helpPw - helpCloseW - 14;
		helpCloseY = helpPy + helpPh - helpCloseH - 12;
		boolean hov = mx >= helpCloseX && mx < helpCloseX + helpCloseW && my >= helpCloseY && my < helpCloseY + helpCloseH;
		graphics.fill(helpCloseX, helpCloseY, helpCloseX + helpCloseW, helpCloseY + helpCloseH, hov ? COLOR_BTN_HOVER : COLOR_BTN);
		graphics.drawString(font, "Close (ESC)", helpCloseX + 6, helpCloseY + 4, 0xE0E0E0, false);
	}

	/** Name of what painting places right now: the selected block, or the active pool. */
	private String selectionName() {
		RandomPool active = activePool();
		if (active != null)
			return TileBuilder.poolLabel(pools, active) + " — " + active.blocks.size()
					+ " block" + (active.blocks.size() == 1 ? "" : "s")
					+ (active.dir ? "  (random facing)" : "  (painted facing)");
		Item sel = selectedItem();
		return sel != null ? new ItemStack(sel).getHoverName().getString() : "";
	}

	/** Trailing hint drawn after the Props button, for selections with a cell sub-editor. */
	private String selectionHint() {
		if (activePool() != null) return "";
		Item sel = selectedItem();
		if (isFrameItem(sel)) return "Shift+click a frame cell to set its item";
		if (isPaintingItem(sel)) return "Shift+click a painting cell to pick its variant";
		return "";
	}

	/** Rect of the "Props" button, parked just after the selection name at the panel's bottom. */
	private int[] propButtonRect() {
		return new int[]{leftGridX() + font.width(selectionName()) + 8, infoBaseY() + 17, 46, 14};
	}

	/** Rect of replace-paint toggle i (0 = Air), under the centre grid. */
	private int[] replaceRect(int i) {
		int y = infoBaseY() + 8;
		int w = 42, h = 14, gap = 4;
		int x = gridX() + 46 + i * (w + gap);
		return new int[]{x, y, w, h};
	}

	/** Draws the blockstate-property sub-menu: the selected block's non-direction props, cyclable. */
	private void drawPropMenu(GuiGraphics graphics, float mx, float my) {
		int w = (int) (width / guiScale), h = (int) (height / guiScale);
		BlockState base = stateWithFacing(selectedBlock());
		List<Property<?>> props = new ArrayList<>();
		if (base != null)
			for (Property<?> p : base.getProperties())
				if (!isDirectionOrStructural(p)) props.add(p);
		propList.clear();
		propList.addAll(props);
		int rows = Math.max(1, props.size());
		propPw = 260;
		propPh = 34 + rows * 16 + 24;
		propPx = (w - propPw) / 2;
		propPy = (h - propPh) / 2;
		graphics.fill(0, 0, w, h, 0xC0101418);
		graphics.fill(propPx, propPy, propPx + propPw, propPy + propPh, COLOR_BG);
		graphics.fill(propPx, propPy, propPx + propPw, propPy + 2, COLOR_SELECT);
		graphics.drawString(font, "Block properties (excl. direction)", propPx + 12, propPy + 8, 0xFFFFFF, false);
		propRects.clear();
		int lx = propPx + 12;
		int ly = propPy + 30;
		for (int i = 0; i < props.size(); i++) {
			Property<?> p = props.get(i);
			Comparable<?> val = base != null ? base.getValue(p) : null;
			int rx = lx, ry = ly + i * 16, rw = propPw - 24, rh = 14;
			boolean hover = mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
			graphics.fill(rx, ry, rx + rw, ry + rh, hover ? COLOR_BTN_HOVER : COLOR_BTN);
			String txt = p.getName() + " = " + (val == null ? "?" : val.toString());
			graphics.drawString(font, txt, rx + 4, ry + 3, 0xE0E0E0, false);
			propRects.add(new int[]{rx, ry, rw, rh});
		}
		if (props.isEmpty())
			graphics.drawString(font, "(select a block to edit its properties)", lx, ly + 3, 0x909090, false);
		propCloseX = propPx + propPw - propCloseW - 12;
		propCloseY = propPy + propPh - propCloseH - 12;
		boolean chov = mx >= propCloseX && mx < propCloseX + propCloseW && my >= propCloseY && my < propCloseY + propCloseH;
		graphics.fill(propCloseX, propCloseY, propCloseX + propCloseW, propCloseY + propCloseH, chov ? COLOR_BTN_HOVER : COLOR_BTN);
		graphics.drawString(font, "Close (ESC)", propCloseX + 6, propCloseY + 3, 0xE0E0E0, false);
	}

	/** Handles a click inside the property sub-menu (or closes it). */
	private void clickPropMenu(double mx, double my) {
		if (mx >= propCloseX && mx < propCloseX + propCloseW && my >= propCloseY && my < propCloseY + propCloseH) {
			propOpen = false;
			return;
		}
		boolean inPanel = mx >= propPx && mx <= propPx + propPw && my >= propPy && my <= propPy + propPh;
		if (!inPanel) { propOpen = false; return; }
		for (int i = 0; i < propRects.size(); i++) {
			int[] r = propRects.get(i);
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				cycleProp(propList.get(i));
				return;
			}
		}
	}

	/** Cycles a property of the selected block to its next value, storing it as a paint override. */
	private void cycleProp(Property<?> p) {
		BlockState base = stateWithFacing(selectedBlock());
		if (base == null) return;
		Comparable<?> cur = base.getValue(p);
		List<Comparable<?>> vals = new ArrayList<>(p.getPossibleValues());
		if (vals.isEmpty()) return;
		Comparable<?> next = vals.get((vals.indexOf(cur) + 1) % vals.size());
		propOverrides.putString(p.getName(), next.toString());
	}

	// ─── Cell sub-editors ─────────────────────────────────────────────────────

	/** Opens the sub-editor matching the cell's content; false when the cell has nothing to edit. */
	private boolean openCellEditor(int x, int z) {
		BlockState state = grid[layer][x][z];
		if (state == null) return false;
		CompoundTag tag = cellNbt[layer][x][z];
		if (isPaintingTag(tag)) {
			openPaintingPicker(x, z);
			return true;
		}
		if (tag != null && tag.contains("entity")) {
			// Only frames hold a display item; a crystal cell has nothing to edit.
			if (tag.getString("entity").contains("end_crystal")) return false;
			openItemPicker(x, z);
			return true;
		}
		if (state.getBlock() instanceof SignBlock) {
			openSignEditor(x, z);
			return true;
		}
		return false;
	}

	private void openSignEditor(int x, int z) {
		editLayer = layer;
		editX = x;
		editZ = z;
		signBoxes.clear();
		String[] lines = readSignLines(cellNbt[layer][x][z]);
		for (int i = 0; i < 4; i++) {
			EditBox box = new EditBox(font, 0, 0, 220, 16, Component.empty());
			box.setMaxLength(48);
			box.setValue(lines[i]);
			signBoxes.add(box);
		}
		signBoxes.get(0).setFocused(true);
		signOpen = true;
	}

	/** The stored front-text lines of a sign cell, as plain strings. */
	private static String[] readSignLines(@Nullable CompoundTag tag) {
		String[] out = {"", "", "", ""};
		if (tag == null || !tag.contains("front_text", Tag.TAG_COMPOUND)) return out;
		ListTag messages = tag.getCompound("front_text").getList("messages", Tag.TAG_STRING);
		for (int i = 0; i < Math.min(4, messages.size()); i++) {
			try {
				Component c = Component.Serializer.fromJson(messages.getString(i), Minecraft.getInstance().level.registryAccess());
				if (c != null) out[i] = c.getString();
			} catch (Exception ignored) {
			}
		}
		return out;
	}

	/**
	 * Stores the sign boxes' lines as {@code front_text} block-entity NBT (the placed sign's tag
	 * format), or clears the cell's data when every line is empty.
	 */
	private void saveSignEdit() {
		ListTag messages = new ListTag();
		boolean any = false;
		for (EditBox box : signBoxes) {
			String line = box.getValue();
			if (!line.isEmpty()) any = true;
			messages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(line), Minecraft.getInstance().level.registryAccess())));
		}
		CompoundTag tag = null;
		if (any) {
			CompoundTag front = new CompoundTag();
			front.put("messages", messages);
			front.putBoolean("has_glowing_text", false);
			front.putString("color", "black");
			tag = new CompoundTag();
			tag.put("front_text", front);
			// Waxed so the placed sign commits its text immediately (and can't be blanked by a
			// stray right-click before the player sees it).
			tag.putBoolean("is_waxed", true);
		}
		cellNbt[editLayer][editX][editZ] = tag;
		signOpen = false;
	}

	private void openItemPicker(int x, int z) {
		editLayer = layer;
		editX = x;
		editZ = z;
		pickerItems.clear();
		pickerScroll = 0;
		if (builder != null) {
			var stock = builder.groupInventory();
			for (int slot = 0; slot < Math.min(stock.getContainerSize(), builder.activeInventorySize()); slot++) {
				ItemStack stack = stock.getItem(slot);
				if (!stack.isEmpty() && !pickerItems.contains(stack.getItem())) pickerItems.add(stack.getItem());
			}
		}
		pickerOpen = true;
	}

	/** Writes the picked framed item into the frame cell's tag; null empties the frame. */
	private void applyPickedItem(@Nullable Item item) {
		CompoundTag tag = cellNbt[editLayer][editX][editZ];
		if (tag != null) {
			if (item == null) tag.remove("item");
			else tag.putString("item", String.valueOf(BuiltInRegistries.ITEM.getKey(item)));
		}
		pickerOpen = false;
	}

	private void openPaintingPicker(int x, int z) {
		editLayer = layer;
		editX = x;
		editZ = z;
		paintingVariants.clear();
		net.minecraft.core.Registry<PaintingVariant> variants = Minecraft.getInstance().level.registryAccess()
				.registryOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT);
		for (PaintingVariant v : variants)
			paintingVariants.add(variants.getKey(v));
		paintingVariants.sort((a, b) -> a.toString().compareTo(b.toString()));
		paintingOpen = true;
	}

	/** Re-anchors the painting cell to the chosen variant, re-reserving the footprint it needs. */
	private void applyPickedVariant(ResourceLocation variant) {
		CompoundTag tag = cellNbt[editLayer][editX][editZ];
		if (tag != null && isPaintingTag(tag)) {
			// Free the old footprint, then re-reserve for the new variant's size.
			clearReserved(editLayer, editX, editZ);
			tag.putString("variant", variant.toString());
			writeReserved(editLayer, editX, editZ, (byte) 0);
		}
		paintingOpen = false;
	}

	private void drawPaintingPicker(GuiGraphics graphics, int wmx, int wmy) {
		graphics.fill(0, 0, width, height, 0xC0101418);
		int cols = 4;
		int rows = Math.max(1, (int) Math.ceil(paintingVariants.size() / (double) cols));
		rows = Math.min(rows, 10);
		int rowH = 14;
		subPw = 260;
		subPh = rows * rowH + 60;
		subPx = (width - subPw) / 2;
		subPy = (height - subPh) / 2;
		graphics.fill(subPx, subPy, subPx + subPw, subPy + subPh, COLOR_BG);
		graphics.fill(subPx, subPy, subPx + subPw, subPy + 2, COLOR_SELECT);
		graphics.drawString(font, "Painting variant", subPx + 14, subPy + 10, 0xFFFFFF, false);
		CompoundTag tag = cellNbt[editLayer][editX][editZ];
		String current = tag != null ? tag.getString("variant") : null;
		int shown = Math.min(paintingVariants.size(), cols * rows);
		for (int i = 0; i < shown; i++) {
			ResourceLocation rl = paintingVariants.get(i);
			int cw = (subPw - 20) / cols;
			int px = subPx + 10 + (i % cols) * cw;
			int py = subPy + 24 + (i / cols) * rowH;
			boolean isCurrent = current != null && current.equals(rl.toString());
			boolean hover = wmx >= px && wmx < px + cw - 2 && wmy >= py && wmy < py + rowH - 1;
			graphics.fill(px, py, px + cw - 2, py + rowH - 1,
					isCurrent ? COLOR_SELECT : (hover ? COLOR_BTN_HOVER : COLOR_BTN));
			int[] wh = paintingCells(rl.toString());
			graphics.drawString(font, rl.getPath() + " " + wh[0] + "x" + wh[1], px + 3, py + 3,
					isCurrent ? 0xFF10181F : 0xE0E0E0, false);
		}
		drawSubButton(graphics, subCancelX(), subBtnY(), 60, "Cancel", wmx, wmy);
	}

	private void clickPaintingPicker(double mx, double my) {
		if (overSubButton(mx, my, subCancelX(), subBtnY())) {
			paintingOpen = false;
			return;
		}
		if (mx < subPx || mx > subPx + subPw || my < subPy || my > subPy + subPh) {
			paintingOpen = false;
			return;
		}
		int cols = 4;
		int rows = Math.max(1, (int) Math.ceil(paintingVariants.size() / (double) cols));
		rows = Math.min(rows, 10);
		int rowH = 14;
		int shown = Math.min(paintingVariants.size(), cols * rows);
		for (int i = 0; i < shown; i++) {
			int cw = (subPw - 20) / cols;
			int px = subPx + 10 + (i % cols) * cw;
			int py = subPy + 24 + (i / cols) * rowH;
			if (mx >= px && mx < px + cw - 2 && my >= py && my < py + rowH - 1) {
				applyPickedVariant(paintingVariants.get(i));
				return;
			}
		}
	}

	private static final int PICKER_COLS = 8;
	/** Rows of the item picker drawn at once; the rest are reached by scrolling. */
	private static final int PICKER_MAX_ROWS = 8;
	/** First row of {@link #pickerItems} drawn; the wheel and the scroll bar move it. */
	private int pickerScroll = 0;
	/** Scroll-bar track rect of the open item picker (raw screen space), for hit-testing. */
	private int pickerBarX, pickerBarY, pickerBarH;
	/** True while the picker's scroll-bar thumb is being dragged. */
	private boolean pickerBarDrag = false;

	/** Rows the stocked items need in total. */
	private int pickerRows() {
		return Math.max(1, (int) Math.ceil(pickerItems.size() / (double) PICKER_COLS));
	}

	/** Rows drawn at once. */
	private int pickerShownRows() {
		return Math.min(pickerRows(), PICKER_MAX_ROWS);
	}

	private int pickerMaxScroll() {
		return Math.max(0, pickerRows() - PICKER_MAX_ROWS);
	}

	/** Index of the first and (exclusive) last item drawn for the current scroll position. */
	private int pickerStart() {
		return Math.min(pickerScroll, pickerMaxScroll()) * PICKER_COLS;
	}

	private int pickerEnd() {
		return Math.min(pickerItems.size(), pickerStart() + PICKER_COLS * PICKER_MAX_ROWS);
	}

	/** Moves the picker by whole rows, clamped to the item count. */
	private void scrollPicker(int rows) {
		pickerScroll = Math.max(0, Math.min(pickerMaxScroll(), pickerScroll + rows));
	}

	private void drawSignEditor(GuiGraphics graphics, int wmx, int wmy) {
		graphics.fill(0, 0, width, height, 0xC0101418);
		subPw = 264;
		subPh = 146;
		subPx = (width - subPw) / 2;
		subPy = (height - subPh) / 2;
		graphics.fill(subPx, subPy, subPx + subPw, subPy + subPh, COLOR_BG);
		graphics.fill(subPx, subPy, subPx + subPw, subPy + 2, COLOR_SELECT);
		graphics.drawString(font, "Sign text (front)", subPx + 14, subPy + 10, 0xFFFFFF, false);
		for (int i = 0; i < signBoxes.size(); i++) {
			EditBox box = signBoxes.get(i);
			box.setX(subPx + 22);
			box.setY(subPy + 26 + i * 22);
			box.render(graphics, wmx, wmy, 0);
		}
		graphics.drawString(font, "Tab: next line    Enter: save    Esc: discard",
				subPx + 22, subPy + subPh - 20, 0x909090, false);
	}

	private void drawItemPicker(GuiGraphics graphics, int wmx, int wmy) {
		graphics.fill(0, 0, width, height, 0xC0101418);
		pickerScroll = Math.min(pickerScroll, pickerMaxScroll());
		subPw = PICKER_COLS * PALETTE_SLOT + 28;
		subPh = pickerShownRows() * PALETTE_SLOT + 68;
		subPx = (width - subPw) / 2;
		subPy = (height - subPh) / 2;
		graphics.fill(subPx, subPy, subPx + subPw, subPy + subPh, COLOR_BG);
		graphics.fill(subPx, subPy, subPx + subPw, subPy + 2, COLOR_SELECT);
		graphics.drawString(font, "Framed item (from builder stock)", subPx + 14, subPy + 10, 0xFFFFFF, false);
		CompoundTag tag = cellNbt[editLayer][editX][editZ];
		String current = tag != null && tag.contains("item") ? tag.getString("item") : null;
		if (pickerItems.isEmpty())
			graphics.drawString(font, "(stock the builder's inventory first)", subPx + 14, subPy + 30, 0x909090, false);
		int start = pickerStart(), end = pickerEnd();
		for (int i = start; i < end; i++) {
			int idx = i - start;
			int px = subPx + 14 + (idx % PICKER_COLS) * PALETTE_SLOT;
			int py = subPy + 24 + (idx / PICKER_COLS) * PALETTE_SLOT;
			boolean isCurrent = current != null
					&& current.equals(String.valueOf(BuiltInRegistries.ITEM.getKey(pickerItems.get(i))));
			boolean hover = wmx >= px - 1 && wmx < px + PALETTE_SLOT - 2 && wmy >= py - 1 && wmy < py + PALETTE_SLOT - 2;
			graphics.fill(px - 1, py - 1, px + PALETTE_SLOT - 2, py + PALETTE_SLOT - 2,
					isCurrent ? COLOR_SELECT : (hover ? COLOR_BTN_HOVER : COLOR_BTN));
			graphics.renderItem(new ItemStack(pickerItems.get(i)), px, py);
		}
		drawPickerScrollBar(graphics);
		drawSubButton(graphics, subPx + 14, subBtnY(), 60, "Empty", wmx, wmy);
		drawSubButton(graphics, subCancelX(), subBtnY(), 60, "Cancel", wmx, wmy);
	}

	/** Scroll bar down the picker's right edge; only drawn when the stock overflows the panel. */
	private void drawPickerScrollBar(GuiGraphics graphics) {
		pickerBarH = pickerShownRows() * PALETTE_SLOT;
		pickerBarX = subPx + subPw - 10;
		pickerBarY = subPy + 24;
		if (pickerMaxScroll() == 0) return;
		graphics.fill(pickerBarX, pickerBarY, pickerBarX + 4, pickerBarY + pickerBarH, 0x66000000);
		int thumbH = Math.max(8, pickerBarH * PICKER_MAX_ROWS / pickerRows());
		int thumbY = pickerBarY + (pickerBarH - thumbH) * pickerScroll / pickerMaxScroll();
		graphics.fill(pickerBarX, thumbY, pickerBarX + 4, thumbY + thumbH, COLOR_SELECT);
	}

	/** Maps a click or drag anywhere on the picker's scroll track to a scroll row. */
	private void dragPickerBar(double my) {
		int max = pickerMaxScroll();
		if (max == 0) return;
		double t = (my - pickerBarY) / Math.max(1, pickerBarH);
		pickerScroll = Math.max(0, Math.min(max, (int) Math.round(t * max)));
	}

	private int subBtnY() {
		return subPy + subPh - 26;
	}

	private int subCancelX() {
		return subPx + subPw - 70;
	}

	private void drawSubButton(GuiGraphics graphics, int x, int y, int w, String label, float mx, float my) {
		boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
		graphics.fill(x, y, x + w, y + 16, hover ? COLOR_BTN_HOVER : COLOR_BTN);
		graphics.drawString(font, label, x + (w - font.width(label)) / 2, y + 4, 0xE0E0E0, false);
	}

	private boolean overSubButton(double mx, double my, int x, int y) {
		return mx >= x && mx < x + 60 && my >= y && my < y + 16;
	}

	/** Mouse handling while the sign editor is open; always swallows the click. Enter saves, Esc discards. */
	private void clickSignEditor(double mx, double my, int button) {
		if (mx < subPx || mx > subPx + subPw || my < subPy || my > subPy + subPh) {
			signOpen = false;
			return;
		}
		for (EditBox box : signBoxes) {
			boolean over = mx >= box.getX() && mx < box.getX() + box.getWidth()
					&& my >= box.getY() && my < box.getY() + box.getHeight();
			box.setFocused(over);
			if (over) box.mouseClicked(mx, my, button);
		}
	}

	/** Mouse handling while the item picker is open; always swallows the click. */
	private void clickItemPicker(double mx, double my) {
		if (overSubButton(mx, my, subPx + 14, subBtnY())) {
			applyPickedItem(null);
			return;
		}
		if (overSubButton(mx, my, subCancelX(), subBtnY())) {
			pickerOpen = false;
			return;
		}
		if (mx < subPx || mx > subPx + subPw || my < subPy || my > subPy + subPh) {
			pickerOpen = false;
			return;
		}
		if (pickerMaxScroll() > 0 && mx >= pickerBarX - 2 && mx < pickerBarX + 6
				&& my >= pickerBarY && my < pickerBarY + pickerBarH) {
			pickerBarDrag = true;
			dragPickerBar(my);
			return;
		}
		int start = pickerStart(), end = pickerEnd();
		for (int i = start; i < end; i++) {
			int idx = i - start;
			int px = subPx + 14 + (idx % PICKER_COLS) * PALETTE_SLOT;
			int py = subPy + 24 + (idx / PICKER_COLS) * PALETTE_SLOT;
			if (mx >= px - 1 && mx < px + PALETTE_SLOT - 2 && my >= py - 1 && my < py + PALETTE_SLOT - 2) {
				applyPickedItem(pickerItems.get(i));
				return;
			}
		}
	}

	/** Draws one mode chip and records its rect; returns the next chip's x. */
	private int drawChip(GuiGraphics graphics, int x, int y, String label, boolean active, int accent,
						 byte poolId, boolean add, boolean addDir, float mx, float my) {
		int w = font.width(label) + 8;
		Chip chip = new Chip(x, y, w, 12, poolId, add, addDir);
		chips.add(chip);
		boolean hover = chip.hover(mx, my);
		int bg = active ? accent : (hover ? COLOR_BTN_HOVER : COLOR_BTN);
		graphics.fill(x, y, x + w, y + 12, bg);
		if (!active && !add) {
			// Type-coloured underline so R and RD chips stay tellable apart when inactive.
			graphics.fill(x, y + 11, x + w, y + 12, accent);
		}
		graphics.drawString(font, label, x + 4, y + 2, active ? 0xFF10181F : 0xE0E0E0, false);
		return x + w + 4;
	}

	private boolean clickChips(double mouseX, double mouseY, int button) {
		for (Chip chip : new ArrayList<>(chips)) {
			if (!chip.hover(mouseX, mouseY)) continue;
			if (chip.add) {
				if (button == 0 && pools.size() < MAX_POOLS) {
					RandomPool pool = new RandomPool(nextPoolId(), chip.addDir);
					pools.add(pool);
					activePool = pool.id;
				}
			} else if (button == 1 && chip.poolId != 0) {
				// Delete the pool and every cell painted with it.
				RandomPool pool = getPool(chip.poolId);
				if (pool != null) pools.remove(pool);
				for (int i = 0; i < size; i++)
					for (int j = 0; j < size; j++)
						for (int k = 0; k < size; k++)
							if (cellPool[i][j][k] == chip.poolId) {
								cellPool[i][j][k] = 0;
								grid[i][j][k] = null;
							}
				if (activePool == chip.poolId) activePool = 0;
			} else if (button == 0) {
				activePool = chip.poolId;
			}
			clampPaintFacing();
			return true;
		}
		return false;
	}

	private boolean clickDirection(double mouseX, double mouseY) {
		RandomPool active = activePool();
		if (selectedItem() == null && active == null) return false;
		int gx = leftGridX();
		int dirY = infoBaseY() + 50;
		int dirX = gx + 50;
		for (int i = 0; i < FACINGS.length; i++) {
			int dx = dirX + i * 16;
			if (mouseX >= dx && mouseX < dx + 14 && mouseY >= dirY && mouseY < dirY + 14) {
				if (!facingSupported(FACINGS[i])) return true; // drawn dead: swallow the click
				if (active != null && active.dir) {
					active.dirMask = (byte) (active.dirMask ^ (1 << i));
				} else {
					paintFacing = FACINGS[i];
				}
				return true;
			}
		}
		return false;
	}

	/** Click handling for the backups row; asks the server to restore the chosen backup. */
	private boolean clickBackups(double mouseX, double mouseY) {
		if (builder == null) return false;
		int bkY = infoBaseY() + 20;
		int bkChipX = rightGridX() + 50;
		int count = Math.min(builder.clientBackupCount, 3 * Math.max(1, builder.groupCube()));
		for (int i = 0; i < count; i++) {
			int dx = bkChipX + i * 16;
			if (mouseX >= dx && mouseX < dx + 14 && mouseY >= bkY && mouseY < bkY + 14) {
				seenTileGrid = builder.grid;
				awaitingRestore = true;
				PacketHandler.sendToServer(new PacketBuilderRestoreBackup(location, i));
				status("Restoring backup " + (i + 1) + "…");
				return true;
			}
		}
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (signOpen) // EditBox ticks itself while focused in 1.21.
		// A requested restore lands as a tile sync that swaps the tile's grid array instance.
		if (awaitingRestore && builder != null && builder.grid != seenTileGrid) {
			awaitingRestore = false;
			reloadFromTile();
			status("Backup restored");
		}
	}

	private boolean clickPalette(double mouseX, double mouseY) {
		int bx = rightGridX() + GRID_PX + 8;
		int py = paletteY();
		int totalRows = (int) Math.ceil((double) palette.size() / PALETTE_COLS);
		int maxScroll = Math.max(0, totalRows - PALETTE_ROWS);
		int scroll = Math.min(paletteScroll, maxScroll);
		int start = scroll * PALETTE_COLS;
		int end = Math.min(palette.size(), start + PALETTE_VISIBLE);
		for (int i = start; i < end; i++) {
			int idx = i - start;
			int px = bx + (idx % PALETTE_COLS) * PALETTE_SLOT + 4;
			int pyy = py + (idx / PALETTE_COLS) * PALETTE_SLOT + 4;
			if (mouseX >= px - 1 && mouseX < px + PALETTE_SLOT - 2 && mouseY >= pyy - 1 && mouseY < pyy + PALETTE_SLOT - 2) {
				RandomPool active = activePool();
				if (Screen.hasControlDown() && active != null) {
					// Pools hold blocks; frame items can't join them.
					if (palette.get(i) instanceof BlockItem blockItem) {
						Block block = blockItem.getBlock();
						if (!active.blocks.remove(block)) active.blocks.add(block);
					}
				} else {
					selected = i;
					clampPaintFacing();
				}
				return true;
			}
		}
		if (maxScroll > 0) {
			int arrowX = bx + PALETTE_COLS * PALETTE_SLOT + 2;
			if (paletteScroll > 0) {
				int arrowY = py + 2;
				if (mouseX >= arrowX && mouseX < arrowX + 10 && mouseY >= arrowY && mouseY < arrowY + 10) {
					paletteScroll--;
					return true;
				}
			}
			if (paletteScroll < maxScroll) {
				int arrowY = py + PALETTE_ROWS * PALETTE_SLOT - 8;
				if (mouseX >= arrowX && mouseX < arrowX + 10 && mouseY >= arrowY && mouseY < arrowY + 10) {
					paletteScroll++;
					return true;
				}
			}
		}
		return false;
	}

	/** Maps gui-space mouse coords over the grid window at (gx, gy) to (x, z); false if outside. */
	private boolean gridHit(int gx, int gy, double mx, double my, int[] out) {
		if (mx < gx || mx >= gx + GRID_PX || my < gy || my >= gy + GRID_PX) return false;
		int gc = gridCell();
		int drawW = size * gc;
		int ox = gx + (GRID_PX - drawW) / 2 + panX;
		int oy = gy + (GRID_PX - drawW) / 2 + panY;
		int vx = (int) (mx - ox), vy = (int) (my - oy);
		if (vx < 0 || vy < 0) return false;
		int x = vx / gc, row = vy / gc;
		if (x < 0 || x >= size || row < 0 || row >= size) return false;
		out[0] = x;
		out[1] = size - 1 - row; // bottom row of the grid is the front (nearest the builder)
		return true;
	}

	/** True if the gui-space point is on either centre-grid scroll bar (track or thumb). */
	private boolean onScrollBar(double mx, double my, int gx, int gy) {
		int gc = gridCell();
		if (size * gc <= GRID_PX) return false; // bars only exist when zoomed past 100%
		int vBarX = gx + GRID_PX + (GRID_GAP - vThumbW) / 2;
		boolean v = mx >= vBarX && mx < vBarX + vThumbW && my >= gy && my < gy + GRID_PX;
		boolean h = my >= gy + GRID_PX + SCROLL_H_DOWN && my < gy + GRID_PX + SCROLL_H_DOWN + hThumbH
				&& mx >= gx && mx < gx + GRID_PX;
		return v || h;
	}

	private boolean paint(double mouseX, double mouseY, int button) {
		int[] hit = new int[2];
		if (!gridHit(gridX(), gridY(), mouseX, mouseY, hit)) return false;
		int x = hit[0], z = hit[1];
		if (button == 1) {
			eraseCell(layer, x, z);
			return true;
		}
		// Left-click a cell that already holds the selected block: bump its stacked count
		// or toggle a right-click property (repeater delay, lever on/off…) instead of repainting.
		BlockState here = grid[layer][x][z];
		Block sel = selectedBlock();
		if (button == 0 && sel != null && here != null && here.getBlock() == sel && !isOccupied(layer, x, z)) {
			BlockState next = cycleState(here);
			if (next != null) {
				setCell(x, z, next, cellPool[layer][x][z], cellNbt[layer][x][z]);
				return true;
			}
		}
		paintCell(x, z);
		return true;
	}

	/** Handles a click on the replace-paint toggles; returns true if one was hit. */
	private boolean clickReplace(double mx, double my) {
		for (int i = 0; i < REPLACE_LABELS.length; i++) {
			int[] r = replaceRect(i);
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				replaceMode = (replaceMode == i + 1) ? 0 : (i + 1);
				return true;
			}
		}
		return false;
	}

	/** Handles a click on the half toggle; cycles bottom → top (→ double for slabs). */
	private boolean clickHalfButton(double mx, double my) {
		if (!selectionHasHalf()) return false;
		int[] r = halfButtonRect();
		if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) return false;
		paintHalf = (paintHalf + 1) % (selectionIsSlab() ? 3 : 2);
		return true;
	}

	/** Handles a click on the "Props" button; returns true if hit. */
	private boolean clickPropButton(double mx, double my) {
		if (selectedItem() == null && activePool() == null) return false; // row isn't drawn
		int[] r = propButtonRect();
		if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
			propOpen = !propOpen;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double mx = mouseX / guiScale, my = mouseY / guiScale;
		// The sign editor and the two pickers are drawn in raw screen space (their panels centre on
		// width/height, outside this screen's extra guiScale), so they hit-test in raw coords too.
		if (signOpen) {
			clickSignEditor(mouseX, mouseY, button);
			return true;
		}
		if (pickerOpen) {
			clickItemPicker(mouseX, mouseY);
			return true;
		}
		if (paintingOpen) {
			clickPaintingPicker(mouseX, mouseY);
			return true;
		}
		if (helpOpen) {
			boolean inPanel = mx >= helpPx && mx <= helpPx + helpPw && my >= helpPy && my <= helpPy + helpPh;
			if ((mx >= helpCloseX && mx < helpCloseX + helpCloseW && my >= helpCloseY && my < helpCloseY + helpCloseH) || !inPanel)
				helpOpen = false;
			return true;
		}
		if (propOpen) {
			clickPropMenu(mx, my);
			return true;
		}
		if (clickChips(mx, my, button)) return true;
		if (button == 0 && startScrollDrag(mx, my, gridX(), gridY())) return true;
		if (button == 0) {
			for (Btn btn : buttons) {
				if (btn.hover(mx, my)) {
					btn.action.run();
					return true;
				}
			}
			if (clickPalette(mx, my)) return true;
			if (clickHalfButton(mx, my)) return true;
			if (clickDirection(mx, my)) return true;
			if (clickBackups(mx, my)) return true;
			if (clickReplace(mx, my)) return true;
			if (clickPropButton(mx, my)) return true;
			// Shift+click a sign / item-frame cell opens its sub-editor instead of painting.
			if (Screen.hasShiftDown()) {
				int[] hit = new int[2];
				if (gridHit(gridX(), gridY(), mx, my, hit) && openCellEditor(hit[0], hit[1])) return true;
			}
		}
		if (paint(mx, my, button)) return true;
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (pickerOpen && pickerBarDrag) {
			dragPickerBar(mouseY); // the picker lives in raw screen space
			return true;
		}
		if (helpOpen || signOpen || pickerOpen || paintingOpen || propOpen) return true;
		double mx = mouseX / guiScale, my = mouseY / guiScale;
		if (dragBar != 0) {
			var win = Minecraft.getInstance().getWindow();
			double dpiScale = (double) win.getScreenWidth() / (double) win.getGuiScaledWidth();
			if (dragBar == 1) panY = (int) Math.round(panY + (my - dragStartMouse) * dpiScale);
			else panX = (int) Math.round(panX + (mx - dragStartMouse) * dpiScale);
			dragStartMouse = dragBar == 1 ? my : mx;
			clampPan();
			return true;
		}
		if (paint(mx, my, button)) return true;
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		pickerBarDrag = false;
		if (helpOpen || signOpen || pickerOpen || paintingOpen || propOpen) return true;
		dragBar = 0;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (signOpen) {
			if (keyCode == 256) { // ESC discards
				signOpen = false;
				return true;
			}
			if (keyCode == 257 || keyCode == 335) { // Enter saves
				saveSignEdit();
				return true;
			}
			if (keyCode == 258) { // Tab cycles line focus
				int focused = 0;
				for (int i = 0; i < signBoxes.size(); i++)
					if (signBoxes.get(i).isFocused()) focused = i;
				for (int i = 0; i < signBoxes.size(); i++)
					signBoxes.get(i).setFocused(i == (focused + 1) % signBoxes.size());
				return true;
			}
			for (EditBox box : signBoxes)
				if (box.isFocused()) {
					box.keyPressed(keyCode, scanCode, modifiers);
					return true;
				}
			return true;
		}
		if (pickerOpen) {
			if (keyCode == 256) pickerOpen = false; // ESC
			return true;
		}
		if (paintingOpen) {
			if (keyCode == 256) paintingOpen = false; // ESC
			return true;
		}
		if (helpOpen) {
			if (keyCode == 256) helpOpen = false; // ESC
			return true;
		}
		if (propOpen) {
			if (keyCode == 256) propOpen = false; // ESC
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		if (signOpen) {
			for (EditBox box : signBoxes)
				if (box.isFocused()) {
					box.charTyped(codePoint, modifiers);
					break;
				}
			return true;
		}
		if (pickerOpen || helpOpen || paintingOpen) return true;
		return super.charTyped(codePoint, modifiers);
	}

	/** Begins a scroll-bar drag without jumping the thumb. */
	private boolean startScrollDrag(double mx, double my, int gx, int gy) {
		if (!onScrollBar(mx, my, gx, gy)) return false;
		int vBarX = gx + GRID_PX + (GRID_GAP - vThumbW) / 2;
		dragBar = mx >= vBarX ? 1 : 2;
		dragStartMouse = dragBar == 1 ? my : mx;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		double delta = scrollY;
		if (pickerOpen) {
			scrollPicker(delta > 0 ? -1 : 1);
			return true;
		}
		if (helpOpen || signOpen || paintingOpen) return true;
		double mx = mouseX / guiScale, my = mouseY / guiScale;
		// Ctrl + wheel zooms the grid; plain wheel keeps scrolling the palette / changing layers.
		if (Screen.hasControlDown()) {
			zoomBy(delta > 0 ? 1 : -1);
			return true;
		}
		int bx = rightGridX() + GRID_PX + 8;
		int py = paletteY();
		int palRight = bx + PALETTE_COLS * PALETTE_SLOT;
		int palBottom = py + PALETTE_ROWS * PALETTE_SLOT + 4;
		if (mx >= bx && mx < palRight && my >= py && my < palBottom && !palette.isEmpty()) {
			int totalRows = (int) Math.ceil((double) palette.size() / PALETTE_COLS);
			int maxScroll = Math.max(0, totalRows - PALETTE_ROWS);
			paletteScroll = Math.max(0, Math.min(maxScroll, paletteScroll + (delta > 0 ? -1 : 1)));
			return true;
		}
		layer = Math.max(0, Math.min(size - 1, layer + (delta > 0 ? 1 : -1)));
		return true;
	}

	/** Pushes the current editor state (grid, pools, view) to the server tile. */
	private void sendGrid() {
		PacketHandler.sendToServer(new PacketBuilderGridSaver(location, grid, preview, cellPool, cellNbt,
				pools, layer, gridZoom, panX, panY));
	}

	// ─── Blueprint file export / import ───────────────────────────────────────

	/** Sets the transient status line shown in the title row (thread-safe). */
	private void status(String msg) {
		Minecraft.getInstance().execute(() -> {
			status = msg;
			statusUntil = System.currentTimeMillis() + 5000;
		});
	}

	/** Default folder blueprint files are saved to / opened from. */
	private static Path blueprintDir() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("refraction").resolve("blueprints");
	}

	/**
	 * Serializes the editor's blueprint (grid + pools) using the exact NBT layout
	 * {@link TileBuilder}'s own save uses, so files stay interchangeable with world saves.
	 */
	private CompoundTag writeBlueprintTag() {
		CompoundTag nbt = new CompoundTag();
		nbt.putInt("grid_size", size);
		ListTag list = new ListTag();
		for (int i = 0; i < size; i++)
			for (int j = 0; j < size; j++)
				for (int k = 0; k < size; k++) {
					BlockState state = grid[i][j][k];
					if (state == null) continue;
					ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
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
					// The named fields above don't cover stair halves, slab types, candle counts,
					// waterlogging… so the full state rides along and wins on import.
					compound.put("state", net.minecraft.nbt.NbtUtils.writeBlockState(state));
					compound.putByte("pool", cellPool[i][j][k]);
					if (cellNbt[i][j][k] != null) compound.put("data", cellNbt[i][j][k].copy());
					list.add(compound);
				}
		nbt.put("grid_saver", list);
		ListTag poolList = new ListTag();
		for (RandomPool pool : pools) {
			CompoundTag c = new CompoundTag();
			c.putByte("id", pool.id);
			c.putBoolean("dir", pool.dir);
			c.putByte("dir_mask", pool.dirMask);
			ListTag blockList = new ListTag();
			for (Block b : pool.blocks) {
				ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
				if (id == null) continue;
				CompoundTag bc = new CompoundTag();
				bc.putString("block", id.toString());
				blockList.add(bc);
			}
			c.put("blocks", blockList);
			poolList.add(c);
		}
		nbt.put("pools", poolList);
		return nbt;
	}

	/**
	 * Replaces the editor's blueprint with the file's contents. A file painted on a different
	 * canvas size is copied corner-aligned, like the constructor does for resized cube banks.
	 */
	private void applyBlueprintTag(CompoundTag nbt) {
		for (int i = 0; i < size; i++)
			for (int j = 0; j < size; j++) {
				Arrays.fill(grid[i][j], null);
				Arrays.fill(cellPool[i][j], (byte) 0);
				Arrays.fill(cellNbt[i][j], null);
			}
		pools.clear();
		activePool = 0;

		ListTag poolList = nbt.getList("pools", Tag.TAG_COMPOUND);
		for (int q = 0; q < poolList.size(); q++) {
			CompoundTag c = poolList.getCompound(q);
			RandomPool pool = new RandomPool(c.getByte("id"), c.getBoolean("dir"));
			pool.dirMask = c.getByte("dir_mask");
			ListTag blockList = c.getList("blocks", Tag.TAG_COMPOUND);
			for (int b = 0; b < blockList.size(); b++) {
				Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(blockList.getCompound(b).getString("block")));
				if (block != null && block != Blocks.AIR && !pool.blocks.contains(block)) pool.blocks.add(block);
			}
			pools.add(pool);
		}

		ListTag list = nbt.getList("grid_saver", Tag.TAG_COMPOUND);
		int kept = 0, dropped = 0;
		for (int q = 0; q < list.size(); q++) {
			CompoundTag compound = list.getCompound(q);
			int l = compound.getInt("layer");
			int x = compound.getInt("x");
			int y = compound.getInt("y");
			if (l < 0 || l >= size || x < 0 || x >= size || y < 0 || y >= size) {
				dropped++;
				continue;
			}
			Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(compound.getString("block")));
			CompoundTag data = compound.contains("data", Tag.TAG_COMPOUND)
					? compound.getCompound("data").copy() : null;
			// AIR cells are only meaningful as entity markers (frames / paintings) or painting
			// footprint reservations (both carry cell data).
			boolean airMarker = block == Blocks.AIR && data != null
					&& (data.contains("entity") || data.getBoolean("occupied"));
			if (block == null || (block == Blocks.AIR && !airMarker)) {
				dropped++;
				continue;
			}
			BlockState state = block.defaultBlockState();
			if (compound.contains("facing", Tag.TAG_INT)) {
				int ord = compound.getInt("facing");
				if (ord >= 0 && ord < FACINGS.length) state = applyFacingStrict(state, FACINGS[ord]);
			}
			if (compound.contains("axis", Tag.TAG_INT) && state.hasProperty(BlockStateProperties.AXIS)) {
				int ord = compound.getInt("axis");
				if (ord >= 0 && ord < Direction.Axis.values().length)
					state = state.setValue(BlockStateProperties.AXIS, Direction.Axis.values()[ord]);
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
			// Written by newer exports; carries every property, so it supersedes the fields above.
			if (compound.contains("state", Tag.TAG_COMPOUND))
				state = TileBuilder.readBlockStateNbt(compound.getCompound("state"));
			grid[l][x][y] = state;
			cellPool[l][x][y] = compound.getByte("pool");
			cellNbt[l][x][y] = data;
			kept++;
		}

		// Make every imported material selectable even if the builder isn't stocked with it yet.
		for (int i = 0; i < size; i++)
			for (int j = 0; j < size; j++)
				for (int k = 0; k < size; k++)
					addToPalette(grid[i][j][k], cellNbt[i][j][k]);
		for (RandomPool pool : pools)
			for (Block b : pool.blocks) {
				Item item = b.asItem();
				if (item != Items.AIR && !palette.contains(item)) palette.add(item);
			}

		status(dropped == 0 ? "Imported " + kept + " blocks"
				: "Imported " + kept + " blocks (" + dropped + " outside canvas / unknown)");
	}

	/** {@link #applyFacing} minus the paint-time fallback: only sets a facing the state supports. */
	private static BlockState applyFacingStrict(BlockState state, Direction dir) {
		if (state.hasProperty(BlockStateProperties.FACING))
			return state.setValue(BlockStateProperties.FACING, dir);
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && dir.getAxis().isHorizontal())
			return state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
		if (state.hasProperty(BlockStateProperties.ROTATION_16) && dir.getAxis().isHorizontal()) {
			int rot = switch (dir) {
				case SOUTH -> 0;
				case WEST -> 4;
				case NORTH -> 8;
				case EAST -> 12;
				default -> 0;
			};
			return state.setValue(BlockStateProperties.ROTATION_16, rot);
		}
		return state;
	}

	/**
	 * Asks for a destination via the system save dialog and writes the blueprint as compressed
	 * NBT. The dialog blocks, so it runs off-thread; the tag is snapshotted first.
	 */
	private void exportBlueprint() {
		CompoundTag tag = writeBlueprintTag();
		Path dir = blueprintDir();
		new Thread(() -> {
			try {
				Files.createDirectories(dir);
			} catch (IOException ignored) {
			}
			String path;
			try (MemoryStack stack = MemoryStack.stackPush()) {
				PointerBuffer filter = stack.mallocPointer(1);
				filter.put(stack.UTF8("*.nbt")).flip();
				path = TinyFileDialogs.tinyfd_saveFileDialog("Export blueprint",
						dir.resolve("blueprint.nbt").toString(), filter, "Builder blueprint (*.nbt)");
			}
			if (path == null) return; // cancelled
			if (!path.endsWith(".nbt")) path += ".nbt";
			try {
				NbtIo.writeCompressed(tag, new File(path).toPath());
				status("Exported to " + new File(path).getName());
			} catch (IOException e) {
				status("Export failed: " + e.getMessage());
			}
		}, "Refraction blueprint export").start();
	}

	/** Asks for a blueprint file via the system open dialog and loads it into the editor. */
	private void importBlueprint() {
		Path dir = blueprintDir();
		new Thread(() -> {
			try {
				Files.createDirectories(dir);
			} catch (IOException ignored) {
			}
			String path;
			try (MemoryStack stack = MemoryStack.stackPush()) {
				PointerBuffer filter = stack.mallocPointer(1);
				filter.put(stack.UTF8("*.nbt")).flip();
				path = TinyFileDialogs.tinyfd_openFileDialog("Import blueprint",
						dir + File.separator, filter, "Builder blueprint (*.nbt)", false);
			}
			if (path == null) return; // cancelled
			try {
				CompoundTag tag = NbtIo.readCompressed(new File(path).toPath(), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
				Minecraft.getInstance().execute(() -> applyBlueprintTag(tag));
			} catch (IOException e) {
				status("Import failed: " + e.getMessage());
			}
		}, "Refraction blueprint import").start();
	}

	@Override
	public void onClose() {
		sendGrid();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
