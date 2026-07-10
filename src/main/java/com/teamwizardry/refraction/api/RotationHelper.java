package com.teamwizardry.refraction.api;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Vector helpers for beam optics.
 *
 * <p>1.20.1: {@code Vec3d}->{@link Vec3}, {@code dotProduct}/{@code crossProduct}->{@code dot}/{@code cross},
 * {@code Vec3d.ZERO}->{@link Vec3#ZERO}.</p>
 */
public final class RotationHelper {

	private RotationHelper() {
	}

	public static Vec3 toVec3d(float pitch, float yaw) {
		double sinPitch = Math.sin(pitch);
		double cosPitch = Math.cos(pitch);
		double sinYaw = Math.sin(yaw);
		double cosYaw = Math.cos(yaw);
		return new Vec3(cosPitch * cosYaw, sinPitch, cosPitch * sinYaw);
	}

	public static Vec3 toSpherical(Vec3 vec) {
		double x = vec.x;
		double y = vec.y;
		double z = vec.z;
		double radius = Math.sqrt(x * x + y * y + z * z);
		double theta = Math.atan2(z, x);
		double phi = Math.atan2(Math.sqrt(x * x + z * z), y);
		return new Vec3(radius, theta, phi);
	}

	/**
	 * Averages several cartesian vectors into one going in the average direction.
	 */
	public static Vec3 averageDirection(List<Vec3> vectors) {
		if (vectors == null) return Vec3.ZERO;
		if (vectors.isEmpty()) return Vec3.ZERO;
		double x = 0;
		double y = 0;
		double z = 0;

		for (Vec3 vec : vectors) {
			if (vec == null) continue;
			vec.normalize();
			x += vec.x;
			y += vec.y;
			z += vec.z;
		}

		return new Vec3(x, y, z);
	}

	public static Vec3 reflectLine(Vec3 vector, Vec3 line) {
		line = line.normalize();
		return vector.scale(-1).add(line.scale(2 * vector.dot(line)));
	}

	public static Vec3 reflectPlane(Vec3 vector, Vec3 normal) {
		normal = normal.normalize();
		return vector.subtract(normal.scale(vector.dot(normal) * 2));
	}

	public static Vec3 rotateAroundVector(Vec3 vector, Vec3 axis, float angle) {
		double cos = Math.cos(angle * Math.PI / 180);
		double sin = Math.sin(angle * Math.PI / 180);
		Vec3 cross = vector.cross(axis);
		return vector.scale(cos).add(cross.scale(sin)).add(axis.scale(axis.dot(vector)).scale(1 - cos));
	}
}
