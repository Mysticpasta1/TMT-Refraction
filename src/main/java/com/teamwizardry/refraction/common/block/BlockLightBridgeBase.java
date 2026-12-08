package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.api.raytrace.ILaserTrace;
import com.teamwizardry.refraction.api.raytrace.Tri;
import com.teamwizardry.refraction.api.soundmanager.ISoundEmitter;
import com.teamwizardry.refraction.api.soundmanager.SoundManager;
import com.teamwizardry.refraction.common.tile.TileElectronExciter;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/**
 * 1.20.1 port of the light/dark bridge base.
 *
 * <p>{@code BlockMod}->{@link Block}; the {@code FACING} axis + UP/DOWN/LEFT/RIGHT connection props are
 * kept but recomputed in {@link #updateShape} (no {@code getActualState}); collision/selection via
 * {@link #getShape}; {@code addSpeakerNode} on {@link #onPlace}; the beam-render {@code PacketLaserFX}
 * send is deferred (see {@link #showBeam}). {@code ILaserTrace} returns a {@link BlockHitResult}; the
 * refraction geometry uses the internal {@link #traceRefraction}.</p>
 */
public abstract class BlockLightBridgeBase extends Block implements ILightSink, ISoundEmitter, ILaserTrace {

	public static final EnumProperty<Direction.Axis> FACING = EnumProperty.create("axis", Direction.Axis.class);
	public static final BooleanProperty UP = BooleanProperty.create("up");
	public static final BooleanProperty DOWN = BooleanProperty.create("down");
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");

	// {axis} -> [up, down, left, right] neighbour directions
	private static final Direction[][] SPINS = new Direction[][]{
			{Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH},   // X
			{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}, // Y
			{Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST}      // Z
	};

	private static final VoxelShape SHAPE_X = box(0, 7.5, 7.5, 16, 8.5, 8.5);
	private static final VoxelShape SHAPE_Y = box(7.5, 0, 7.5, 8.5, 16, 8.5);
	private static final VoxelShape SHAPE_Z = box(7.5, 7.5, 0, 8.5, 8.5, 16);

	public BlockLightBridgeBase(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.Axis.Y)
				.setValue(UP, false).setValue(DOWN, false).setValue(LEFT, false).setValue(RIGHT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, UP, DOWN, LEFT, RIGHT);
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState updateShape(@Nonnull BlockState state, @Nonnull net.minecraft.world.level.LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction direction, @Nonnull BlockPos neighborPos, @Nonnull BlockState neighborState, @Nonnull net.minecraft.util.RandomSource random) {
		Direction.Axis axis = state.getValue(FACING);
		Direction[] facings = SPINS[axis.ordinal()];
		boolean up = connects(level, pos.relative(facings[0]), axis);
		boolean down = connects(level, pos.relative(facings[1]), axis);
		boolean left = connects(level, pos.relative(facings[2]), axis);
		boolean right = connects(level, pos.relative(facings[3]), axis);
		return state.setValue(UP, up && (!down || left || right))
				.setValue(DOWN, down && (!up || left || right))
				.setValue(LEFT, left && (up || down || !right))
				.setValue(RIGHT, right && (up || down || !left));
	}

	private boolean connects(BlockGetter world, BlockPos pos, Direction.Axis axis) {
		BlockState state = world.getBlockState(pos);
		return state.getBlock() == this && state.getValue(FACING) == axis;
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		Direction.Axis axis = state.getValue(FACING);
		VoxelShape base = switch (axis) {
			case X -> SHAPE_X;
			case Y -> SHAPE_Y;
			case Z -> SHAPE_Z;
		};
		Direction[] facings = SPINS[axis.ordinal()];
		// Raw connectivity, not the UP/DOWN/LEFT/RIGHT props: the props carry 1.12's *visual*
		// exclusion logic (getActualState), while collision there used plain neighbour checks —
		// using the props here leaves walk-through gaps (e.g. the middle line of 3+ parallel
		// bridges renders armless and you'd fall through it).
		for (Direction dir : facings)
			if (connects(level, pos.relative(dir), axis)) base = Shapes.or(base, armShape(axis, dir));
		return base;
	}

