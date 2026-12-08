package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers Refraction's custom payloads.
 *
 * <p>1.21 NeoForge replaced Forge's {@code SimpleChannel} with typed {@link
 * net.minecraft.network.protocol.common.custom.CustomPacketPayload}s registered through
 * {@link RegisterPayloadHandlersEvent}. The helper methods at the bottom keep the call sites
 * readable.</p>
 */
public final class PacketHandler {

	public static final String PROTOCOL_VERSION = "1";

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

		// Server -> client
		registrar.playToClient(PacketBeamParticle.TYPE, PacketBeamParticle.STREAM_CODEC, PacketBeamParticle::handle);
		registrar.playToClient(PacketLaserFX.TYPE, PacketLaserFX.STREAM_CODEC, PacketLaserFX::handle);
		registrar.playToClient(PacketLaserDisplayTick.TYPE, PacketLaserDisplayTick.STREAM_CODEC, PacketLaserDisplayTick::handle);
		registrar.playToClient(PacketAXYZMarks.TYPE, PacketAXYZMarks.STREAM_CODEC, PacketAXYZMarks::handle);
		registrar.playToClient(PacketAssemblyProgressParticles.TYPE, PacketAssemblyProgressParticles.STREAM_CODEC, PacketAssemblyProgressParticles::handle);
		registrar.playToClient(PacketAssemblyDoneParticles.TYPE, PacketAssemblyDoneParticles.STREAM_CODEC, PacketAssemblyDoneParticles::handle);
		registrar.playToClient(PacketWormholeParticles.TYPE, PacketWormholeParticles.STREAM_CODEC, PacketWormholeParticles::handle);

		// Client -> server
		registrar.playToServer(PacketAmmoColorChange.TYPE, PacketAmmoColorChange.STREAM_CODEC, PacketAmmoColorChange::handle);
		registrar.playToServer(PacketBuilderGridSaver.TYPE, PacketBuilderGridSaver.STREAM_CODEC, PacketBuilderGridSaver::handle);
		registrar.playToServer(PacketBuilderArm.TYPE, PacketBuilderArm.STREAM_CODEC, PacketBuilderArm::handle);
		registrar.playToServer(PacketBuilderRestoreBackup.TYPE, PacketBuilderRestoreBackup.STREAM_CODEC, PacketBuilderRestoreBackup::handle);
	}

	public static void sendToServer(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
		ClientPacketDistributor.sendToServer(payload);
	}

	public static void sendToPlayer(ServerPlayer player, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
		PacketDistributor.sendToPlayer(player, payload);
	}

	public static void sendToTrackingChunk(ServerLevel level, ChunkPos pos, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
		PacketDistributor.sendToPlayersTrackingChunk(level, pos, payload);
	}

	private PacketHandler() {
	}
}
