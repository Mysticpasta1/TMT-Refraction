package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.common.tile.TileAssemblyTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class RenderAssemblyTable implements BlockEntityRenderer<TileAssemblyTable> {
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox(TileAssemblyTable blockEntity) {
		return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos()).inflate(256);
	}


	@Override
	public void render(TileAssemblyTable te, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
		long time = te.getLevel().getGameTime();

		if (!te.output.getStackInSlot(0).isEmpty()) {
			poseStack.pushPose();
			poseStack.translate(0.5, 1.35, 0.5);
			poseStack.scale(0.5f, 0.5f, 0.5f);
			poseStack.mulPose(Axis.YP.rotationDegrees((float) time));
			Minecraft.getInstance().getItemRenderer().renderStatic(te.output.getStackInSlot(0), ItemDisplayContext.NONE, packedLight, packedOverlay, poseStack, buffer, te.getLevel(), 0);
			poseStack.popPose();
		}

		int items = 0;
		for (int i = 0; i < te.inventory.getSlots(); i++)
			if (te.inventory.getStackInSlot(i).isEmpty())
				break;
			else items++;

		float[] angles = new float[te.inventory.getSlots()];
		float anglePer = 360F / Math.max(1, items);
		float totalAngle = 0F;
		for (int i = 0; i < angles.length; i++)
			angles[i] = totalAngle += anglePer;

		for (int i = 0; i < te.inventory.getSlots(); i++) {
			poseStack.pushPose();
			poseStack.translate(0.5F, 0.575F, 0.5F);
			poseStack.mulPose(Axis.YP.rotationDegrees(angles[i] + (float) time));
			poseStack.translate(0.275F, -0.2F, 0.275F);
			poseStack.mulPose(Axis.YP.rotationDegrees(22.5F));
			poseStack.translate(0D, 0.0375 * Math.sin((time + i * 10) / 5D), 0F);
			poseStack.mulPose(Axis.XP.rotationDegrees(180F));
			poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
			ItemStack stack = te.inventory.getStackInSlot(i);
			if (!stack.isEmpty()) {
				Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND, packedLight, packedOverlay, poseStack, buffer, te.getLevel(), 0);
			}
			poseStack.popPose();
		}
	}
}
