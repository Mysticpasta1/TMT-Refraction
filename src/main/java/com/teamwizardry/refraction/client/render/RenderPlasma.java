package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.entity.EntityPlasma;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

import static com.teamwizardry.refraction.common.entity.EntityPlasma.DATA_COLOR;

/**
 * Renders the photon-cannon plasma bolt.
 *
 * <p>The 1.12 version spawned LibrarianLib glow particles, which no longer exist in 1.20.1. This
 * draws an additive, camera-facing glow quad tinted by the plasma's colour so the bolt is visible.</p>
 */
public class RenderPlasma extends EntityRenderer<EntityPlasma> {

	private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/particle/glow.png");

	public RenderPlasma(EntityRendererProvider.Context ctx) {
		super(ctx);
		this.shadowRadius = 0.0F;
	}

	@Override
	public void render(@Nonnull EntityPlasma entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

		Color color = new Color(entity.getEntityData().get(DATA_COLOR), true);
		int r = color.getRed(), g = color.getGreen(), b = color.getBlue();
		int a = Math.max(128, color.getAlpha());

		poseStack.pushPose();
		// Billboard: face the quad at the camera.
		poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
		float s = 0.35F;
		Matrix4f mat = poseStack.last().pose();

		RenderSystem.enableBlend();
		RenderSystem.enableDepthTest();
		// Additive blending gives the bolt a glowing look, matching the beam render.
		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		RenderSystem.depthMask(false);
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, GLOW);
		// Ensure the vertex colours aren't multiplied by a stale shader colour left by an earlier pass.
		RenderSystem.setShaderColor(1, 1, 1, 1);

		Tesselator t = Tesselator.getInstance();
		BufferBuilder bb = t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		bb.addVertex(mat, -s, -s, 0).setUv(0, 0).setColor(r, g, b, a);
		bb.addVertex(mat, -s, s, 0).setUv(0, 1).setColor(r, g, b, a);
		bb.addVertex(mat, s, s, 0).setUv(1, 1).setColor(r, g, b, a);
		bb.addVertex(mat, s, -s, 0).setUv(1, 0).setColor(r, g, b, a);
		com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(bb.buildOrThrow());

		RenderSystem.depthMask(true);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		poseStack.popPose();
	}

	@Nullable
	@Override
	public ResourceLocation getTextureLocation(@Nonnull EntityPlasma entity) {
		return GLOW;
	}
}
