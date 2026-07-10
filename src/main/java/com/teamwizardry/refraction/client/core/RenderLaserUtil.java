package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;

public class RenderLaserUtil {

	private static final ResourceLocation textLaser = new ResourceLocation(Constants.MOD_ID, "textures/laser.png");
	private static final ResourceLocation textLaserFlat = new ResourceLocation(Constants.MOD_ID, "textures/laser_flat.png");

	private static boolean drawingLasers = false;

	public static ResourceLocation getLaserTexture() {
		return ConfigValues.USE_FLAT_BEAM_TEXTURE ? textLaserFlat : textLaser;
	}

	public static void startRenderingLasers() {
		drawingLasers = true;
		Tesselator tessellator = Tesselator.getInstance();
		BufferBuilder bb = tessellator.getBuilder();
		bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
	}

	public static void finishRenderingLasers() {
		drawingLasers = false;
		Tesselator.getInstance().end();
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
			pos(bb, matrix, start.add(off)).uv(uMin, vMin).color(r, g, b, a).endVertex();
			pos(bb, matrix, start.subtract(off)).uv(uMin, vMax).color(r, g, b, a).endVertex();
			pos(bb, matrix, end.subtract(off)).uv(uMax, vMax).color(r, g, b, a).endVertex();
			pos(bb, matrix, end.add(off)).uv(uMax, vMin).color(r, g, b, a).endVertex();
		}
	}

	private static VertexConsumer pos(BufferBuilder bb, Matrix4f matrix, Vec3 pos) {
		return bb.vertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z);
	}
}
