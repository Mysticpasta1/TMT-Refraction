package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.effect.EffectAttract;
import com.teamwizardry.refraction.common.effect.EffectDisperse;
import com.teamwizardry.refraction.common.effect.EffectGravity;
import com.teamwizardry.refraction.common.effect.EffectVoid;
import com.teamwizardry.refraction.common.tile.TileElectronExciter;
import com.teamwizardry.refraction.init.ModBlockEntities;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Created by Saad on 8/16/2016.
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock}; connection props
 * (UP/DOWN/LEFT/RIGHT) recomputed in {@link #updateShape} (no {@code getActualState});
 * {@code EnumFacing}->{@link Direction}, {@code dotProduct}->{@code dot}.</p>
 */
public class BlockElectronExciter extends Block implements EntityBlock, ILightSink {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final BooleanProperty UP = BooleanProperty.create("up");
	public static final BooleanProperty DOWN = BooleanProperty.create("down");
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");

	public BlockElectronExciter(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
				.setValue(UP, false).setValue(DOWN, false).setValue(LEFT, false).setValue(RIGHT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, UP, DOWN, LEFT, RIGHT);
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nullable
	private TileElectronExciter getTE(Level world, BlockPos pos) {
		BlockEntity tile = world.getBlockEntity(pos);
		return tile instanceof TileElectronExciter ? (TileElectronExciter) tile : null;
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Player placer = context.getPlayer();
		Direction facing;
		if (placer != null && placer.getXRot() > 45) facing = Direction.UP;
		else if (placer != null && placer.getXRot() < -45) facing = Direction.DOWN;
		else facing = context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.effect == null || beam.isAesthetic()) return true;

		if (beam.effect instanceof EffectAttract) {
			if (beam.getAlpha() > 128) trySpawnBridge(world, pos, beam, (BlockLightBridgeBase) ModBlocks.LIGHT_BRIDGE.get());
		} else if (beam.effect instanceof EffectDisperse) {
			Direction block = world.getBlockState(pos).getValue(FACING);
			if (beam.slope.normalize().dot(vec(block.getOpposite())) > 0.999) {
				Set<Direction> exciters = getValidNeighbors(world, pos, block, false);
				if (!exciters.isEmpty()) {
					for (Direction facing : exciters) {
						beam.createSimilarBeam(PosUtils.getSideCenter(pos.relative(facing), block), PosUtils.getVecFromFacing(block), new EffectGravity())
								.spawn();
					}
				}
			}
		} else if (beam.effect instanceof EffectVoid) {
			if (beam.getAlpha() > 128) trySpawnBridge(world, pos, beam, (BlockLightBridgeBase) ModBlocks.DARK_BRIDGE.get());
		}
		return true;
	}

	private static Vec3 vec(Direction dir) {
		return new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
	}

	private void trySpawnBridge(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam, BlockLightBridgeBase bridgeBlock) {
		Direction block = world.getBlockState(pos).getValue(FACING);
		if (isIncomingBeamValid(world, pos, block, beam)) {
			TileElectronExciter exciter = getTE(world, pos);
			if (exciter != null) {
				exciter.hasCardinalBeam = true;
				exciter.expire = Constants.SOURCE_TIMER;
				if (!getValidNeighbors(world, pos, block, true).isEmpty()) {
					BlockPos bridgePos = pos.relative(block);
					// canBeReplaced, not isEmptyBlock: the beam that powers the exciter fills its own
					// path with (replaceable) BlockBeamLight markers, so the bridge cell is never air.
					if (world.getBlockState(bridgePos).canBeReplaced())
						world.setBlock(bridgePos, Block.updateFromNeighbourShapes(
								bridgeBlock.defaultBlockState().setValue(BlockLightBridgeBase.FACING, block.getAxis()), world, bridgePos), 3);
				}
			}
		}
	}

	private Set<Direction> getValidNeighbors(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Direction block, boolean requiresCardinal) {
		Set<Direction> exciters = new HashSet<>();
		for (Direction facing : Direction.values()) {
			if (facing != block && facing != block.getOpposite()) {
				TileElectronExciter neighbor = getTE(world, pos.relative(facing));
				if (neighbor != null)
					if (world.getBlockState(pos.relative(facing)).getValue(FACING) == block && (!requiresCardinal || neighbor.hasCardinalBeam)) {
						exciters.add(facing);
					}
			}
		}
		return exciters;
	}

	private boolean isIncomingBeamValid(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Direction block, @Nonnull Beam beam) {
		return beam.slope.normalize().dot(vec(block.getOpposite())) > 0.999
				&& !(world.getBlockState(pos.relative(block)).getBlock() instanceof BlockOpticFiber);
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState updateShape(@Nonnull BlockState state, @Nonnull net.minecraft.world.level.LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction direction, @Nonnull BlockPos neighborPos, @Nonnull BlockState neighborState, @Nonnull net.minecraft.util.RandomSource random) {
		return computeConnections(state, level, pos);
	}

	private BlockState computeConnections(BlockState state, net.minecraft.world.level.LevelReader world, BlockPos pos) {
		Direction facing = state.getValue(FACING);
		boolean up, down, left, right;
		switch (facing) {
			case DOWN -> {
				up = checkState(world, pos.relative(Direction.NORTH), facing);
				down = checkState(world, pos.relative(Direction.SOUTH), facing);
				left = checkState(world, pos.relative(Direction.WEST), facing);
				right = checkState(world, pos.relative(Direction.EAST), facing);
			}
			case UP -> {
				up = checkState(world, pos.relative(Direction.SOUTH), facing);
				down = checkState(world, pos.relative(Direction.NORTH), facing);
				left = checkState(world, pos.relative(Direction.EAST), facing);
				right = checkState(world, pos.relative(Direction.WEST), facing);
			}
			case NORTH -> {
				up = checkState(world, pos.relative(Direction.UP), facing);
				down = checkState(world, pos.relative(Direction.DOWN), facing);
				left = checkState(world, pos.relative(Direction.EAST), facing);
				right = checkState(world, pos.relative(Direction.WEST), facing);
			}
			case SOUTH -> {
				up = checkState(world, pos.relative(Direction.UP), facing);
				down = checkState(world, pos.relative(Direction.DOWN), facing);
				left = checkState(world, pos.relative(Direction.WEST), facing);
				right = checkState(world, pos.relative(Direction.EAST), facing);
			}
			case WEST -> {
				up = checkState(world, pos.relative(Direction.UP), facing);
				down = checkState(world, pos.relative(Direction.DOWN), facing);
				left = checkState(world, pos.relative(Direction.NORTH), facing);
				right = checkState(world, pos.relative(Direction.SOUTH), facing);
			}
			case EAST -> {
				up = checkState(world, pos.relative(Direction.UP), facing);
				down = checkState(world, pos.relative(Direction.DOWN), facing);
				left = checkState(world, pos.relative(Direction.SOUTH), facing);
				right = checkState(world, pos.relative(Direction.NORTH), facing);
			}
			default -> {
				up = down = left = right = false;
			}
		}
		return state.setValue(UP, up).setValue(DOWN, down).setValue(LEFT, left).setValue(RIGHT, right);
	}

	private boolean checkState(net.minecraft.world.level.LevelReader world, BlockPos pos, Direction facing) {
		BlockState state = world.getBlockState(pos);
		return state.getBlock() == this && state.getValue(FACING) == facing;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileElectronExciter(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.ELECTRON_EXCITER.get() ? (lvl, pos, st, be) -> TileElectronExciter.tick(lvl, pos, st, (TileElectronExciter) be) : null;
	}
}
