package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.common.tile.TileReflectionChamber;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

public class RenderReflectionChamber implements BlockEntityRenderer<TileReflectionChamber> {
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox(TileReflectionChamber blockEntity) {
		return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos()).inflate(256);
	}


	@Override
	public void render(TileReflectionChamber te, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
	}
}
