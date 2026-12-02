package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.ModModelLoaders;
import com.teamwizardry.refraction.client.core.StarRenderHelper;
import com.teamwizardry.refraction.common.tile.TileDiscoBall;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.awt.*;

public class RenderDiscoBall implements BlockEntityRenderer<TileDiscoBall> {
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox(TileDiscoBall blockEntity) {
		return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos()).inflate(256);
	}


	@Override
	public void render(TileDiscoBall te, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
		Level level = te.getLevel();
		if (level == null) return;

		boolean powered = level.getBestNeighborSignal(te.getBlockPos()) > 0 || level.hasNeighborSignal(te.getBlockPos());

		Minecraft mc = Minecraft.getInstance();
		BakedModel model = mc.getModelManager().getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(ModModelLoaders.DISCO_BALL));
		ModelBlockRenderer renderer = mc.getBlockRenderer().getModelRenderer();
		BlockState state = te.getBlockState();
		VertexConsumer vc = buffer.getBuffer(Sheets.cutoutBlockSheet());

		poseStack.pushPose();
		// The ball only spins while redstone-powered; otherwise it renders static.
		if (powered) {
			// Same rate and axis the tile turns its beams at, so they stay stuck to the ball's surface.
			float angle = (level.getGameTime() + partialTicks) * TileDiscoBall.SPIN_DEGREES_PER_TICK % 360f;
			// Spin about the ball's vertical centre (model is centred on x=0.5, z=0.5).
			poseStack.translate(0.5, 0, 0.5);
			poseStack.mulPose(Axis.YP.rotationDegrees(angle));
			poseStack.translate(-0.5, 0, -0.5);
		}
		renderer.renderModel(poseStack.last(), vc, state, model, 1f, 1f, 1f, packedLight, packedOverlay);
		poseStack.popPose();

		if (powered && te.outputBeam != null) {
			Color color = te.outputBeam.getColor();
			poseStack.pushPose();
			poseStack.translate(0.5, 0.25, 0.5);
			StarRenderHelper.renderStar(poseStack, color.getRGB(), 0.5f, 0.5f, 0.5f, color.hashCode());
			StarRenderHelper.renderStar(poseStack, color.brighter().brighter().getRGB(), 0.2f, 0.2f, 0.2f, color.hashCode() + color.hashCode());
			poseStack.popPose();
		}
	}
}