	/**
	 * A connection arm: spans the full block along the bridge {@code axis} (so adjacent blocks form a
	 * continuous walkable surface), stays 1px thick on the remaining perpendicular dimension, and
	 * extends from the centre bar out to the edge toward {@code dir}. Matches the 1.12 AABBs; the prior
	 * port made the arm 1px along the axis too, leaving gaps you fell through.
	 */
	private VoxelShape armShape(Direction.Axis axis, Direction dir) {
		double[] min = {7.5, 7.5, 7.5};
		double[] max = {8.5, 8.5, 8.5};
		int ai = axis.ordinal();
		min[ai] = 0;
		max[ai] = 16;
		int di = dir.getAxis().ordinal();
		if (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
			min[di] = 8.5;
			max[di] = 16;
		} else {
			min[di] = 0;
			max[di] = 7.5;
		}
		return box(min[0], min[1], min[2], max[0], max[1], max[2]);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void onPlace(@Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull BlockState oldState, boolean isMoving) {
		super.onPlace(state, worldIn, pos, oldState, isMoving);
		SoundManager.INSTANCE.addSpeakerNode(worldIn, pos, this);
	}

	protected abstract boolean checkEffect(Effect effect);

	protected abstract BlockLightBridgeBase getBridgeBlock();

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		Direction.Axis block = world.getBlockState(pos).getValue(FACING);
		Direction positive = Direction.fromAxisAndDirection(block, Direction.AxisDirection.POSITIVE);
		Direction negative = Direction.fromAxisAndDirection(block, Direction.AxisDirection.NEGATIVE);
		Vec3 slope = beam.slope.normalize();
		if (slope.dot(vec(positive)) > 0.999 || slope.dot(vec(negative)) > 0.999) {

			Direction facing = PosUtils.getFacing(beam.initLoc, beam.finalLoc);
			if (facing == null) return false;

			for (int i = 1; i < ConfigValues.BEAM_RANGE; i++) {
				BlockPos backwards = pos.relative(facing, i);
				if (world.getBlockState(backwards).getBlock() == ModBlocks.ELECTRON_EXCITER.get() && checkEffect(beam.effect)) {
					BlockState baseExciterState = world.getBlockState(backwards);
					Direction baseExciterFacing = baseExciterState.getValue(BlockElectronExciter.FACING);
					BlockEntity be = world.getBlockEntity(backwards);
					if (be instanceof TileElectronExciter exciter) {
						if (isNeighborValid(world, pos, backwards, baseExciterFacing)) {
							exciter.expire = Constants.SOURCE_TIMER;
							BlockPos next = pos.relative(baseExciterFacing);
							// canBeReplaced, not isEmptyBlock: the powering beam fills its own path
							// with (replaceable) BlockBeamLight markers, so the next cell is never air.
							if (world.getBlockState(next).canBeReplaced())
								world.setBlock(next, Block.updateFromNeighbourShapes(
										getBridgeBlock().defaultBlockState().setValue(FACING, baseExciterFacing.getAxis()), world, next), 3);
							return true;
						} else world.removeBlock(pos, false);
					} else world.removeBlock(pos, false);
				} else if (world.getBlockState(backwards).isAir()) {
					world.removeBlock(pos, false);
				}
			}
		} else
			fireColor(world, pos, beam.finalLoc, beam.finalLoc.subtract(beam.initLoc).normalize(), ConfigValues.AIR_IOR, beam);
		return false;
	}

	private static Vec3 vec(Direction dir) {
		return new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
	}

	private boolean isNeighborValid(@Nonnull Level world, @Nonnull BlockPos origin, @Nonnull BlockPos backwards, Direction baseExciterFacing) {
		boolean hasValidNeighbor = false;
		for (Direction facing : Direction.values()) {
			if (facing != baseExciterFacing && facing != baseExciterFacing.getOpposite()) {
				BlockEntity neighbor = world.getBlockEntity(backwards.relative(facing));
				if (neighbor instanceof TileElectronExciter exciter && exciter.hasCardinalBeam) {
					if (!(world.getBlockState(origin.relative(facing)).getBlock() instanceof BlockOpticFiber))
						hasValidNeighbor = true;
					break;
				}
			}
		}
		return hasValidNeighbor;
	}

