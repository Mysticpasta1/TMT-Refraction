package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.Color;

public class RenderLaserUtil {

	private static final ResourceLocation textLaser = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/laser.png");
	private static final ResourceLocation textLaserFlat = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/laser_flat.png");

	public static ResourceLocation getLaserTexture() {
		return ConfigValues.USE_FLAT_BEAM_TEXTURE ? textLaserFlat : textLaser;
	}

	public static void renderLaser(Color color, Vec3 start, Vec3 end, Matrix4f matrix, BufferBuilder bb) {
		int alpha = Math.max(50, color.getAlpha());
		int addColorMin = 30 * alpha / 255;
		color = new Color(Math.max(addColorMin, color.getRed()), Math.max(addColorMin, color.getGreen()), Math.max(addColorMin, color.getBlue()), alpha);

		int r = color.getRed(), g = color.getGreen(), b = color.getBlue(), a = Math.max(128, color.getAlpha());

		// Thickness scales with alpha; three perpendicular quads give the beam volume.
		double t = (0.25 * color.getAlpha() / 255D) / 2.0;
		Vec3 d = new Vec3(0, t, 0);
		Vec3 d2 = new Vec3(t, 0, 0);
		Vec3 d3 = new Vec3(0, 0, t);

		float uMin = 0, uMax = 1, vMin = 0, vMax = 1;

		for (Vec3 off : new Vec3[]{d, d2, d3}) {
			bb.addVertex(matrix, (float) start.add(off).x, (float) start.add(off).y, (float) start.add(off).z).setUv(uMin, vMin).setColor(r, g, b, a);
			bb.addVertex(matrix, (float) start.subtract(off).x, (float) start.subtract(off).y, (float) start.subtract(off).z).setUv(uMin, vMax).setColor(r, g, b, a);
			bb.addVertex(matrix, (float) end.subtract(off).x, (float) end.subtract(off).y, (float) end.subtract(off).z).setUv(uMax, vMax).setColor(r, g, b, a);
			bb.addVertex(matrix, (float) end.add(off).x, (float) end.add(off).y, (float) end.add(off).z).setUv(uMax, vMin).setColor(r, g, b, a);
		}
	}
}
