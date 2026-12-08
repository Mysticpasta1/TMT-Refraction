package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.client.core.RenderLaserUtil;
import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;

public class RenderLaserPoint extends EntityRenderer<EntityLaserPointer, RenderLaserPoint.State> {

	private static final Identifier LOC = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/laser_dot.png");
	private static final RenderType DOT_TYPE = RenderLaserUtil.texturedEffect(LOC, false);
	private static final int LIGHT = 15728880;

	public static class State extends EntityRenderState {
		public byte axisHit;
	}

	public RenderLaserPoint(EntityRendererProvider.Context ctx) {
		super(ctx);
		this.shadowRadius = 0.0F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(@Nonnull EntityLaserPointer entity, @Nonnull State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.axisHit = entity.getEntityData().get(EntityLaserPointer.AXIS_HIT);
	}

	@Override
	public void submit(@Nonnull State state, @Nonnull PoseStack poseStack, @Nonnull SubmitNodeCollector collector,
					   @Nonnull CameraRenderState camera) {
		byte axis = state.axisHit;
		boolean isX = axis < 3 && axis == 0;
		boolean isY = axis < 3 && axis == 1;
		boolean isZ = axis < 3 && axis == 2;
		boolean all = !(isX || isY || isZ);

		poseStack.pushPose();
		collector.submitCustomGeometry(poseStack, DOT_TYPE, (pose, buffer) -> {
			double margin = 0.01;
			double M = 0.1;
			double m = -0.1;
			double o = -margin;

			if (isX || all) {
				quad(pose, buffer, -o, m, m, -o, m, M, -o, M, M, -o, M, m, 0, 0, 1, 0, 1, 1, 0, 1);
				quad(pose, buffer, o, M, m, o, M, M, o, m, M, o, m, m, 0, 1, 1, 1, 1, 0, 0, 0);
			}

			if (isY || all) {
				quad(pose, buffer, m, -o, m, M, -o, m, M, -o, M, m, -o, M, 0, 0, 1, 0, 1, 1, 0, 1);
				quad(pose, buffer, m, o, M, M, o, M, M, o, m, m, o, m, 0, 1, 1, 1, 1, 0, 0, 0);
			}

			if (isZ || all) {
				quad(pose, buffer, m, m, o, M, m, o, M, M, o, m, M, o, 0, 0, 1, 0, 1, 1, 0, 1);
				quad(pose, buffer, m, M, -o, M, M, -o, M, m, -o, m, m, -o, 0, 1, 1, 1, 1, 0, 0, 0);
			}
		});
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer,
							 double x0, double y0, double z0,
							 double x1, double y1, double z1,
							 double x2, double y2, double z2,
							 double x3, double y3, double z3,
							 float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3) {
		buffer.addVertex(pose, (float) x0, (float) y0, (float) z0).setColor(255, 0, 0, 255).setUv(u0, v0).setLight(LIGHT);
		buffer.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(255, 0, 0, 255).setUv(u1, v1).setLight(LIGHT);
		buffer.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(255, 0, 0, 255).setUv(u2, v2).setLight(LIGHT);
		buffer.addVertex(pose, (float) x3, (float) y3, (float) z3).setColor(255, 0, 0, 255).setUv(u3, v3).setLight(LIGHT);
	}
}
