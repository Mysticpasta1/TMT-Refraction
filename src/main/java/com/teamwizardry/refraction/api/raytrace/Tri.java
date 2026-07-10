package com.teamwizardry.refraction.api.raytrace;

import net.minecraft.world.phys.Vec3;

/**
 * Created by TheCodeWarrior
 *
 * <p>1.20.1: {@code Vec3d} -> {@link Vec3}; {@code dotProduct}/{@code crossProduct} -> {@code dot}/{@code cross}.</p>
 */
public class Tri {

	public Vec3 a, b, c;

	public Tri(Vec3 a, Vec3 b, Vec3 c) {
		this.a = a;
		this.b = b;
		this.c = c;
	}

	private static Vec3 intersectLineTriangle(Vec3 start, Vec3 end, Vec3 v1, Vec3 v2, Vec3 v3) {
		final double EPSILON = 1.0e-3;
		Vec3 dir = end.subtract(start).normalize();

		Vec3 edge1 = v2.subtract(v1);
		Vec3 edge2 = v3.subtract(v1);

		Vec3 pVec = dir.cross(edge2);

		double det = edge1.dot(pVec);
		if (det > -EPSILON && det < EPSILON)
			return null;
		double invDet = 1.0 / det;

		Vec3 tVec = start.subtract(v1);
		double u = tVec.dot(pVec) * invDet;
		if (u < 0 || u > 1)
			return null;

		Vec3 qVec = tVec.cross(edge1);
		double v = dir.dot(qVec) * invDet;
		if (v < 0 || u + v > 1)
			return null;

		double t = edge2.dot(qVec) * invDet;

		return start.add(dir.scale(t));
	}

	public Vec3 normal() {
		return (b.subtract(a)).cross(c.subtract(a));
	}

	public Vec3 trace(Vec3 start, Vec3 end) {
		return intersectLineTriangle(start, end, a, b, c);
	}
}
