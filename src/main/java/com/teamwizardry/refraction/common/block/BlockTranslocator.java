package com.teamwizardry.refraction.common.block;

import com.google.common.collect.Lists;
import com.teamwizardry.refraction.api.DimWithPos;
import com.teamwizardry.refraction.api.IOpticConnectable;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.effect.EffectDisperse;
import com.teamwizardry.refraction.common.tile.TileAXYZ;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * @author WireSegal
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; {@code DIRECTION}/{@code CONNECTED} kept, with
 * {@code CONNECTED} recomputed in {@link #updateShape} (no {@code getActualState}); AXYZ binding uses
 * {@link DimWithPos} keyed by {@link Level#dimension()}; sound via {@link SoundSource}.</p>
 */
public class BlockTranslocator extends Block implements IOpticConnectable {

	public static final EnumProperty<Direction> DIRECTION = BlockStateProperties.FACING;
	public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");

	private static final VoxelShape[] SHAPES = new VoxelShape[6];

	static {
		SHAPES[Direction.DOWN.ordinal()] = box(1, 0, 1, 15, 10, 15);
		SHAPES[Direction.UP.ordinal()] = box(1, 6, 1, 15, 16, 15);
		SHAPES[Direction.NORTH.ordinal()] = box(1, 1, 0, 15, 15, 10);
		SHAPES[Direction.SOUTH.ordinal()] = box(1, 1, 6, 15, 15, 16);
		SHAPES[Direction.WEST.ordinal()] = box(0, 1, 1, 10, 15, 15);
		SHAPES[Direction.EAST.ordinal()] = box(6, 1, 1, 16, 15, 15);
	}

	public BlockTranslocator(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(1F).sound(BlockSoundSets.GLASS).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(DIRECTION, Direction.NORTH).setValue(CONNECTED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(DIRECTION, CONNECTED);
	}

	@Nonnull
	@Override
	public List<Direction> getAvailableFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing) {
		if (facing != state.getValue(DIRECTION)) return Lists.newArrayList();
		return Lists.newArrayList(state.getValue(DIRECTION).getOpposite());
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState updateShape(@Nonnull BlockState state, @Nonnull net.minecraft.world.level.LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction direction, @Nonnull BlockPos neighborPos, @Nonnull BlockState neighborState, @Nonnull net.minecraft.util.RandomSource random) {
		Direction dir = state.getValue(DIRECTION);
		BlockState fiber = level.getBlockState(pos.relative(dir.getOpposite()));
		boolean connected = fiber.getBlock() instanceof BlockOpticFiber &&
				fiber.getValue(BlockOpticFiber.FACING).contains(dir);
		return state.setValue(CONNECTED, connected);
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return SHAPES[state.getValue(DIRECTION).ordinal()];
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	/**
	 * The output face lands against the block you clicked, so clicking an AXYZ's side puts the
	 * portal on it. {@code updateShape} only runs when a neighbour changes, so CONNECTED is seeded
	 * here — otherwise a translocator placed against an existing fiber never shows its dongle.
	 */
	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(DIRECTION, context.getClickedFace().getOpposite());
		return Block.updateFromNeighbourShapes(state, context.getLevel(), context.getClickedPos());
	}

	@Override
	public void handleFiberBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		BlockState state = world.getBlockState(pos);
		Direction dir = state.getValue(DIRECTION);
		if (!beam.slope.equals(PosUtils.getVecFromFacing(dir)))
			return;

		if (beam.effect instanceof EffectDisperse) {
			BlockState axyz = world.getBlockState(pos.relative(dir));
			BlockState check2 = world.getBlockState(pos.relative(dir, 2));
			if (axyz.getBlock() == ModBlocks.AXYZ.get() && check2.isAir()) {
				BlockAXYZ generatorBlock = ModBlocks.AXYZ.get();
				DimWithPos from = new DimWithPos(world, pos.relative(dir));
				DimWithPos to = new DimWithPos(world, pos.relative(dir, 2));
				// An already-bound generator keeps its far mouth and only walks further away; a fresh
				// one leaves its mouth behind in the cell it is about to vacate.
				DimWithPos mouth = generatorBlock.mappedPositions.getOrDefault(from, from);

				world.playSound(null, pos.relative(dir, 2), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1f, 1f);
				world.setBlockAndUpdate(pos.relative(dir), Blocks.AIR.defaultBlockState());
				world.setBlockAndUpdate(pos.relative(dir, 2), axyz);

				// Recorded only once the generator has moved. Clearing its old cell fires
				// BlockAXYZ.onRemove, which collapses every binding that touches that cell — and the
				// mouth this push leaves behind sits in exactly that cell.
				generatorBlock.mappedPositions.put(to, mouth);
				generatorBlock.save(world);

				// Persist the partner on the tile too, so the binding survives being carried by a
				// piston move (which captures/restores the BlockEntity NBT through the move).
				if (world.getBlockEntity(to.pos()) instanceof TileAXYZ tile) tile.setPartner(mouth);
				return;
			} else if (check2.getBlock() == ModBlocks.AXYZ.get()) return;
		}

		if (!world.isEmptyBlock(pos.relative(dir))) {
			Vec3 slope = beam.slope.normalize().scale(15.0 / 16.0);
			beam.createSimilarBeam(PosUtils.getSideCenter(pos, dir).add(slope), PosUtils.getVecFromFacing(dir)).spawn();
		} else beam.createSimilarBeam(PosUtils.getSideCenter(pos, dir), PosUtils.getVecFromFacing(dir)).spawn();
	}
}
