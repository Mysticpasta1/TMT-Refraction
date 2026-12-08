package com.teamwizardry.refraction.common.block;

import com.google.common.collect.Lists;
import com.teamwizardry.refraction.api.EnumBiFacing;
import com.teamwizardry.refraction.api.IOpticConnectable;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Saad on 9/15/2016.
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; the connected-state {@code FACING} is now an
 * {@link EnumProperty}&lt;{@link EnumBiFacing}&gt; (LibrarianLib's {@code EnumBiFacing} reimplemented
 * in {@code api}); {@code getActualState}/metadata removed — connections are (re)computed on placement
 * and in {@link #updateShape}; {@code addCollisionBoxToList}->{@link #getShape} built from the two
 * cable ends; {@code beam.trace} is a {@link net.minecraft.world.phys.HitResult}.</p>
 */
public class BlockOpticFiber extends Block implements IOpticConnectable, ILightSink {

	public static final EnumProperty<EnumBiFacing> FACING = EnumProperty.create("facings", EnumBiFacing.class);

	private static final VoxelShape CENTER = box(6, 6, 6, 10, 10, 10);
	private static final VoxelShape[] ARMS = new VoxelShape[6];

	static {
		ARMS[Direction.DOWN.ordinal()] = box(6, 0, 6, 10, 6, 10);
		ARMS[Direction.UP.ordinal()] = box(6, 10, 6, 10, 16, 10);
		ARMS[Direction.NORTH.ordinal()] = box(6, 6, 0, 10, 10, 6);
		ARMS[Direction.SOUTH.ordinal()] = box(6, 6, 10, 10, 10, 16);
		ARMS[Direction.WEST.ordinal()] = box(0, 6, 6, 6, 10, 10);
		ARMS[Direction.EAST.ordinal()] = box(10, 6, 6, 16, 10, 10);
	}

	public BlockOpticFiber(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(1F).sound(BlockSoundSets.GLASS).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(FACING, EnumBiFacing.UP_DOWN));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		EnumBiFacing facing = state.getValue(FACING);
		VoxelShape shape = CENTER;
		shape = Shapes.or(shape, ARMS[facing.getPrimary().ordinal()]);
		shape = Shapes.or(shape, ARMS[facing.getSecondary().ordinal()]);
		return shape;
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		EnumBiFacing facing = getBiFacing(world, pos);
		if (facing == null)
			return true;

		EnumBiFacing primary = getBiFacing(world, pos.relative(facing.getPrimary()));
		EnumBiFacing secondary = getBiFacing(world, pos.relative(facing.getSecondary()));
		if (primary != null && secondary != null && primary.contains(facing.getPrimary().getOpposite()) && secondary.contains(facing.getSecondary().getOpposite()))
			return false;

		boolean primaryOpen = true;
		boolean secondaryOpen = true;
		if (primary != null && primary.contains(facing.getPrimary().getOpposite()))
			primaryOpen = false;
		if (secondary != null && secondary.contains(facing.getSecondary().getOpposite()))
			secondaryOpen = false;

		BlockPos curPos = null;
		Direction curFacing = null;
		EnumBiFacing curBiFacing = null;
		if (primaryOpen && secondaryOpen) {
		} else if (primaryOpen) {
			curPos = pos.relative(facing.getSecondary());
			curFacing = secondary.getOther(facing.getSecondary().getOpposite());
			curBiFacing = secondary;
		} else if (secondaryOpen) {
			curPos = pos.relative(facing.getPrimary());
			curFacing = primary.getOther(facing.getPrimary().getOpposite());
			curBiFacing = primary;
		}

		BlockPos nextPos;
		EnumBiFacing nextBiFacing = curBiFacing;
		while (nextBiFacing != null) {
			nextPos = curPos.relative(curFacing);
			nextBiFacing = getBiFacing(world, nextPos);
			if (nextBiFacing == null)
				break;
			if (!nextBiFacing.contains(curFacing.getOpposite()))
				break;
			curPos = nextPos;
			curFacing = nextBiFacing.getOther(curFacing.getOpposite());
			curBiFacing = nextBiFacing;
		}

		Direction beamDir = Direction.getApproximateNearest((float) beam.slope.x, (float) beam.slope.y, (float) beam.slope.z);
		Direction collisionSide = Utils.getCollisionSide(beam.trace);

		if (primaryOpen && secondaryOpen) {
			if (facing.contains(beamDir.getOpposite())) {
				if (beamDir.getOpposite() == collisionSide) {
					Direction opposite = beamDir.getOpposite();
					Direction other = facing.getOther(opposite);
					spawnBeam(world, beam, new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), other);
					return true;
				}
			}
		}
		if (primaryOpen && curPos != null) {
			if (facing.getPrimary() == beamDir.getOpposite()) {
				if (beamDir.getOpposite() == collisionSide) {
					spawnBeam(world, beam, new Vec3(curPos.getX() + 0.5, curPos.getY() + 0.5, curPos.getZ() + 0.5), curFacing);
					return true;
				}
			}
		}
		if (secondaryOpen && curPos != null) {
			if (facing.getSecondary() == beamDir.getOpposite()) {
				if (beamDir.getOpposite() == collisionSide) {
					spawnBeam(world, beam, new Vec3(curPos.getX() + 0.5, curPos.getY() + 0.5, curPos.getZ() + 0.5), curFacing);
					return true;
				}
			}
		}
		return false;
	}

	@Nullable
	private EnumBiFacing getBiFacing(Level world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (state.getBlock() != ModBlocks.OPTIC_FIBER.get())
			return null;
		return state.getValue(BlockOpticFiber.FACING);
	}

	private void spawnBeam(Level world, Beam beam, Vec3 loc, Direction dir) {
		BlockPos newPos = BlockPos.containing(loc).relative(dir);
		BlockState state = world.getBlockState(newPos);
		Beam newBeam = beam.createSimilarBeam(loc, getFacingVector(dir));
		if (state.getBlock() instanceof IOpticConnectable connectable) {
			connectable.handleFiberBeam(world, newPos, newBeam);
		} else newBeam.spawn();
	}

	private Vec3 getFacingVector(Direction facing) {
		return new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
	}

	@Override
	public void handleFiberBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		// NO-OP
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nonnull
	@Override
	public List<Direction> getAvailableFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction original) {
		EnumBiFacing facings = state.getValue(FACING);
		List<Direction> ret = Lists.newArrayList();

		Direction facing = facings.getPrimary();
		BlockState offsetState = source.getBlockState(pos.relative(facing));
		if (offsetState.getBlock() instanceof IOpticConnectable connectable) {
			List<Direction> offsetFacings = connectable.getAllFacings(offsetState, source, pos.relative(facing), facing);
			if (!offsetFacings.contains(facing.getOpposite()))
				ret.add(facing);
		} else
			ret.add(facing);

		facing = facings.getSecondary();
		offsetState = source.getBlockState(pos.relative(facing));
		if (offsetState.getBlock() instanceof IOpticConnectable connectable) {
			List<Direction> offsetFacings = connectable.getAllFacings(offsetState, source, pos.relative(facing), facing);
			if (!offsetFacings.contains(facing.getOpposite()))
				ret.add(facing);
		} else
			ret.add(facing);

		return ret;
	}

	@Nonnull
	@Override
	public List<Direction> getAllFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing) {
		EnumBiFacing facings = state.getValue(FACING);
		return Lists.newArrayList(facings.getPrimary(), facings.getSecondary());
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level worldIn = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction facing = context.getClickedFace();

		int largestPriority = 0;
		int secondPriority = 0;
		Direction primary = null;
		Direction secondary = null;
		for (Direction f : Direction.values()) {
			int priority = 0;
			if (f == facing || f == facing.getOpposite())
				priority += 1;
			if (hasConnectible(worldIn, pos, f))
				priority += 2;
			if (secondPriority < priority) {
				if (largestPriority < priority) {
					secondPriority = largestPriority;
					secondary = primary;

					largestPriority = priority;
					primary = f;
				} else {
					secondPriority = priority;
					secondary = f;
				}
			}
		}

		if (primary == null) primary = secondary == facing ? facing : facing.getOpposite();
		if (secondary == null) secondary = primary == facing.getOpposite() ? facing.getOpposite() : facing;
		if (primary == secondary) secondary = primary.getOpposite();

		EnumBiFacing bi = EnumBiFacing.getBiForFacings(primary, secondary);
		return defaultBlockState().setValue(FACING, bi == null ? EnumBiFacing.UP_DOWN : bi);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void onPlace(@Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull BlockState oldState, boolean isMoving) {
		super.onPlace(state, worldIn, pos, oldState, isMoving);
		if (!worldIn.isClientSide()) {
			updateBlockState(worldIn, pos, state.getValue(FACING).getPrimary());
			updateBlockState(worldIn, pos, state.getValue(FACING).getSecondary());
		}
	}

	private void updateBlockState(Level worldIn, BlockPos pos, Direction f) {
		BlockState offset = worldIn.getBlockState(pos.relative(f));
		if (offset.getBlock() instanceof BlockOpticFiber) {
			Direction facing = getConnectible(worldIn, pos, f);
			if (facing != null) {
				Direction other = offset.getValue(FACING).getOther(facing);
				if (f.getOpposite() != other) {
					EnumBiFacing biFacing = EnumBiFacing.getBiForFacings(other, f.getOpposite());
					if (biFacing != null)
						worldIn.setBlock(pos.relative(f), offset.setValue(FACING, biFacing), 3);
				}
			}
		}
	}

	private boolean hasConnectible(BlockGetter world, BlockPos pos, Direction facing) {
		return getConnectible(world, pos, facing) != null;
	}

	@Nullable
	private Direction getConnectible(BlockGetter world, BlockPos pos, Direction facing) {
		BlockState state = world.getBlockState(pos.relative(facing));
		if (state.getBlock() instanceof IOpticConnectable connectable) {
			List<Direction> facings = connectable.getAvailableFacings(state, world, pos.relative(facing), facing);
			if (facings.contains(facing.getOpposite()))
				return facing.getOpposite();

			for (Direction cross : Direction.values())
				if (cross != facing.getOpposite() && facings.contains(cross)) {
					return cross;
				}
		}
		return null;
	}
}
