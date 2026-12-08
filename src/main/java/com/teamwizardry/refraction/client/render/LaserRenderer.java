package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.client.core.RenderLaserUtil;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.awt.Color;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LaserRenderer {
	public static final LaserRenderer INSTANCE = new LaserRenderer();

	protected Map<LaserRenderInfo, Integer> lasers = new ConcurrentHashMap<>();

	private LaserRenderer() {
		NeoForge.EVENT_BUS.register(this);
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

	/**
	 * 26.4 replaced immediate-mode world rendering with the submit-node system. Custom geometry is
	 * submitted here, before opaque submits are drawn, instead of at AFTER_WEATHER.
	 */
	@SubscribeEvent
	public void submitCustomGeometry(SubmitCustomGeometryEvent event) {
		if (lasers.isEmpty()) return;

		Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
		PoseStack poseStack = event.getPoseStack();
		poseStack.pushPose();
		poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

		var renderType = RenderLaserUtil.getLaserRenderType();
		net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer geometry = (pose, buffer) -> {
			for (LaserRenderInfo info : lasers.keySet())
				RenderLaserUtil.renderLaser(info.color, info.start, info.end, pose, buffer);
		};

		// The normal translucent-custom-geometry phase runs before translucent blocks and weather.
		// Queue the beams for the post-terrain phase instead so glass/water/clouds cannot overdraw
		// them. Improved transparency uses a separate OIT path where that phase does not run, so
		// fall back to the normal submission there.
		if (!net.minecraft.client.Minecraft.getInstance().gameRenderer.useImprovedTransparency()
				&& event.getSubmitNodeCollector() instanceof net.minecraft.client.renderer.SubmitNodeStorage storage) {
			storage.order(0).afterTerrain.submit(new net.minecraft.client.renderer.feature.CustomFeatureRenderer.Submit(
					poseStack.last().copy(), renderType, geometry));
		} else {
			event.getSubmitNodeCollector().submitCustomGeometry(poseStack, renderType, geometry);
		}

		poseStack.popPose();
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