	private void fireColor(Level world, BlockPos pos, Vec3 hitPos, Vec3 ref, double IORMod, Beam beam) {
		BlockState state = world.getBlockState(pos);
		BlockPrism.RayTraceResultData<Vec3> r = traceRefraction(state, world, pos, hitPos.subtract(ref), hitPos.add(ref));
		if (r == null || r.data == null) return;
		Vec3 normal = r.data;
		ref = refracted(ConfigValues.AIR_IOR + IORMod, ConfigValues.AIR_IOR + IORMod, ref, normal).normalize();
		hitPos = r.hitVec;

		for (int i = 0; i < 5; i++) {
			r = traceRefraction(state, world, pos, hitPos.add(ref), hitPos);
			if (r == null || r.data == null) break;
			normal = r.data.scale(-1);
			Vec3 oldRef = ref;
			ref = refracted(ConfigValues.AIR_IOR + IORMod, ConfigValues.AIR_IOR + IORMod, ref, normal).normalize();
			if (Double.isNaN(ref.x) || Double.isNaN(ref.y) || Double.isNaN(ref.z)) {
				ref = oldRef;
				break;
			}
			showBeam(world, hitPos, r.hitVec, beam.getColor());
			hitPos = r.hitVec;
		}

		beam.createSimilarBeam(hitPos, ref).spawn();
	}

	private Vec3 refracted(double from, double to, Vec3 vec, Vec3 normal) {
		double r = from / to, c = -normal.dot(vec);
		return vec.scale(r).add(normal.scale((r * c) - Math.sqrt(1 - (r * r) * (1 - (c * c)))));
	}

	private void showBeam(Level world, Vec3 start, Vec3 end, Color color) {
		// Render the pass-through refraction segment (shares BlockLens' PacketLaserFX sender).
		BlockLens.showBeam(world, start, end, color);
	}

	@Nullable
	@Override
	public BlockHitResult collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {
		BlockPrism.RayTraceResultData<Vec3> r = traceRefraction(blockState, worldIn, pos, startRaw, endRaw);
		return r == null ? null : r.toBlockHitResult();
	}

	public BlockPrism.RayTraceResultData<Vec3> traceRefraction(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {
		Matrix4 matrixA = new Matrix4();
		Matrix4 matrixB = new Matrix4();

		Vec3
				a = new Vec3(0.001, 0.001, 0),
				b = new Vec3(1, 0.001, 0.5),
				c = new Vec3(0.001, 0.001, 1),
				A = a.add(0, 0.998, 0),
				B = b.add(0, 0.998, 0),
				C = c.add(0, 0.998, 0);

		Tri[] tris = new Tri[]{
				new Tri(a, b, c),
				new Tri(A, C, B),

				new Tri(a, c, C),
				new Tri(a, C, A),

				new Tri(a, A, B),
				new Tri(a, B, b),

				new Tri(b, B, C),
				new Tri(b, C, c),
		};

		Vec3 origin = Vec3.atLowerCornerOf(pos);
		Vec3 start = matrixA.apply(startRaw.subtract(origin).subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5);
		Vec3 end = matrixA.apply(endRaw.subtract(origin).subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5);

		Tri hitTri = null;
		Vec3 hit = null;
		double shortestSq = Double.POSITIVE_INFINITY;

		for (Tri tri : tris) {
			Vec3 v = tri.trace(start, end);
			if (v != null) {
				double distSq = start.subtract(v).lengthSqr();
				if (distSq < shortestSq) {
					hit = v;
					shortestSq = distSq;
					hitTri = tri;
				}
			}
		}

		if (hit == null)
			return null;

		return new BlockPrism.RayTraceResultData<Vec3>(matrixB.apply(hit.subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5).add(origin), Direction.UP, pos).data(matrixB.apply(hitTri.normal()));
	}
}
