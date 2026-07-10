package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nonnull;

public class RenderLaserPoint extends EntityRenderer<EntityLaserPointer> {

	private static final ResourceLocation LOC = new ResourceLocation(Constants.MOD_ID, "textures/laser_dot.png");

	public RenderLaserPoint(EntityRendererProvider.Context ctx) {
		super(ctx);
		this.shadowRadius = 0.0F;
	}

	@Override
	public void render(@Nonnull EntityLaserPointer entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

		double margin = 0.01;
		boolean isX = false, isY = false, isZ = false;

		byte axis = entity.getEntityData().get(EntityLaserPointer.AXIS_HIT);
		if (axis < 3) {
			isX = axis == 0;
			isY = axis == 1;
			isZ = axis == 2;
		}

		boolean all = !(isX || isY || isZ);

		poseStack.pushPose();

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.depthFunc(GL11.GL_GEQUAL);

		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		// The 1.12 render bound this texture via the TextureManager; without it the manual draw
		// samples whatever texture was last bound, so the dot renders "off looking".
		RenderSystem.setShaderTexture(0, LOC);
		RenderSystem.setShaderColor(1, 0, 0, 1);

		Tesselator t = Tesselator.getInstance();
		BufferBuilder bb = t.getBuilder();

		Matrix4f mat = poseStack.last().pose();
		bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

		double M = 0.1;
		double m = -0.1;
		double o = -margin;

		if (isX || all) {
			bb.vertex(mat, (float) -o, (float) m, (float) m).uv(0, 0).endVertex();
			bb.vertex(mat, (float) -o, (float) m, (float) M).uv(1, 0).endVertex();
			bb.vertex(mat, (float) -o, (float) M, (float) M).uv(1, 1).endVertex();
			bb.vertex(mat, (float) -o, (float) M, (float) m).uv(0, 1).endVertex();

			bb.vertex(mat, (float) o, (float) M, (float) m).uv(0, 1).endVertex();
			bb.vertex(mat, (float) o, (float) M, (float) M).uv(1, 1).endVertex();
			bb.vertex(mat, (float) o, (float) m, (float) M).uv(1, 0).endVertex();
			bb.vertex(mat, (float) o, (float) m, (float) m).uv(0, 0).endVertex();
		}

		if (isY || all) {
			bb.vertex(mat, (float) m, (float) -o, (float) m).uv(0, 0).endVertex();
			bb.vertex(mat, (float) M, (float) -o, (float) m).uv(1, 0).endVertex();
			bb.vertex(mat, (float) M, (float) -o, (float) M).uv(1, 1).endVertex();
			bb.vertex(mat, (float) m, (float) -o, (float) M).uv(0, 1).endVertex();

			bb.vertex(mat, (float) m, (float) o, (float) M).uv(0, 1).endVertex();
			bb.vertex(mat, (float) M, (float) o, (float) M).uv(1, 1).endVertex();
			bb.vertex(mat, (float) M, (float) o, (float) m).uv(1, 0).endVertex();
			bb.vertex(mat, (float) m, (float) o, (float) m).uv(0, 0).endVertex();
		}

		if (isZ || all) {
			bb.vertex(mat, (float) m, (float) m, (float) o).uv(0, 0).endVertex();
			bb.vertex(mat, (float) M, (float) m, (float) o).uv(1, 0).endVertex();
			bb.vertex(mat, (float) M, (float) M, (float) o).uv(1, 1).endVertex();
			bb.vertex(mat, (float) m, (float) M, (float) o).uv(0, 1).endVertex();

			bb.vertex(mat, (float) m, (float) M, (float) -o).uv(0, 1).endVertex();
			bb.vertex(mat, (float) M, (float) M, (float) -o).uv(1, 1).endVertex();
			bb.vertex(mat, (float) M, (float) m, (float) -o).uv(1, 0).endVertex();
			bb.vertex(mat, (float) m, (float) m, (float) -o).uv(0, 0).endVertex();
		}

		t.end();

		// Restore shared render state. RenderSystem.setShaderColor is a global uniform that persists
		// until changed (unlike 1.12's GlStateManager.color); leaving it red bled into the later
		// LaserRenderer beam pass, which relies on the default white colour, tinting every beam red.
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.disableBlend();

		poseStack.popPose();
	}

	@Override
	public ResourceLocation getTextureLocation(@Nonnull EntityLaserPointer entity) {
		return LOC;
	}
}
