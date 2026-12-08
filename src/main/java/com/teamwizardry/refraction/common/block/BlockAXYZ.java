package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.DimWithPos;
import com.teamwizardry.refraction.api.IOpticConnectable;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.init.ModBlocks;
import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author WireSegal
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; connection props computed in {@link #updateShape}
 * (no {@code getActualState}); {@code gnu.trove} maps -> {@link HashMap}; dimensions are
 * {@link net.minecraft.resources.ResourceKey}s via {@link DimWithPos}; {@code WorldSavedData}->
 * {@link SavedData} on the owning {@link ServerLevel}; piston moves ride Forge's
 * {@code PistonEvent.Pre} instead of the 1.12 {@code Blocks.PISTON_EXTENSION} polling. The
 * {@code PacketAXYZMarks} render is replaced by server-spawned end-rod particles. Random-name
 * {@code ItemModBlock} dropped (plain BlockItem in ModItems).</p>
 */
public class BlockAXYZ extends Block implements EntityBlock, ILightSink, IOpticConnectable {

	public static final BooleanProperty[] PROPS = new BooleanProperty[]{
			BooleanProperty.create("down"),
			BooleanProperty.create("up"),
			BooleanProperty.create("north"),
			BooleanProperty.create("south"),
			BooleanProperty.create("west"),
			BooleanProperty.create("east")
	};

	// Bindings
	public final Map<DimWithPos, DimWithPos> mappedPositions = new HashMap<>();
	private static final VoxelShape SHAPE = box(3, 3, 3, 13, 13, 13);

	public BlockAXYZ(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.COLOR_ORANGE).strength(2F, 10F).sound(BlockSoundSets.METAL));
		BlockState def = defaultBlockState();
		for (BooleanProperty prop : PROPS) def = def.setValue(prop, false);
		registerDefaultState(def);
		NeoForge.EVENT_BUS.register(this);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PROPS);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new com.teamwizardry.refraction.common.tile.TileAXYZ(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		// The binding lives in the tile's NBT; no per-tick work is needed here.
		return null;
	}

	/**
	 * Seeds the six connection flags from the neighbourhood. {@code updateShape} only fires when a
	 * neighbour changes, so without this an AXYZ placed against an existing fiber never draws its
	 * dongle (1.12 recomputed the flags every frame in {@code getActualState}).
	 */
	@Nullable
	@Override
	public BlockState getStateForPlacement(@Nonnull net.minecraft.world.item.context.BlockPlaceContext context) {
		return Block.updateFromNeighbourShapes(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState updateShape(@Nonnull BlockState state, @Nonnull net.minecraft.world.level.LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction direction, @Nonnull BlockPos neighborPos, @Nonnull BlockState neighborState, @Nonnull net.minecraft.util.RandomSource random) {
		boolean connected = neighborState.getBlock() instanceof BlockOpticFiber &&
				neighborState.getValue(BlockOpticFiber.FACING).contains(direction.getOpposite());
		return state.setValue(PROPS[direction.ordinal()], connected);
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return SHAPE;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	/**
	 * A broken (not moved) relay drops its binding, in both directions: the pair is meaningless once
	 * either end is gone. {@code isMoving} is set while a piston carries the block, and that case is
	 * handled by {@link #onPistonMove}.
	 */
	@SuppressWarnings("deprecation")
	@Override
	public void affectNeighborsAfterRemoval(@Nonnull BlockState state, @Nonnull net.minecraft.server.level.ServerLevel world, @Nonnull BlockPos pos, boolean isMoving) {
		if (!world.isClientSide() && !isMoving) {
			DimWithPos key = new DimWithPos(world, pos);
			boolean changed = mappedPositions.remove(key) != null;
			changed |= mappedPositions.values().removeIf(key::equals);
			if (changed) save(world);
		}
		super.affectNeighborsAfterRemoval(state, world, pos, isMoving);
	}

	/**
	 * Quantum entanglement: a piston shoves the generator and its bound wormhole mouth travels with
	 * it, so the pair keeps its separation and the generator acts as a cursor for the far end.
	 * (A translocator's dispersion push moves the generator <em>alone</em>, which is what pulls the
	 * two ends apart in the first place — see {@link BlockTranslocator#handleFiberBeam}.)
	 *
	 * <p>Vanilla moves the block itself. The 1.12 original hand-placed it out of a
	 * {@code MOVING_PISTON} check, which in 1.20 races the piston's own two-tick move and dropped
	 * the generator as an item instead of pushing it. Runs on {@code Pre} because the structure
	 * resolver reads the world, and by {@code Post} the blocks have left the positions it reports.</p>
	 */
	@SubscribeEvent
	public void onPistonMove(net.neoforged.neoforge.event.level.PistonEvent.Pre event) {
		if (mappedPositions.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
		net.minecraft.world.level.block.piston.PistonStructureResolver resolver = event.getStructureHelper();
		if (resolver == null || !resolver.resolve()) return;

		boolean changed = false;
		for (BlockPos p : resolver.getToDestroy()) {
			DimWithPos gone = new DimWithPos(level, p);
			changed |= mappedPositions.remove(gone) != null;
			changed |= mappedPositions.values().removeIf(gone::equals);
		}
		List<BlockPos> pushed = resolver.getToPush();
		if (!pushed.isEmpty()) {
			Direction move = event.getPistonMoveType().isExtend ? event.getDirection() : event.getDirection().getOpposite();
			Set<DimWithPos> moving = new HashSet<>();
			for (BlockPos p : pushed) moving.add(new DimWithPos(level, p));

			Map<DimWithPos, DimWithPos> shifted = new HashMap<>();
			for (Map.Entry<DimWithPos, DimWithPos> e : mappedPositions.entrySet()) {
				DimWithPos generator = e.getKey(), mouth = e.getValue();
				if (moving.contains(generator)) {
					generator = new DimWithPos(level, generator.pos().relative(move));
					mouth = new DimWithPos(mouth.dim(), mouth.pos().relative(move));
					changed = true;
				}
				shifted.put(generator, mouth);
			}
			mappedPositions.clear();
			mappedPositions.putAll(shifted);
		}
		if (changed) save(level);
	}

	@SubscribeEvent
	public void onWorldLoad(LevelEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel serverLevel)
			WorldData.get(serverLevel);
	}

	@SubscribeEvent
	public void onWorldUnload(LevelEvent.Unload event) {
		if (event.getLevel() instanceof ServerLevel serverLevel)
			WorldData.get(serverLevel).setDirty();
	}

	@SubscribeEvent
	public void tickEnd(ServerTickEvent.Post event) {
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (server == null) return;

		// Decorative binding marks: end-rod sparkles at every bound position pair (replaces the 1.12
		// PacketAXYZMarks render; ServerLevel.sendParticles broadcasts to tracking clients).
		if (server.getTickCount() % 20 == 0) {
			for (java.util.Map.Entry<DimWithPos, DimWithPos> entry : new java.util.HashMap<>(mappedPositions).entrySet()) {
				spawnMark(server, entry.getKey());
				spawnMark(server, entry.getValue());
			}
		}
	}

	private void spawnMark(MinecraftServer server, DimWithPos p) {
		ServerLevel world = server.getLevel(p.dim());
		if (world != null && world.isLoaded(p.pos()))
			world.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
					p.pos().getX() + 0.5, p.pos().getY() + 0.5, p.pos().getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.01);
	}

	public void save(Level world) {
		if (world instanceof ServerLevel serverLevel)
			WorldData.get(serverLevel).setDirty();
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		handleFiberBeam(world, pos, beam);
		return true;
	}

	@Nonnull
	@Override
	public List<Direction> getAvailableFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing) {
		return Lists.newArrayList(Direction.values());
	}

	@Override
	public void handleFiberBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		DimWithPos key = new DimWithPos(world, pos);
		if (mappedPositions.containsKey(key)) {
			BlockPos mapPos = mappedPositions.get(key).pos();
			beam.createSimilarBeam(Vec3.atLowerCornerOf(mapPos).add(0.5, 0.5, 0.5), beam.slope)
					.setEffect(beam.effect.copy().setPotency((int) (beam.getAlpha() / 1.05))).spawn();
		}
	}

	public static class WorldData extends SavedData {

		public static final net.minecraft.world.level.saveddata.SavedDataType<WorldData> TYPE =
				new net.minecraft.world.level.saveddata.SavedDataType<>(
						Identifier.fromNamespaceAndPath(Constants.MOD_ID, "laser_relay_pairs"),
						WorldData::new,
						com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.STRING)
								.xmap(WorldData::new, WorldData::entries),
						net.minecraft.util.datafix.DataFixTypes.LEVEL);

		private final java.util.Map<String, String> entries;

		public WorldData() {
			this(java.util.Map.of());
		}

		private WorldData(java.util.Map<String, String> entries) {
			this.entries = new java.util.HashMap<>(entries);
			ModBlocks.AXYZ.get().mappedPositions.clear();
			entries.forEach((key, value) -> ModBlocks.AXYZ.get().mappedPositions.put(
					DimWithPos.fromString(key), DimWithPos.fromString(value)));
		}

		private java.util.Map<String, String> entries() {
			java.util.Map<String, String> map = new java.util.HashMap<>();
			for (java.util.Map.Entry<DimWithPos, DimWithPos> e : ModBlocks.AXYZ.get().mappedPositions.entrySet())
				map.put(e.getKey().toString(), e.getValue().toString());
			return map;
		}

		public static WorldData get(ServerLevel level) {
			return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
		}
	}
}
