package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.ModModelLoaders;
import com.teamwizardry.refraction.client.core.StarRenderHelper;
import com.teamwizardry.refraction.common.tile.TileDiscoBall;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

public class RenderDiscoBall implements BlockEntityRenderer<TileDiscoBall, RenderDiscoBall.State> {

	public static class State extends BlockEntityRenderState {
		public boolean powered;
		public float angle;
		public int color;
		public int brightColor;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TileDiscoBall blockEntity, State state, float partialTicks, Vec3 cameraPosition,
								   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
		Level level = blockEntity.getLevel();
		if (level == null) return;
		state.powered = level.getBestNeighborSignal(blockEntity.getBlockPos()) > 0
				|| level.hasNeighborSignal(blockEntity.getBlockPos());
		if (state.powered) {
			// Same rate and axis the tile turns its beams at, so they stay stuck to the ball's surface.
			state.angle = (level.getGameTime() + partialTicks) * TileDiscoBall.SPIN_DEGREES_PER_TICK % 360f;
			if (blockEntity.outputBeam != null) {
				Color color = blockEntity.outputBeam.getColor();
				state.color = color.getRGB();
				state.brightColor = color.brighter().brighter().getRGB();
			}
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		BlockStateModelPart model = ModModelLoaders.get(ModModelLoaders.DISCO_BALL_MODEL);
		if (model == null) return;

		poseStack.pushPose();
		// The ball only spins while redstone-powered; otherwise it renders static.
		if (state.powered) {
			// Spin about the ball's vertical centre (model is centred on x=0.5, z=0.5).
			poseStack.translate(0.5, 0, 0.5);
			poseStack.rotateDegrees(Axis.YP, state.angle);
			poseStack.translate(-0.5, 0, -0.5);
		}
		RenderModelHelper.submitPart(poseStack, collector, model, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),
				state.lightCoords, OverlayTexture.NO_OVERLAY, 1.0F);
		poseStack.popPose();

		if (state.powered && state.color != 0) {
			poseStack.pushPose();
			poseStack.translate(0.5, 0.25, 0.5);
			StarRenderHelper.renderStar(poseStack, collector, state.color, 0.5f, 0.5f, 0.5f, state.color);
			StarRenderHelper.renderStar(poseStack, collector, state.brightColor, 0.2f, 0.2f, 0.2f,
					state.color + state.color);
			poseStack.popPose();
		}
	}

	@Override
	public AABB getRenderBoundingBox(TileDiscoBall blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(256);
	}
}
