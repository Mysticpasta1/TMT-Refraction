package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.client.core.RenderLaserUtil;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LaserRenderer {
	public static final LaserRenderer INSTANCE = new LaserRenderer();

	protected Map<LaserRenderInfo, Integer> lasers = new ConcurrentHashMap<>();

	private LaserRenderer() {
		MinecraftForge.EVENT_BUS.register(this);
	}

	public static void add(Vec3 start, Vec3 end, Color color) {
		INSTANCE.lasers.put(new LaserRenderInfo(start, end, color), ConfigValues.BEAM_PARTICLE_LIFE);
	}

	@SubscribeEvent
	public void unload(LevelEvent.Unload event) {
		lasers.clear();
	}

	@SubscribeEvent
	public void load(LevelEvent.Load event) {
		lasers.clear();
	}

	@SubscribeEvent
	public void renderWorldLast(RenderLevelStageEvent event) {
		// AFTER_WEATHER runs after vanilla draws clouds; rendering there (still depth-tested
		// against terrain) keeps beams visible in front of clouds instead of clouds overdrawing
		// the depth-write-free beam quads.
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
		if (lasers.isEmpty()) return;

		Vec3 camPos = event.getCamera().getPosition();

		// At AFTER_WEATHER vanilla has already pushed the camera rotation onto the GLOBAL
		// RenderSystem model-view stack (it wraps clouds/weather in
		// getModelViewStack().mulPoseMatrix(poseStack.last().pose())), and the shader applies that
		// on top of our vertices. So bake ONLY the -camera translation here — reusing the event's
		// pose stack (which also holds the rotation) would apply the rotation twice and glue the
		// beams to the camera.
		Matrix4f matrix = new Matrix4f().translation((float) -camPos.x, (float) -camPos.y, (float) -camPos.z);

		RenderSystem.disableCull();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, RenderLaserUtil.getLaserTexture());

		if (ConfigValues.ADDITIVE_BLENDING) {
			RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
		} else {
			RenderSystem.defaultBlendFunc();
		}

		Tesselator tessellator = Tesselator.getInstance();
		BufferBuilder bb = tessellator.getBuilder();
		bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

		for (LaserRenderInfo info : lasers.keySet())
			RenderLaserUtil.renderLaser(info.color, info.start, info.end, matrix, bb);

		Tesselator.getInstance().end();

		if (ConfigValues.ADDITIVE_BLENDING) {
			RenderSystem.defaultBlendFunc();
		}
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
	}

	public void update() {
		lasers.entrySet().removeIf(entry -> entry.getValue() <= 0);
		lasers.replaceAll((info, val) -> val - 1);
	}

	public static class LaserRenderInfo {
		public Vec3 start, end;
		public Color color;

		public LaserRenderInfo(Vec3 start, Vec3 end, Color color) {
			this.start = start;
			this.end = end;
			this.color = color == null ? Color.WHITE : color;
		}

		@Override
		public boolean equals(Object o) {
			if (this == o) return true;
			if (o == null || getClass() != o.getClass()) return false;

			LaserRenderInfo that = (LaserRenderInfo) o;

			if (!start.equals(that.start)) return false;
			if (!end.equals(that.end)) return false;
			return color.equals(that.color);
		}

		@Override
		public int hashCode() {
			int result = start.hashCode();
			result = 31 * result + end.hashCode();
			result = 31 * result + color.hashCode();
			return result;
		}
	}
}
