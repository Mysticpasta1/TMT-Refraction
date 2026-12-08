package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.ModModelLoaders;
import com.teamwizardry.refraction.common.tile.TileMirror;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RenderMirror implements BlockEntityRenderer<TileMirror, RenderMirror.State> {

	public static class State extends BlockEntityRenderState {
		public float rotX;
		public float rotY;
	}

	// Head pivot height, in blocks — matches the original 1.12 renderer (translate(0, 0.5, 0)).
	private static final float HEAD_PIVOT_Y = 0.5f;

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TileMirror blockEntity, State state, float partialTicks, Vec3 cameraPosition,
								   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
		state.rotX = sanitize(blockEntity.getRotX());
		state.rotY = sanitize(blockEntity.getRotY());
	}

	@Override
	public void submit(State state, PoseStack ps, SubmitNodeCollector collector, CameraRenderState camera) {
		BlockStateModelPart arms = ModModelLoaders.get(ModModelLoaders.MIRROR_ARMS_MODEL);
		BlockStateModelPart head = ModModelLoaders.get(ModModelLoaders.MIRROR_HEAD_MODEL);
		if (arms == null || head == null) return;

		ps.pushPose();
		ps.translate(0.5, 0, 0.5);
		// The whole mount pans around the vertical axis to face the incoming beam.
		ps.rotateDegrees(Axis.YP, state.rotY);
		RenderModelHelper.submitPart(ps, collector, arms, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),
				state.lightCoords, OverlayTexture.NO_OVERLAY, 1.0F);

		// The head tilts about the arm pivot.
		ps.translate(0, HEAD_PIVOT_Y, 0);
		ps.rotateDegrees(Axis.XP, state.rotX);
		RenderModelHelper.submitPart(ps, collector, head, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),
				state.lightCoords, OverlayTexture.NO_OVERLAY, 1.0F);
		ps.popPose();
	}

	@Override
	public AABB getRenderBoundingBox(TileMirror blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(256);
	}

	private static float sanitize(float angle) {
		return Float.isNaN(angle) ? 0f : angle;
	}
}
