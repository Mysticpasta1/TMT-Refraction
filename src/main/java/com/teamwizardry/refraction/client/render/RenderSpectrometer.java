package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.client.core.RenderLaserUtil;
import com.teamwizardry.refraction.common.block.BlockSpectrometer;
import com.teamwizardry.refraction.common.tile.TileSpectrometer;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class RenderSpectrometer implements BlockEntityRenderer<TileSpectrometer, RenderSpectrometer.State> {

	private static final Identifier LOC = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/bar.png");
	private static final RenderType BAR_TYPE = RenderLaserUtil.texturedEffect(LOC, false);

	public static class State extends BlockEntityRenderState {
		public Direction facing = Direction.NORTH;
		public int color;
		public int alpha;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TileSpectrometer blockEntity, State state, float partialTicks, Vec3 cameraPosition,
								   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
		BlockState blockState = blockEntity.getBlockState();
		if (blockState.getBlock() != ModBlocks.SPECTROMETER.get()) return;
		state.facing = blockState.getValue(BlockSpectrometer.FACING);
		state.color = blockEntity.currentColor.getRGB();
		state.alpha = blockEntity.alpha;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		int red = ARGB.red(state.color);
		int green = ARGB.green(state.color);
		int blue = ARGB.blue(state.color);
		float a = state.alpha / 255.0F;

		poseStack.pushPose();
		poseStack.translate(0, 0, 0.5);

		switch (state.facing) {
			case SOUTH -> poseStack.translate(0, 0, 0.501);
			case NORTH -> {
				poseStack.rotateDegrees(Axis.YP, 180);
				poseStack.translate(-1, 0, 0.501);
			}
			case EAST -> {
				poseStack.rotateDegrees(Axis.YP, 90);
				poseStack.translate(-0.5, 0, 1.01);
			}
			default -> {
				poseStack.rotateDegrees(Axis.YP, 270);
				poseStack.translate(-0.5, 0, 0.01);
			}
		}
		poseStack.scale(6.0F / 16.0F, 6.0F / 16.0F, 0);
		poseStack.translate(5.25 / 16.0, 2.5 / 16.0, 0);

		poseStack.translate(0, 1.35, 0);
		submitBar(poseStack, collector, 0xFFFFFFFF, a);
		poseStack.translate(0, -1.35, 0);

		poseStack.translate(1, 1.35, 0);
		submitBar(poseStack, collector, ARGB.color(255, red, 0, 0), 1.0F);
		poseStack.translate(-1, -1.35, 0);

		submitBar(poseStack, collector, ARGB.color(255, 0, green, 0), 1.0F);

		poseStack.translate(1, 0, 0);
		submitBar(poseStack, collector, ARGB.color(255, 0, 0, blue), 1.0F);
		poseStack.translate(-1, 0, 0);

		poseStack.popPose();
	}

	private static void submitBar(PoseStack poseStack, SubmitNodeCollector collector, int color, float height) {
		if (height <= 0.001F) return;
		collector.submitCustomGeometry(poseStack, BAR_TYPE, (pose, buffer) -> {
			float r = ARGB.red(color) / 255F;
			float g = ARGB.green(color) / 255F;
			float b = ARGB.blue(color) / 255F;
			float a = ARGB.alpha(color) / 255F;
			buffer.addVertex(pose, 0, height, 0).setColor(r, g, b, a).setUv(0, 1).setLight(15728880);
			buffer.addVertex(pose, 1, height, 0).setColor(r, g, b, a).setUv(1, 1).setLight(15728880);
			buffer.addVertex(pose, 1, 0, 0).setColor(r, g, b, a).setUv(1, 0).setLight(15728880);
			buffer.addVertex(pose, 0, 0, 0).setColor(r, g, b, a).setUv(0, 0).setLight(15728880);
		});
	}

	/** Convenience retained for code that used the old private helper signature. */
	@SuppressWarnings("unused")
	private static void drawQuad(PoseStack.Pose pose, VertexConsumer buffer, float height, int color) {
		float r = ARGB.red(color) / 255F;
		float g = ARGB.green(color) / 255F;
		float b = ARGB.blue(color) / 255F;
		float a = ARGB.alpha(color) / 255F;
		buffer.addVertex(pose, 0, height, 0).setColor(r, g, b, a).setUv(0, 1).setLight(15728880);
		buffer.addVertex(pose, 1, height, 0).setColor(r, g, b, a).setUv(1, 1).setLight(15728880);
		buffer.addVertex(pose, 1, 0, 0).setColor(r, g, b, a).setUv(1, 0).setLight(15728880);
		buffer.addVertex(pose, 0, 0, 0).setColor(r, g, b, a).setUv(0, 0).setLight(15728880);
	}
}
