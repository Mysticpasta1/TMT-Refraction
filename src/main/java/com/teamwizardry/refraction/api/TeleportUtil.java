package com.teamwizardry.refraction.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Teleport helpers.
 *
 * <p>1.20.1 port: dimensions are {@link ResourceKey}&lt;{@link Level}&gt; not ints;
 * {@code EntityPlayerMP}->{@link ServerPlayer} with {@link ServerPlayer#teleportTo} for cross-dim
 * moves; {@code setPositionAndUpdate}->{@link net.minecraft.server.level.ServerPlayer#teleportTo(double, double, double)};
 * motion via {@link net.minecraft.world.entity.Entity#setDeltaMovement}.</p>
 */
public class TeleportUtil {

	public static void teleportToDimension(ServerPlayer player, ResourceKey<Level> dimension, double x, double y, double z) {
		MinecraftServer server = player.level().getServer();
		if (server == null) return;
		ServerLevel destination = server.getLevel(dimension);
		if (destination == null) return;
		player.teleportTo(destination, x, y, z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);
	}

	public static void blink(LivingEntity entity, double dist) {
		if (entity == null) return;
		Vec3 look = entity.getLookAngle();

		double x = entity.getX() + look.x * dist;
		double y = entity.getY() + Math.max(0, look.y * dist);
		double z = entity.getZ() + look.z * dist;

		if (entity instanceof ServerPlayer mp) {
			mp.connection.teleport(x, y, z, entity.getYRot(), entity.getXRot());
		} else {
			entity.teleportTo(x, y, z);
		}
	}
}
