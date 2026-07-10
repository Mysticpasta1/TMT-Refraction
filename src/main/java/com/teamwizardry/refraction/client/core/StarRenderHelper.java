package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

import java.util.Random;

public final class StarRenderHelper {
	public static void renderStar(PoseStack poseStack, int color, float xScale, float yScale, float zScale, long seed) {
		renderStar(poseStack, color, xScale, yScale, zScale, seed, 200);
	}

	public static void renderStar(PoseStack poseStack, int color, float xScale, float yScale, float zScale, long seed, int ticksPerCycle) {
		Tesselator tessellator = Tesselator.getInstance();
		Matrix4f matrix = poseStack.last().pose();

		long gameTime = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
		int ticks = (int) (gameTime % ticksPerCycle);
		if (ticks >= 100)
			ticks = 200 - ticks - 1;

		float f1 = (ticks + Minecraft.getInstance().getFrameTime()) / 200F;
		float f2 = 0F;
		if (f1 > 0.7F)
			f2 = (f1 - 0.7F) / 0.2F;
		Random random = new Random(seed);

		for (int i = 0; i < (f1 + f1 * f1) / 2F * 90F + 30F; i++) {
			BufferBuilder buffer = tessellator.getBuilder();
			buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
			float f3 = random.nextFloat() * 20F + 5F + f2 * 10F;
			float f4 = random.nextFloat() * 2F + 1F + f2 * 2F;
			float r = ((color & 0xFF0000) >> 16) / 255F;
			float g = ((color & 0xFF00) >> 8) / 255F;
			float b = (color & 0xFF) / 255F;
			buffer.vertex(matrix, 0, 0, 0).color(r, g, b, 1F - f2).endVertex();
			buffer.vertex(matrix, (float)(-0.866D * f4), f3, (float)(-0.5F * f4)).color(0, 0, 0, 0).endVertex();
			buffer.vertex(matrix, (float)(0.866D * f4), f3, (float)(-0.5F * f4)).color(0, 0, 0, 0).endVertex();
			buffer.vertex(matrix, 0, f3, (float)(1F * f4)).color(0, 0, 0, 0).endVertex();
			buffer.vertex(matrix, (float)(-0.866D * f4), f3, (float)(-0.5F * f4)).color(0, 0, 0, 0).endVertex();
			tessellator.end();
		}
	}
}
