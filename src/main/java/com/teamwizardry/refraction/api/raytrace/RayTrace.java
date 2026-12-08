package com.teamwizardry.refraction.api.raytrace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Copied from Wizardry.
 *
 * <p>1.20.1 port: {@code World}->{@link Level}, {@code Vec3d}->{@link Vec3}, {@code EnumFacing}->
 * {@link Direction}, {@code MathHelper}->{@link Mth}, and the result type is now {@link HitResult}
 * ({@link BlockHitResult}/{@link EntityHitResult}). {@code Material}/{@code canCollideCheck} are gone
 * — collidability is derived from the block's {@link VoxelShape}. {@code AABB.calculateIntercept} and
 * {@code IBlockState.collisionRayTrace} both become {@code clip(...)}.</p>
 */
public class RayTrace {

	private final Level world;
	private final Vec3 slope;
	private final Vec3 origin;
	private final double range;

	private boolean returnLastUncollidableBlock = true;
	private boolean skipEntities = false;
	private boolean ignoreBlocksWithoutBoundingBoxes = false;
	private Predicate<Entity> predicate;
	private Predicate<Block> predicateBlock;
	private final HashSet<BlockPos> skipBlockList = new HashSet<>();

	public RayTrace(@Nonnull Level world, @Nonnull Vec3 slope, @Nonnull Vec3 origin, double range) {
		this.world = world;
		this.slope = slope;
		this.origin = origin;
		this.range = range;
	}

	public RayTrace addBlockToSkip(@Nonnull BlockPos pos) {
		skipBlockList.add(pos);
		return this;
	}

	public RayTrace setEntityFilter(Predicate<Entity> predicate) {
		this.predicate = predicate;
		return this;
	}

	public RayTrace setBlockFilter(Predicate<Block> predicate) {
		this.predicateBlock = predicate;
		return this;
	}

	public RayTrace setReturnLastUncollidableBlock(boolean returnLastUncollidableBlock) {
		this.returnLastUncollidableBlock = returnLastUncollidableBlock;
		return this;
	}

	public RayTrace setIgnoreBlocksWithoutBoundingBoxes(boolean ignoreBlocksWithoutBoundingBoxes) {
		this.ignoreBlocksWithoutBoundingBoxes = ignoreBlocksWithoutBoundingBoxes;
		return this;
	}

	public RayTrace setSkipEntities(boolean skipEntities) {
		this.skipEntities = skipEntities;
		return this;
	}

	private boolean isOrigin(BlockPos pos) {
		// The original compared BlockPos.containing(origin) by reference identity, which is always false
		// (a fresh BlockPos is never == the traversal's pos). That allocated a BlockPos every step of
		// every trace to compute a constant. Return the same constant without the allocation.
		return false;
	}

	/**
	 * Precisely traces entities and blocks (including misses) without snapping to a grid.
	 *
	 * @return the closest {@link HitResult}.
	 */
	@Nonnull
	public HitResult trace() {
		Vec3 lookVec = origin.add(slope.scale(range));

		HitResult entityResult = null;
		HitResult blockResult;

		if (!skipEntities) {
			Entity targetEntity = null;
			Vec3 entityHitVec = null;
			AABB bb = new AABB(origin.x, origin.y, origin.z, lookVec.x, lookVec.y, lookVec.z);
			List<Entity> list = world.getEntitiesOfClass(Entity.class, bb.inflate(range, range, range), input -> {
				if (predicate == null) return true;
				else return predicate.test(input);
			});
			double closest = 0.0D;

			for (Entity entity : list) {
				if (entity == null) continue;

				AABB entityBox = entity.getBoundingBox();
				Optional<Vec3> traceTmp = entityBox.clip(lookVec, origin);

				if (traceTmp.isPresent()) {
					double tmp = origin.distanceTo(traceTmp.get());

					if (tmp < closest || closest == 0.0D) {
						targetEntity = entity;
						entityHitVec = traceTmp.get();
						closest = tmp;
					}
				}
			}

			if (targetEntity != null) entityResult = new EntityHitResult(targetEntity, entityHitVec);
		}

		blockResult = traceBlock(origin, lookVec);
		if (blockResult == null)
			blockResult = new BlockHitResult(
					lookVec,
					Direction.getApproximateNearest((float) lookVec.x, (float) lookVec.y, (float) lookVec.z),
					BlockPos.containing(lookVec),
					false);

		return (entityResult != null && origin.distanceTo(entityResult.getLocation()) < origin.distanceTo(blockResult.getLocation())) ? entityResult : blockResult;
	}

