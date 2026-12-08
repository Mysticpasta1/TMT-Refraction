package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;

import java.util.Random;

/**
 * Draws the little procedural burst the disco ball emits.
 *
 * <p>26.4 no longer has an immediate-mode tesselator, so the burst is submitted as triangle-list
 * custom geometry through the additive visual-effect render type.</p>
 */
public final class StarRenderHelper {
	public static void renderStar(PoseStack poseStack, SubmitNodeCollector collector, int color,
								  float xScale, float yScale, float zScale, long seed) {
		renderStar(poseStack, collector, color, xScale, yScale, zScale, seed, 200);
	}

	public static void renderStar(PoseStack poseStack, SubmitNodeCollector collector, int color,
								  float xScale, float yScale, float zScale, long seed, int ticksPerCycle) {
		long gameTime = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
		int ticks = (int) (gameTime % ticksPerCycle);
		if (ticks >= 100)
			ticks = 200 - ticks - 1;

		float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float f1 = (ticks + partialTick) / 200F;
		float f2 = 0F;
		if (f1 > 0.7F)
			f2 = (f1 - 0.7F) / 0.2F;
		Random random = new Random(seed);

		int starCount = (int) ((f1 + f1 * f1) / 2F * 90F + 30F);
		float r = ARGB.red(color) / 255F;
		float g = ARGB.green(color) / 255F;
		float b = ARGB.blue(color) / 255F;

		poseStack.pushPose();
		poseStack.scale(xScale, yScale, zScale);
		float fade = 1F - f2;
		final float glow = f2;

		collector.submitCustomGeometry(poseStack, RenderTypes.dragonRays(), (pose, buffer) -> {
			for (int i = 0; i < starCount; i++) {
				float f3 = random.nextFloat() * 20F + 5F + glow * 10F;
				float f4 = random.nextFloat() * 2F + 1F + glow * 2F;
				// Original fan: centre, then four outer vertices. A triangle list needs each
				// adjacent pair of outer vertices.
				addTriangle(pose, buffer, r, g, b, fade, f3, f4, 0, 1);
				addTriangle(pose, buffer, r, g, b, fade, f3, f4, 1, 2);
				addTriangle(pose, buffer, r, g, b, fade, f3, f4, 2, 3);
			}
		});
		poseStack.popPose();
	}

	private static void addTriangle(PoseStack.Pose pose, VertexConsumer buffer, float r, float g, float b, float fade,
									float f3, float f4, int outerA, int outerB) {
		float[] x = {0F, (float) (-0.866D * f4), (float) (0.866D * f4), 0F};
		float[] z = {0F, (float) (-0.5F * f4), (float) (-0.5F * f4), (float) (1F * f4)};

		buffer.addVertex(pose, 0, 0, 0).setColor(r, g, b, fade);
		buffer.addVertex(pose, x[outerA], f3, z[outerA]).setColor(0, 0, 0, 0);
		buffer.addVertex(pose, x[outerB], f3, z[outerB]).setColor(0, 0, 0, 0);
	}
}
