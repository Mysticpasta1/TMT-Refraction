package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.block.BlockSpectrometer;
import com.teamwizardry.refraction.common.tile.TileSpectrometer;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class RenderSpectrometer implements BlockEntityRenderer<TileSpectrometer> {

	private static final ResourceLocation LOC = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/bar.png");

	@Override
	public void render(TileSpectrometer te, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
		BlockState state = te.getBlockState();
		if (state.getBlock() != ModBlocks.SPECTROMETER.get())
			return;
		Direction value = state.getValue(BlockSpectrometer.FACING);

		double r = (te.currentColor.getRed() / 255.0);
		double g = (te.currentColor.getGreen() / 255.0);
		double b = (te.currentColor.getBlue() / 255.0);
		double a = (te.alpha / 255.0);

		poseStack.pushPose();

		// The 1.12 render bound textures/bar.png via texture.bind(); without the bind the manual
		// draws sample whatever texture was last used, so the bars never showed.
		RenderSystem.setShaderTexture(0, LOC);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.setShaderColor(1, 1, 1, 1f);
		poseStack.translate(0, 0, 0.5);

		switch (value) {
			case SOUTH -> poseStack.translate(0, 0, 0.501);
			case NORTH -> {
				poseStack.mulPose(Axis.YP.rotationDegrees(180));
				poseStack.translate(-1, 0, 0.501);
			}
			case EAST -> {
				poseStack.mulPose(Axis.YP.rotationDegrees(90));
				poseStack.translate(-0.5, 0, 1.01);
			}
			default -> {
				poseStack.mulPose(Axis.YP.rotationDegrees(270));
				poseStack.translate(-0.5, 0, 0.01);
			}
		}
		poseStack.scale(6.0F / 16.0F, 6.0F / 16.0F, 0);
		poseStack.translate(5.25 / 16.0, 2.5 / 16.0, 0);

		RenderSystem.setShaderColor(1, 1, 1, 1);
		poseStack.translate(0, 1.35, 0);
		drawBar(poseStack, partialTicks, 0, 0, 1, a);
		poseStack.translate(0, -1.35, 0);

		RenderSystem.setShaderColor(1, 0, 0, 1);
		poseStack.translate(1, 1.35, 0);
		drawBar(poseStack, partialTicks, 0, 0, 1, r);
		poseStack.translate(-1, -1.35, 0);

		RenderSystem.setShaderColor(0, 1, 0, 1);
		drawBar(poseStack, partialTicks, 0, 0, 1, g);

		RenderSystem.setShaderColor(0, 0, 1, 1);
		poseStack.translate(1, 0, 0);
		drawBar(poseStack, partialTicks, 0, 0, 1, b);
		poseStack.translate(-1, 0, 0);

		// setShaderColor is a persistent global uniform (unlike 1.12's GlStateManager.color); leaving
		// it blue tinted every laser/filter rendered after this block entity.
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.enableCull();
		RenderSystem.disableBlend();

		poseStack.popPose();
	}

	private void drawBar(PoseStack poseStack, float partialTicks, float x, float y, double width, double height) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);

		Matrix4f mat = poseStack.last().pose();
		Tesselator tessellator = Tesselator.getInstance();

		BufferBuilder bb = tessellator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		double minX = x;
		double minY = y;
		double maxX = minX + width;
		double maxY = minY + height;

		bb.addVertex(mat, (float) minX, (float) maxY, 0.0F).setUv(0, 1);
		bb.addVertex(mat, (float) maxX, (float) maxY, 0.0F).setUv(1, 1);
		bb.addVertex(mat, (float) maxX, (float) minY, 0.0F).setUv(1, 0);
		bb.addVertex(mat, (float) minX, (float) minY, 0.0F).setUv(0, 0);

		com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(bb.buildOrThrow());
	}
}
