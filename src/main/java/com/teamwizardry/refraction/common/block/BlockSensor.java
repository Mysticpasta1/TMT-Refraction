package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; power via {@link #isSignalSource}/{@link #getSignal};
 * {@code canPlaceBlockAt}->{@link #canSurvive}; scheduled reset via {@link Level#scheduleTick} +
 * {@link #tick}; {@code getBoundingBox}->{@link #getShape}.</p>
 */
public class BlockSensor extends Block implements ILightSink {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final BooleanProperty ON = BooleanProperty.create("on");

	private static final VoxelShape SHAPE = box(5, 5, 5, 11, 11, 11);

	public BlockSensor(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(1F).sound(BlockSoundSets.GLASS).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(ON, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ON);
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return SHAPE;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getClickedFace());
	}

	@SuppressWarnings("deprecation")
	@Override
	public boolean canSurvive(@Nonnull BlockState state, @Nonnull LevelReader level, @Nonnull BlockPos pos) {
		Direction facing = state.getValue(FACING);
		BlockPos support = pos.relative(facing.getOpposite());
		return level.getBlockState(support).isFaceSturdy(level, support, facing);
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState updateShape(@Nonnull BlockState state, @Nonnull net.minecraft.world.level.LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction direction, @Nonnull BlockPos neighborPos, @Nonnull BlockState neighborState, @Nonnull net.minecraft.util.RandomSource random) {
		return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
	}

	@SuppressWarnings("deprecation")
	@Override
	public boolean isSignalSource(@Nonnull BlockState state) {
		return true;
	}

	@SuppressWarnings("deprecation")
	@Override
	public int getSignal(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull Direction direction) {
		return state.getValue(ON) ? 15 : 0;
	}

	@SuppressWarnings("deprecation")
	@Override
	public int getDirectSignal(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull Direction direction) {
		return state.getValue(ON) ? 15 : 0;
	}

	@SuppressWarnings("deprecation")
	@Override
	public void tick(@Nonnull BlockState state, @Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull RandomSource random) {
		level.setBlock(pos, state.setValue(ON, false), 3);
		level.updateNeighborsAt(pos, this);
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		world.setBlock(pos, world.getBlockState(pos).setValue(ON, true), 3);
		world.updateNeighborsAt(pos, this);
		world.scheduleTick(pos, this, 20);
		return false;
	}
}
