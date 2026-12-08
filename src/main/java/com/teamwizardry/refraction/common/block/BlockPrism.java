package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.api.raytrace.ILaserTrace;
import com.teamwizardry.refraction.api.raytrace.Tri;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; the custom {@link RayTraceResultData} no longer
 * extends the removed {@code RayTraceResult} (it is a plain data holder carrying the hit point, side
 * and a generic payload — only the {@code hitVec}/{@code data} are used by the refraction geometry).
 * {@code withRotation}/{@code withMirror}->{@link #rotate}/{@link #mirror}.</p>
 */
public class BlockPrism extends Block implements ILaserTrace, ILightSink {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	// Fine stepped approximation of the triangular prism: a wedge whose point faces the block's FACING
	// and whose flat back is on the opposite side (matching prism.obj / the blockstate rotation). More
	// steps = smoother outline.
	private static final int STEPS = 16;
	private static final VoxelShape SHAPE_EAST = wedge(Direction.EAST);
	private static final VoxelShape SHAPE_WEST = wedge(Direction.WEST);
	private static final VoxelShape SHAPE_SOUTH = wedge(Direction.SOUTH);
	private static final VoxelShape SHAPE_NORTH = wedge(Direction.NORTH);
	// Sideways placements: the prism lies on its side with the triangle in a vertical plane, so
	// vertical beams pass through the sloped faces and disperse. UP = ridge along Z (apex east,
	// splits X/Y beams); DOWN = ridge along X (apex south, splits Z/Y beams).
	private static final VoxelShape SHAPE_SIDE_X = sideWedge(true);
	private static final VoxelShape SHAPE_SIDE_Z = sideWedge(false);

	/** Wedge lying on its side: narrows vertically toward the apex ({@code alongX}: apex east, else apex south). */
	private static VoxelShape sideWedge(boolean alongX) {
		VoxelShape shape = Shapes.empty();
		double step = 16.0 / STEPS;
		for (int i = 0; i < STEPS; i++) {
			double lo = i * step, hi = lo + step;
			double half = lo / 2.0;
			double a = half, b = 16 - half;
			shape = Shapes.or(shape, alongX ? box(lo, a, 0, hi, b, 16) : box(0, a, lo, 16, b, hi));
		}
		return shape;
	}

	/** Builds the wedge for a horizontal facing: full-width flat back, narrowing to a point toward {@code facing}. */
	private static VoxelShape wedge(Direction facing) {
		VoxelShape shape = Shapes.empty();
		double step = 16.0 / STEPS;
		for (int i = 0; i < STEPS; i++) {
			double lo = i * step, hi = lo + step; // distance from the flat back toward the point
			double half = lo / 2.0;               // cross-axis inset that grows toward the point
			double a = half, b = 16 - half;
			VoxelShape slice = switch (facing) {
				case EAST -> box(lo, 0, a, hi, 16, b);
				case WEST -> box(16 - hi, 0, a, 16 - lo, 16, b);
				case SOUTH -> box(a, 0, lo, b, 16, hi);
				default -> box(a, 0, 16 - hi, b, 16, 16 - lo); // NORTH
			};
			shape = Shapes.or(shape, slice);
		}
		return shape;
	}

	public BlockPrism(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(1F).sound(BlockSoundSets.GLASS).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case WEST -> SHAPE_WEST;
			case SOUTH -> SHAPE_SOUTH;
			case NORTH -> SHAPE_NORTH;
			case UP -> SHAPE_SIDE_X;   // lying on its side, ridge north-south, apex east
			case DOWN -> SHAPE_SIDE_Z; // lying on its side, ridge east-west, apex south
			default -> SHAPE_EAST;
		};
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		BlockState state = world.getBlockState(pos);

		Color color = beam.getColor();

		int sum = color.getRed() + color.getBlue() + color.getGreen();
		if (sum == 0) return true;
		double red = color.getAlpha() * color.getRed() / (double) sum;
		double green = color.getAlpha() * color.getGreen() / (double) sum;
		double blue = color.getAlpha() * color.getBlue() / (double) sum;

		Vec3 hitPos = beam.finalLoc;

		if (color.getRed() != 0)
			fireColor(world, pos, state, hitPos, beam.finalLoc.subtract(beam.initLoc).normalize(), ConfigValues.RED_IOR, new Color(color.getRed(), 0, 0, (int) red), beam);
		if (color.getGreen() != 0)
			fireColor(world, pos, state, hitPos, beam.finalLoc.subtract(beam.initLoc).normalize(), ConfigValues.GREEN_IOR, new Color(0, color.getGreen(), 0, (int) green), beam);
		if (color.getBlue() != 0)
			fireColor(world, pos, state, hitPos, beam.finalLoc.subtract(beam.initLoc).normalize(), ConfigValues.BLUE_IOR, new Color(0, 0, color.getBlue(), (int) blue), beam);
		return true;
	}

	private void fireColor(Level world, BlockPos pos, BlockState state, Vec3 hitPos, Vec3 ref, double IORMod, Color color, Beam beam) {
		RayTraceResultData<Vec3> r = traceRefraction(state, world, pos, hitPos.subtract(ref), hitPos.add(ref));
		if (r != null && r.data != null) {
			Vec3 normal = r.data;
			ref = BlockLens.refracted(ConfigValues.AIR_IOR + IORMod, ConfigValues.GLASS_IOR + IORMod, ref, normal).normalize();
			hitPos = r.hitVec;

			for (int i = 0; i < 5; i++) {

				r = traceRefraction(state, world, pos, hitPos.add(ref), hitPos);
				// trace backward so we don't hit hitPos first

				if (r != null && r.data != null) {
					normal = r.data.scale(-1);
					Vec3 oldRef = ref;
					ref = BlockLens.refracted(ConfigValues.GLASS_IOR + IORMod, ConfigValues.AIR_IOR + IORMod, ref, normal).normalize();
					if (Double.isNaN(ref.x) || Double.isNaN(ref.y) || Double.isNaN(ref.z)) {
						ref = oldRef; // it'll bounce back on itself and cause a NaN vector, that means we should stop
						break;
					}
					BlockLens.showBeam(world, hitPos, r.hitVec, color);
					hitPos = r.hitVec;
				}
			}

			beam.createSimilarBeam(hitPos, ref, EffectTracker.getEffect(color)).spawn();
		}
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Player placer = context.getPlayer();
		Direction face = context.getClickedFace();
		// Against the side of a block the prism lies on its side (a vertical triangle) so vertical
		// beams split; the ridge runs perpendicular to that wall so beams into it split too.
		// Placing on the ground or a ceiling stands it up the ordinary way.
		if (face.getAxis().isHorizontal())
			return defaultBlockState().setValue(FACING,
					face.getAxis() == Direction.Axis.X ? Direction.UP : Direction.DOWN);
		Direction facing = placer != null ? placer.getDirection() : context.getHorizontalDirection();
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState rotate(@Nonnull BlockState state, Rotation rot) {
		return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState mirror(@Nonnull BlockState state, Mirror mirrorIn) {
		return state.rotate(mirrorIn.getRotation(state.getValue(FACING)));
	}

	@Nullable
	@Override
	public BlockHitResult collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {
		RayTraceResultData<Vec3> r = traceRefraction(blockState, worldIn, pos, startRaw, endRaw);
		return r == null ? null : r.toBlockHitResult();
	}

	public RayTraceResultData<Vec3> traceRefraction(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {

		Direction facing = blockState.getValue(FACING);
		Matrix4 matrixA = new Matrix4();
		Matrix4 matrixB = new Matrix4();
		switch (facing) {
			case EAST -> {
			}
			case NORTH -> {
				matrixA.rotate(Math.toRadians(270), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(270), new Vec3(0, 1, 0));
			}
			case SOUTH -> {
				matrixA.rotate(Math.toRadians(90), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(90), new Vec3(0, 1, 0));
			}
			case WEST -> {
				matrixA.rotate(Math.toRadians(180), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(180), new Vec3(0, 1, 0));
			}
			// Sideways: the model's vertical extrusion axis is rolled onto a horizontal axis
			// (matching the blockstate "x"/"y" rotations), putting the triangle in a vertical plane.
			case UP -> { // blockstate x:90 — ridge along Z, apex east
				matrixA.rotate(Math.toRadians(90), new Vec3(1, 0, 0));
				matrixB.rotate(Math.toRadians(90), new Vec3(-1, 0, 0));
			}
			case DOWN -> { // blockstate x:90,y:90 — ridge along X, apex south
				matrixA.rotate(Math.toRadians(90), new Vec3(1, 0, 0));
				matrixA.rotate(Math.toRadians(90), new Vec3(0, 1, 0));
				matrixB.rotate(Math.toRadians(90), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(90), new Vec3(-1, 0, 0));
			}
		}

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
				new Tri(b, C, c)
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

		return new RayTraceResultData<Vec3>(matrixB.apply(hit.subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5).add(origin), Direction.UP, pos).data(matrixB.apply(hitTri.normal()));
	}

	/**
	 * Refraction ray-hit result carrying an extra payload (the surface normal). No longer a
	 * {@code RayTraceResult} subclass (that type is gone); a plain holder is enough for the geometry.
	 */
	public static class RayTraceResultData<T> {

		public final Vec3 hitVec;
		public final Direction sideHit;
		public final BlockPos blockPos;
		public T data;

		public RayTraceResultData(Vec3 hitVecIn, Direction sideHitIn, BlockPos blockPosIn) {
			this.hitVec = hitVecIn;
			this.sideHit = sideHitIn;
			this.blockPos = blockPosIn;
		}

		public BlockHitResult toBlockHitResult() {
			return new BlockHitResult(hitVec, sideHit, blockPos, false);
		}

		public RayTraceResultData<T> data(T data) {
			this.data = data;
			return this;
		}
	}
}
