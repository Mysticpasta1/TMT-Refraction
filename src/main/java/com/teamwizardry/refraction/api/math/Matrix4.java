package com.teamwizardry.refraction.api.math;

import net.minecraft.world.phys.Vec3;

/**
 * Minimal 4x4 transformation matrix, a drop-in replacement for
 * {@code com.teamwizardry.librarianlib.features.math.Matrix4} used by the beam optics.
 *
 * <p>Only the operations Refraction relied on are implemented: identity construction, in-place
 * {@link #rotate(double, Vec3)} about an arbitrary axis, and {@link #apply(Vec3)} to transform a
 * point. Mirrors LibrarianLib's semantics (post-multiply on the right, column-vector convention).</p>
 */
public class Matrix4 {

	// Row-major 4x4.
	private final double[] m = new double[16];

	public Matrix4() {
		setIdentity();
	}

	public void setIdentity() {
		for (int i = 0; i < 16; i++) m[i] = 0;
		m[0] = m[5] = m[10] = m[15] = 1;
	}

	private double get(int r, int c) {
		return m[r * 4 + c];
	}

	private void set(int r, int c, double v) {
		m[r * 4 + c] = v;
	}

	private void multiply(Matrix4 right) {
		double[] result = new double[16];
		for (int r = 0; r < 4; r++) {
			for (int c = 0; c < 4; c++) {
				double sum = 0;
				for (int k = 0; k < 4; k++) sum += get(r, k) * right.get(k, c);
				result[r * 4 + c] = sum;
			}
		}
		System.arraycopy(result, 0, m, 0, 16);
	}

	/**
	 * Post-multiplies this matrix by a rotation of {@code angle} radians about {@code axis}.
	 */
	public Matrix4 rotate(double angle, Vec3 axis) {
		Vec3 a = axis.normalize();
		double x = a.x, y = a.y, z = a.z;
		double c = Math.cos(angle);
		double s = Math.sin(angle);
		double t = 1 - c;

		Matrix4 rot = new Matrix4();
		rot.set(0, 0, t * x * x + c);
		rot.set(0, 1, t * x * y - s * z);
		rot.set(0, 2, t * x * z + s * y);
		rot.set(1, 0, t * x * y + s * z);
		rot.set(1, 1, t * y * y + c);
		rot.set(1, 2, t * y * z - s * x);
		rot.set(2, 0, t * x * z - s * y);
		rot.set(2, 1, t * y * z + s * x);
		rot.set(2, 2, t * z * z + c);

		multiply(rot);
		return this;
	}

	/**
	 * Transforms {@code point} by this matrix (w = 1, perspective divide ignored).
	 */
	public Vec3 apply(Vec3 point) {
		double x = get(0, 0) * point.x + get(0, 1) * point.y + get(0, 2) * point.z + get(0, 3);
		double y = get(1, 0) * point.x + get(1, 1) * point.y + get(1, 2) * point.z + get(1, 3);
		double z = get(2, 0) * point.x + get(2, 1) * point.y + get(2, 2) * point.z + get(2, 3);
		return new Vec3(x, y, z);
	}
}