	private HitResult traceBlock(@Nonnull Vec3 start, @Nonnull Vec3 end) {
		HitResult raytraceresult2 = null;

		int i = Mth.floor(end.x);
		int j = Mth.floor(end.y);
		int k = Mth.floor(end.z);
		int l = Mth.floor(start.x);
		int i1 = Mth.floor(start.y);
		int j1 = Mth.floor(start.z);

		int k1 = 200;

		while (k1-- >= 0) {
			if (l == i && i1 == j && j1 == k) {
				return returnLastUncollidableBlock ? raytraceresult2 : null;
			}

			boolean flag2 = true;
			boolean flag = true;
			boolean flag1 = true;
			double d0 = 999.0D;
			double d1 = 999.0D;
			double d2 = 999.0D;

			if (i > l) {
				d0 = (double) l + 1.0D;
			} else if (i < l) {
				d0 = (double) l + 0.0D;
			} else {
				flag2 = false;
			}

			if (j > i1) {
				d1 = (double) i1 + 1.0D;
			} else if (j < i1) {
				d1 = (double) i1 + 0.0D;
			} else {
				flag = false;
			}

			if (k > j1) {
				d2 = (double) j1 + 1.0D;
			} else if (k < j1) {
				d2 = (double) j1 + 0.0D;
			} else {
				flag1 = false;
			}

			double d3 = 999.0D;
			double d4 = 999.0D;
			double d5 = 999.0D;
			double d6 = end.x - start.x;
			double d7 = end.y - start.y;
			double d8 = end.z - start.z;

			if (flag2) {
				d3 = (d0 - start.x) / d6;
			}

			if (flag) {
				d4 = (d1 - start.y) / d7;
			}

			if (flag1) {
				d5 = (d2 - start.z) / d8;
			}

			if (d3 == -0.0D) {
				d3 = -1.0E-4D;
			}

			if (d4 == -0.0D) {
				d4 = -1.0E-4D;
			}

			if (d5 == -0.0D) {
				d5 = -1.0E-4D;
			}

			Direction enumfacing;

			if (d3 < d4 && d3 < d5) {
				enumfacing = i > l ? Direction.WEST : Direction.EAST;
				start = new Vec3(d0, start.y + d7 * d3, start.z + d8 * d3);
			} else if (d4 < d5) {
				enumfacing = j > i1 ? Direction.DOWN : Direction.UP;
				start = new Vec3(start.x + d6 * d4, d1, start.z + d8 * d4);
			} else {
				enumfacing = k > j1 ? Direction.NORTH : Direction.SOUTH;
				start = new Vec3(start.x + d6 * d5, start.y + d7 * d5, d2);
			}

			l = Mth.floor(start.x) - (enumfacing == Direction.EAST ? 1 : 0);
			i1 = Mth.floor(start.y) - (enumfacing == Direction.UP ? 1 : 0);
			j1 = Mth.floor(start.z) - (enumfacing == Direction.SOUTH ? 1 : 0);

			BlockPos targetPos = new BlockPos(l, i1, j1);
			if (!world.isLoaded(targetPos)) {
				return returnLastUncollidableBlock ? raytraceresult2 : null;
			}
			BlockState targetState = world.getBlockState(targetPos);
			Block targetBlock = targetState.getBlock();

			if (!isOrigin(targetPos)) {
				VoxelShape shape = targetState.getCollisionShape(world, targetPos);
				boolean collidable = targetBlock instanceof ILaserTrace || !shape.isEmpty();
				if (!ignoreBlocksWithoutBoundingBoxes || collidable) {
					if (collidable) {
						BlockHitResult raytraceresult = targetBlock instanceof ILaserTrace
								? ((ILaserTrace) targetBlock).collisionRayTraceLaser(targetState, world, targetPos, start, end)
								: shape.clip(start, end, targetPos);

						if (raytraceresult != null) {
							return raytraceresult;
						}
					} else {
						raytraceresult2 = BlockHitResult.miss(start, enumfacing, targetPos);
					}
				}
			}
		}

		return returnLastUncollidableBlock ? raytraceresult2 : null;
	}
}
