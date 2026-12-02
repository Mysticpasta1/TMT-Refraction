package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.ModModelLoaders;
import com.teamwizardry.refraction.common.tile.TileSplitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;

public class RenderSplitter implements BlockEntityRenderer<TileSplitter> {
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox(TileSplitter blockEntity) {
		return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos()).inflate(256);
	}


	// Head pivot height, in blocks — matches the original 1.12 renderer (translate(0, 0.5, 0)).
	private static final float HEAD_PIVOT_Y = 0.5f;

	@Override
	public void render(TileSplitter te, float partialTicks, PoseStack ps, MultiBufferSource buffer, int packedLight, int packedOverlay) {
		Minecraft mc = Minecraft.getInstance();
		BakedModel arms = mc.getModelManager().getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(ModModelLoaders.MIRROR_ARMS));
		BakedModel head = mc.getModelManager().getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(ModModelLoaders.SPLITTER_HEAD));
		ModelBlockRenderer renderer = mc.getBlockRenderer().getModelRenderer();
		BlockState state = te.getBlockState();
		VertexConsumer vc = buffer.getBuffer(Sheets.cutoutBlockSheet());

		float rotX = sanitize(te.getRotX());
		float rotY = sanitize(te.getRotY());

		ps.pushPose();
		ps.translate(0.5, 0, 0.5);
		ps.mulPose(Axis.YP.rotationDegrees(rotY));
		renderer.renderModel(ps.last(), vc, state, arms, 1f, 1f, 1f, packedLight, packedOverlay);

		ps.translate(0, HEAD_PIVOT_Y, 0);
		ps.mulPose(Axis.XP.rotationDegrees(rotX));
		renderer.renderModel(ps.last(), vc, state, head, 1f, 1f, 1f, packedLight, packedOverlay);
		ps.popPose();
	}

	private static float sanitize(float angle) {
		return Float.isNaN(angle) ? 0f : angle;
	}
}
