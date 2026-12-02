package com.teamwizardry.refraction.common.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.Color;

/**
 * Client-only packet side effects, kept separate so the payload records never force a dedicated
 * server to load client rendering classes.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientPacketHandler {

	public static void laserFx(Vec3 start, Vec3 end, Color color) {
		com.teamwizardry.refraction.client.render.LaserRenderer.add(start, end, color);
	}

	public static void laserDisplayTick() {
		com.teamwizardry.refraction.client.render.LaserRenderer.INSTANCE.update();
	}

	public static void noop() {
	}

	private ClientPacketHandler() {
	}
}
