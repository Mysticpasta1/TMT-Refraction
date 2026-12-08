package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RenderLaserUtil {

	private static final Identifier textLaser = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/laser.png");
	private static final Identifier textLaserFlat = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/laser_flat.png");
	private static final Map<String, RenderType> TEXTURED_EFFECTS = new ConcurrentHashMap<>();

	public static Identifier getLaserTexture() {
		return ConfigValues.USE_FLAT_BEAM_TEXTURE ? textLaserFlat : textLaser;
	}

	public static RenderType getLaserRenderType() {
		return texturedEffect(getLaserTexture(), ConfigValues.ADDITIVE_BLENDING);
	}

	/**
	 * A textured, optionally additive quad render type using the vanilla beacon-beam shader (which
	 * supports both the classic and the improved-transparency/OIT passes). 26.4 removed the old
	 * {@code POSITION_TEX_COLOR} + {@code RenderSystem} immediate-mode path, so custom geometry needs
	 * a real render type instead of runtime GL state.
	 */
	public static RenderType texturedEffect(Identifier texture, boolean additive) {
		String key = texture + (additive ? "#additive" : "#alpha");
		return TEXTURED_EFFECTS.computeIfAbsent(key, ignored -> {
			RenderSetup setup = RenderSetup.builder(stage -> createTexturedPipeline(stage, additive))
					.withTexture("Sampler0", texture)
					.sortOnUpload()
					.createRenderSetup();
			return RenderType.create(additive ? "refraction_textured_additive" : "refraction_textured_alpha", setup);
		});
	}

	private static RenderPipeline createTexturedPipeline(OitStage stage, boolean additive) {
		RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
				.withVertexShader("core/rendertype_beacon_beam")
				.withFragmentShader("core/rendertype_beacon_beam")
				.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
				.withVertexBinding(0, DefaultVertexFormat.BLOCK)
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.withCull(false)
				.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));

		return RenderPipelines.finishDynamicPipeline(
				builder,
				Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textured_effect"),
				true,
				stage,
				nonOit -> nonOit
						.withColorTargetState(new ColorTargetState(additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT)),
				additive ? oit -> oit.withShaderDefine("OIT_ADDITIVE") : null,
				null,
				null,
				additive ? "_additive" : "_alpha");
	}

	public static void renderLaser(Color color, Vec3 start, Vec3 end, PoseStack.Pose pose, VertexConsumer bb) {
		int alpha = Math.max(50, color.getAlpha());
		int addColorMin = 30 * alpha / 255;
		color = new Color(Math.max(addColorMin, color.getRed()), Math.max(addColorMin, color.getGreen()), Math.max(addColorMin, color.getBlue()), alpha);

		int r = color.getRed(), g = color.getGreen(), b = color.getBlue(), a = Math.max(128, color.getAlpha());
		int light = 15728880;

		// Thickness scales with alpha; three perpendicular quads give the beam volume.
		double t = (0.25 * color.getAlpha() / 255D) / 2.0;
		Vec3 d = new Vec3(0, t, 0);
		Vec3 d2 = new Vec3(t, 0, 0);
		Vec3 d3 = new Vec3(0, 0, t);

		float uMin = 0, uMax = 1, vMin = 0, vMax = 1;

		for (Vec3 off : new Vec3[]{d, d2, d3}) {
			Vec3 a0 = start.add(off);
			Vec3 a1 = start.subtract(off);
			Vec3 a2 = end.subtract(off);
			Vec3 a3 = end.add(off);
			bb.addVertex(pose, (float) a0.x, (float) a0.y, (float) a0.z).setColor(r, g, b, a).setUv(uMin, vMin).setLight(light);
			bb.addVertex(pose, (float) a1.x, (float) a1.y, (float) a1.z).setColor(r, g, b, a).setUv(uMin, vMax).setLight(light);
			bb.addVertex(pose, (float) a2.x, (float) a2.y, (float) a2.z).setColor(r, g, b, a).setUv(uMax, vMax).setLight(light);
			bb.addVertex(pose, (float) a3.x, (float) a3.y, (float) a3.z).setColor(r, g, b, a).setUv(uMax, vMin).setLight(light);
		}
	}

	/** Writes a camera-facing, textured quad of the given size and colour. */
	public static void renderQuad(PoseStack.Pose pose, VertexConsumer bb, float s, int color, int light) {
		float r = ARGB.red(color) / 255f;
		float g = ARGB.green(color) / 255f;
		float b = ARGB.blue(color) / 255f;
		float a = ARGB.alpha(color) / 255f;
		bb.addVertex(pose, -s, -s, 0).setColor(r, g, b, a).setUv(0, 0).setLight(light);
		bb.addVertex(pose, -s, s, 0).setColor(r, g, b, a).setUv(0, 1).setLight(light);
		bb.addVertex(pose, s, s, 0).setColor(r, g, b, a).setUv(1, 1).setLight(light);
		bb.addVertex(pose, s, -s, 0).setColor(r, g, b, a).setUv(1, 0).setLight(light);
	}
}
