package com.teamwizardry.refraction.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Created by Saad on 9/9/2016.
 *
 * <p>1.20.1: {@code World}->{@link Level}, {@code EnumFacing}->{@link Direction}, {@code Vec3d}->{@link Vec3}.
 * The old fixed 0..255 world height is now queried from the level; {@code getMaterial().isLiquid()} is
 * replaced by {@code BlockState#liquid()}.</p>
 */
public final class PosUtils {

	private PosUtils() {
	}

	public static BlockPos getHighestBlock(Level world, BlockPos pos) {
		BlockPos.MutableBlockPos highest = new BlockPos.MutableBlockPos(pos.getX(), world.getMaxBuildHeight() - 1, pos.getZ());
		BlockState stateHighest = world.getBlockState(highest);
		while (world.isEmptyBlock(highest) || stateHighest.liquid()) {
			if (highest.getY() <= world.getMinBuildHeight()) {
				break;
			}
			highest.move(Direction.DOWN);
			stateHighest = world.getBlockState(highest);
		}

		return highest.immutable();
	}

	@Nullable
	public static Direction getFacing(Vec3 p1, Vec3 p2) {
		Vec3 sub = p2.subtract(p1);
		if (sub.y == 0 && sub.x == 0 && sub.z > 0) return Direction.SOUTH;
		else if (sub.y == 0 && sub.x == 0 && sub.z < 0) return Direction.NORTH;
		else if (sub.y == 0 && sub.x > 0 && sub.z == 0) return Direction.EAST;
		else if (sub.y == 0 && sub.x < 0 && sub.z == 0) return Direction.WEST;
		else if (sub.y > 0 && sub.x == 0 && sub.z == 0) return Direction.UP;
		else if (sub.y < 0 && sub.x == 0 && sub.z == 0) return Direction.DOWN;
		return null;
	}

	public static Vec3 getVecFromFacing(Direction facing) {
		switch (facing) {
			case NORTH:
				return new Vec3(0, 0, -1);
			case SOUTH:
				return new Vec3(0, 0, 1);
			case EAST:
				return new Vec3(1, 0, 0);
			case WEST:
				return new Vec3(-1, 0, 0);
			case UP:
				return new Vec3(0, 1, 0);
			default:
				return new Vec3(0, -1, 0);
		}
	}

	public static Vec3 getSideCenter(BlockPos pos, Direction facing) {
		switch (facing) {
			case UP:
				return new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
			case DOWN:
				return new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			case NORTH:
				return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ());
			case SOUTH:
				return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 1);
			case EAST:
				return new Vec3(pos.getX() + 1, pos.getY() + 0.5, pos.getZ() + 0.5);
			case WEST:
				return new Vec3(pos.getX(), pos.getY() + 0.5, pos.getZ() + 0.5);
		}
		return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
	}

	public static int getDistance(Vec3 initLoc, Vec3 slope, BlockPos pos) {
		double slopeX = slope.x < 0 ? -slope.x : slope.x;
		double slopeY = slope.y < 0 ? -slope.y : slope.y;
		double slopeZ = slope.z < 0 ? -slope.z : slope.z;
		if (slopeX > slopeY) {
			if (slopeX > slopeZ) {
				double x = pos.getX() - initLoc.x;
				int dist = (int) (x * slope.x);
				return dist < 0 ? -dist : dist;
			}
			double z = pos.getZ() - initLoc.z;
			int dist = (int) (z * slope.z);
			return dist < 0 ? -dist : dist;
		}
		if (slopeY > slopeZ) {
			double y = pos.getY() - initLoc.y;
			int dist = (int) (y * slope.y);
			return dist < 0 ? -dist : dist;
		}
		double z = pos.getZ() - initLoc.z;
		int dist = (int) (z * slope.z);
		return dist < 0 ? -dist : dist;
	}
}
