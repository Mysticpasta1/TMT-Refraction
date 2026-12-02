package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

import java.util.Random;

public final class StarRenderHelper {
	public static void renderStar(PoseStack poseStack, int color, float xScale, float yScale, float zScale, long seed) {
		renderStar(poseStack, color, xScale, yScale, zScale, seed, 200);
	}

	public static void renderStar(PoseStack poseStack, int color, float xScale, float yScale, float zScale, long seed, int ticksPerCycle) {
		Tesselator tessellator = Tesselator.getInstance();

		long gameTime = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
		int ticks = (int) (gameTime % ticksPerCycle);
		if (ticks >= 100)
			ticks = 200 - ticks - 1;

		float f1 = (ticks + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) / 200F;
		float f2 = 0F;
		if (f1 > 0.7F)
			f2 = (f1 - 0.7F) / 0.2F;
		Random random = new Random(seed);

		// The outer star vertices are fully-transparent black; without additive blending (and with the
		// default opaque shader) they render as a solid black burst. Set up the position/color shader with
		// additive blend, depth-write off and culling off so the spikes fade to nothing instead.
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		RenderSystem.depthMask(false);
		RenderSystem.disableCull();

		poseStack.pushPose();
		poseStack.scale(xScale, yScale, zScale);
		Matrix4f matrix = poseStack.last().pose();

		for (int i = 0; i < (f1 + f1 * f1) / 2F * 90F + 30F; i++) {
			BufferBuilder buffer = tessellator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
			float f3 = random.nextFloat() * 20F + 5F + f2 * 10F;
			float f4 = random.nextFloat() * 2F + 1F + f2 * 2F;
			float r = ((color & 0xFF0000) >> 16) / 255F;
			float g = ((color & 0xFF00) >> 8) / 255F;
			float b = (color & 0xFF) / 255F;
			buffer.addVertex(matrix, 0, 0, 0).setColor(r, g, b, 1F - f2);
			buffer.addVertex(matrix, (float)(-0.866D * f4), f3, (float)(-0.5F * f4)).setColor(0, 0, 0, 0);
			buffer.addVertex(matrix, (float)(0.866D * f4), f3, (float)(-0.5F * f4)).setColor(0, 0, 0, 0);
			buffer.addVertex(matrix, 0, f3, (float)(1F * f4)).setColor(0, 0, 0, 0);
			buffer.addVertex(matrix, (float)(-0.866D * f4), f3, (float)(-0.5F * f4)).setColor(0, 0, 0, 0);
			com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(buffer.buildOrThrow());
		}

		poseStack.popPose();

		RenderSystem.disableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
	}
}
