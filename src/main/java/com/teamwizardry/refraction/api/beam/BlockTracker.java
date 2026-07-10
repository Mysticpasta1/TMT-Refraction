package com.teamwizardry.refraction.api.beam;

import com.google.common.collect.HashMultimap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.HashSet;

/**
 * Tracks which block positions a beam passes through so per-block "beam" effects can run.
 *
 * <p>1.20.1 port: {@code AxisAlignedBB}->{@link AABB}, {@code Vec3d}->{@link Vec3},
 * {@code World}->{@link Level}, {@code BlockPos.getAllInBox}->{@link BlockPos#betweenClosed}
 * (whose cursor must be {@link BlockPos#immutable() copied} before storing), and
 * {@code new BlockPos(Vec3d)}->{@link BlockPos#containing(Vec3)}.</p>
 */
public class BlockTracker {
	public HashMultimap<BlockPos, Beam> locations;
	public WeakReference<Level> world;

	public BlockTracker(Level world) {
		this.world = new WeakReference<>(world);
		locations = HashMultimap.create();
	}

	public void addBeam(Beam beam) {
		HashSet<BlockPos> possible = new HashSet<>();
		Vec3 slope = beam.slope;
		Vec3 curPos = beam.initLoc;
		boolean finished = false;
		while (!finished) {
			Vec3 nextPos = curPos.add(slope);
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(curPos), BlockPos.containing(nextPos)))
				possible.add(pos.immutable());
			if (curPos.distanceTo(beam.finalLoc) <= curPos.distanceTo(nextPos))
				finished = true;
			curPos = nextPos;
		}

		Vec3 invSlope = new Vec3(1 / slope.x, 1 / slope.y, 1 / slope.z);

		for (BlockPos pos : possible) {
			if (collides(beam, pos, invSlope))
				locations.put(pos, beam);
		}

		locations.remove(BlockPos.containing(beam.initLoc), beam);
		if (beam.trace instanceof BlockHitResult blockHit)
			locations.remove(blockHit.getBlockPos(), beam);
	}

	private boolean collides(Beam beam, BlockPos pos, Vec3 invSlope) {
		boolean signX = invSlope.x < 0;
		boolean signY = invSlope.y < 0;
		boolean signZ = invSlope.z < 0;

		double txMin, txMax, tyMin, tyMax, tzMin, tzMax;
		AABB axis = new AABB(pos);

		txMin = ((signX ? axis.maxX : axis.minX) - beam.initLoc.x) * invSlope.x;
		txMax = ((signX ? axis.minX : axis.maxX) - beam.initLoc.x) * invSlope.x;
		tyMin = ((signY ? axis.maxY : axis.minY) - beam.initLoc.y) * invSlope.y;
		tyMax = ((signY ? axis.minY : axis.maxY) - beam.initLoc.y) * invSlope.y;
		tzMin = ((signZ ? axis.maxZ : axis.minZ) - beam.initLoc.z) * invSlope.z;
		tzMax = ((signZ ? axis.minZ : axis.maxZ) - beam.initLoc.z) * invSlope.z;

		if (txMin > txMax || tyMin > txMax)
			return false;
		if (tyMin > txMin)
			txMin = tyMin;
		if (tyMax < txMax)
			txMax = tyMax;
		if (txMin > tzMax || tzMin > txMax)
			return false;
		if (tzMin > txMin)
			txMin = tzMin;
		if (tzMax < txMax)
			txMax = tzMax;

		return true;
	}

	public void generateEffects() {
		Level level = world.get();
		if (level != null) {
			for (BlockPos pos : locations.keySet()) {
				for (Beam beam : locations.get(pos)) {
					EffectTracker.addEffect(level, Vec3.atLowerCornerOf(pos), beam.effect);
				}
			}
		}
		locations.clear();
	}
}
