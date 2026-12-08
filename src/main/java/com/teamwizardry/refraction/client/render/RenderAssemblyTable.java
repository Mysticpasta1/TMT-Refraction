package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.common.tile.TileAssemblyTable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class RenderAssemblyTable implements BlockEntityRenderer<TileAssemblyTable, RenderAssemblyTable.State> {

	private static final int SLOTS = 54;

	private final ItemModelResolver itemModelResolver;

	public RenderAssemblyTable(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		public final ItemStackRenderState output = new ItemStackRenderState();
		public final List<ItemStackRenderState> items = new ArrayList<>(SLOTS);
		public int itemCount;
		public long time;

		public State() {
			for (int i = 0; i < SLOTS; i++) items.add(new ItemStackRenderState());
		}
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TileAssemblyTable te, State state, float partialTicks, Vec3 cameraPosition,
								   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(te, state, partialTicks, cameraPosition, breakProgress);
		state.time = te.getLevel() != null ? te.getLevel().getGameTime() : 0L;

		ItemStack output = te.output.getStackInSlot(0);
		this.itemModelResolver.updateForTopItem(state.output, output, ItemDisplayContext.NONE,
				te.getLevel(), null, 0);

		int items = 0;
		for (int i = 0; i < te.inventory.getSlots() && i < SLOTS; i++) {
			ItemStack stack = te.inventory.getStackInSlot(i);
			if (stack.isEmpty()) break;
			items++;
			this.itemModelResolver.updateForTopItem(state.items.get(i), stack, ItemDisplayContext.GROUND,
					te.getLevel(), null, i);
		}
		state.itemCount = items;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		float time = state.time;

		if (!state.output.isEmpty()) {
			poseStack.pushPose();
			poseStack.translate(0.5, 1.35, 0.5);
			poseStack.scale(0.5f, 0.5f, 0.5f);
			poseStack.rotateDegrees(Axis.YP, time);
			state.output.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}

		float anglePer = 360F / Math.max(1, state.itemCount);
		float totalAngle = 0F;
		for (int i = 0; i < state.itemCount; i++) {
			totalAngle += anglePer;
			ItemStackRenderState item = state.items.get(i);
			if (item.isEmpty()) continue;

			poseStack.pushPose();
			poseStack.translate(0.5F, 0.575F, 0.5F);
			poseStack.rotateDegrees(Axis.YP, totalAngle + time);
			poseStack.translate(0.275F, -0.2F, 0.275F);
			poseStack.rotateDegrees(Axis.YP, 22.5F);
			poseStack.translate(0D, 0.0375 * Math.sin((time + i * 10) / 5D), 0F);
			poseStack.rotateDegrees(Axis.XP, 180F);
			poseStack.rotateDegrees(Axis.ZP, 180F);
			item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
	}

	@Override
	public AABB getRenderBoundingBox(TileAssemblyTable blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(256);
	}
}
