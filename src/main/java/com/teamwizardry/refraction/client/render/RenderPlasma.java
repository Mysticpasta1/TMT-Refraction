package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.client.core.RenderLaserUtil;
import com.teamwizardry.refraction.common.entity.EntityPlasma;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;

import static com.teamwizardry.refraction.common.entity.EntityPlasma.DATA_COLOR;

/**
 * Renders the photon-cannon plasma bolt as an additive, camera-facing glow quad.
 */
public class RenderPlasma extends EntityRenderer<EntityPlasma, RenderPlasma.State> {

	private static final Identifier GLOW = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/particle/glow.png");
	private static final RenderType GLOW_TYPE = RenderLaserUtil.texturedEffect(GLOW, true);

	public static class State extends EntityRenderState {
		public int color;
	}

	public RenderPlasma(EntityRendererProvider.Context ctx) {
		super(ctx);
		this.shadowRadius = 0.0F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(@Nonnull EntityPlasma entity, @Nonnull State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.color = entity.getEntityData().get(DATA_COLOR);
	}

	@Override
	public void submit(@Nonnull State state, @Nonnull PoseStack poseStack, @Nonnull SubmitNodeCollector collector,
					   @Nonnull CameraRenderState camera) {
		poseStack.pushPose();
		// Billboard: face the quad at the camera.
		poseStack.rotate(camera.orientation);
		final int color = state.color;
		collector.submitCustomGeometry(poseStack, GLOW_TYPE, (pose, buffer) ->
				RenderLaserUtil.renderQuad(pose, buffer, 0.35F, color, 15728880));
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
