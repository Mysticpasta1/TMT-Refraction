package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.api.raytrace.ILaserTrace;
import com.teamwizardry.refraction.api.raytrace.Tri;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; {@code Vec3d}->{@link Vec3}
 * ({@code crossProduct}/{@code dotProduct}/{@code lengthSquared}->{@code cross}/{@code dot}/{@code lengthSqr});
 * {@code getBoundingBox}->{@link #getShape}; {@code shouldSideBeRendered}->{@link #skipRendering}. The
 * beam FX ({@code PacketLaserFX}) send is deferred to the networking milestone (see {@link #showBeam}).</p>
 */
public class BlockLens extends Block implements ILaserTrace, ILightSink {

	private static final VoxelShape SHAPE = box(0, 0, 0, 16, 8, 16);

	public BlockLens(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(1F).sound(BlockSoundSets.GLASS).noOcclusion());
	}

	public static Vec3 refracted(double from, double to, Vec3 vec, Vec3 normal) {
		double ratio = from / to;
		double mag = normal.cross(vec).lengthSqr();

		Vec3 first = normal.scale(-1).cross(vec);
		first = normal.cross(first).scale(ratio);

		Vec3 second = normal.scale(Math.sqrt(1 - ratio * ratio * mag));

		return first.subtract(second);
	}

	public static void showBeam(Level world, Vec3 start, Vec3 end, Color color) {
		// Render the internal refraction/reflection segments (entry -> exit) so the beam visually
		// connects through the glass instead of appearing to jump to the exit face.
		if (world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
			com.teamwizardry.refraction.common.network.PacketHandler.sendToTrackingChunk(serverLevel,
					serverLevel.getChunkAt(BlockPos.containing(start)).getPos(),
					new com.teamwizardry.refraction.common.network.PacketLaserFX(start, end, color));
		}
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		BlockState state = world.getBlockState(pos);
		fireColor(world, pos, state, beam.finalLoc, beam.finalLoc.subtract(beam.initLoc).normalize(), ConfigValues.GLASS_IOR, beam);
		return true;
	}

	private void fireColor(Level world, BlockPos pos, BlockState state, Vec3 hitPos, Vec3 ref, double IORMod, Beam beam) {
		BlockPrism.RayTraceResultData<Vec3> r = traceRefraction(state, world, pos, hitPos.subtract(ref), hitPos.add(ref));
		if (r != null && r.data != null) {
			Vec3 normal = r.data;
			ref = refracted(ConfigValues.AIR_IOR + IORMod, ConfigValues.GLASS_IOR + IORMod, ref, normal).normalize();
			hitPos = r.hitVec;

			for (int i = 0; i < 5; i++) {

				r = traceRefraction(state, world, pos, hitPos.add(ref), hitPos);

				if (r != null && r.data != null) {
					normal = r.data.scale(-1);
					Vec3 oldRef = ref;
					ref = refracted(ConfigValues.GLASS_IOR + IORMod, ConfigValues.AIR_IOR + IORMod, ref, normal).normalize();
					if (Double.isNaN(ref.x) || Double.isNaN(ref.y) || Double.isNaN(ref.z)) {
						ref = oldRef;
						break;
					}
					showBeam(world, hitPos, r.hitVec, beam.getColor());
					hitPos = r.hitVec;
				}
			}

			beam.createSimilarBeam(hitPos, ref).spawn();
		}
	}

	@Nullable
	@Override
	public net.minecraft.world.phys.BlockHitResult collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {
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

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return SHAPE;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@SuppressWarnings("deprecation")
	@Override
	public boolean skipRendering(@Nonnull BlockState state, @Nonnull BlockState adjacentState, @Nonnull Direction side) {
		if (side.getAxis().isHorizontal() && adjacentState.getBlock() == this) return true;
		return super.skipRendering(state, adjacentState, side);
	}
}
