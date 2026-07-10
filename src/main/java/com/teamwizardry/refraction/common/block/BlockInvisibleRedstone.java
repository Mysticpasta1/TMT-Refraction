package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.common.tile.TileInvisibleRedstone;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code POWER} is an {@link IntegerProperty}; {@code canProvidePower}/{@code getWeakPower}
 * -> {@link #isSignalSource}/{@link #getSignal}; {@code getRenderType(INVISIBLE)}->
 * {@link #getRenderShape}; no collision/occlusion via {@link BlockBehaviour.Properties}. Redstone
 * connection is disabled through Forge's {@link #canConnectRedstone}. Not given a BlockItem.</p>
 */
public class BlockInvisibleRedstone extends Block implements EntityBlock {

	public static final IntegerProperty POWER = IntegerProperty.create("power", 0, 15);

	public BlockInvisibleRedstone() {
		super(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).instabreak().noOcclusion().noCollission().lightLevel(s -> 15));
		registerDefaultState(defaultBlockState().setValue(POWER, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(POWER);
	}

	@Override
	public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
		return false;
	}

	@Override
	public boolean getWeakChanges(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
		return true;
	}

	@SuppressWarnings("deprecation")
	@Override
	public boolean isSignalSource(@Nonnull BlockState state) {
		return true;
	}

	@SuppressWarnings("deprecation")
	@Override
	public int getSignal(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull Direction direction) {
		return state.getValue(POWER);
	}

	@Nonnull
	@Override
	public RenderShape getRenderShape(@Nonnull BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Nonnull
	@Override
	public VoxelShape getCollisionShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	public boolean canBeReplaced(@Nonnull BlockState state, @Nonnull net.minecraft.world.item.context.BlockPlaceContext context) {
		return true;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileInvisibleRedstone(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.INVISIBLE_REDSTONE.get() ? (lvl, pos, st, be) -> TileInvisibleRedstone.tick(lvl, pos, st, (TileInvisibleRedstone) be) : null;
	}
}
