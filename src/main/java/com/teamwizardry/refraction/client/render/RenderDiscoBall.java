package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.client.core.StarRenderHelper;
import com.teamwizardry.refraction.common.tile.TileDiscoBall;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

import java.awt.*;

public class RenderDiscoBall implements BlockEntityRenderer<TileDiscoBall> {

	@Override
	public void render(TileDiscoBall te, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
		if ((te.getLevel().getBestNeighborSignal(te.getBlockPos()) > 0 || te.getLevel().hasNeighborSignal(te.getBlockPos())) && te.outputBeam != null) {
			Color color = te.outputBeam.getColor();
			poseStack.pushPose();
			poseStack.translate(0.5, 0.25, 0.5);
			StarRenderHelper.renderStar(poseStack, color.getRGB(), 0.5f, 0.5f, 0.5f, color.hashCode());
			StarRenderHelper.renderStar(poseStack, color.brighter().brighter().getRGB(), 0.2f, 0.2f, 0.2f, color.hashCode() + color.hashCode());
			poseStack.popPose();
		}
	}
}
