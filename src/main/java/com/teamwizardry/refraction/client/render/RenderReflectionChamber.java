package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.common.tile.TileReflectionChamber;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

public class RenderReflectionChamber implements BlockEntityRenderer<TileReflectionChamber, BlockEntityRenderState> {

	@Override
	public BlockEntityRenderState createRenderState() {
		return new BlockEntityRenderState();
	}

	@Override
	public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
	}

	@Override
	public AABB getRenderBoundingBox(TileReflectionChamber blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(256);
	}
}
