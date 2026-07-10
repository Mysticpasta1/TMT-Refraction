package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PacketHandler {

	private static final String PROTOCOL_VERSION = "1";

	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(Constants.MOD_ID, "main"),
			() -> PROTOCOL_VERSION,
			PROTOCOL_VERSION::equals,
			PROTOCOL_VERSION::equals
	);

	private static int nextId = 0;

	public static void register() {
		CHANNEL.registerMessage(nextId++, PacketBeamParticle.class,
				PacketBeamParticle::encode, PacketBeamParticle::decode, PacketBeamParticle::handle);
		CHANNEL.registerMessage(nextId++, PacketLaserFX.class,
				PacketLaserFX::encode, PacketLaserFX::decode, PacketLaserFX::handle);
		CHANNEL.registerMessage(nextId++, PacketAXYZMarks.class,
				PacketAXYZMarks::encode, PacketAXYZMarks::decode, PacketAXYZMarks::handle);
		CHANNEL.registerMessage(nextId++, PacketAssemblyProgressParticles.class,
				PacketAssemblyProgressParticles::encode, PacketAssemblyProgressParticles::decode, PacketAssemblyProgressParticles::handle);
		CHANNEL.registerMessage(nextId++, PacketAssemblyDoneParticles.class,
				PacketAssemblyDoneParticles::encode, PacketAssemblyDoneParticles::decode, PacketAssemblyDoneParticles::handle);
		CHANNEL.registerMessage(nextId++, PacketAmmoColorChange.class,
				PacketAmmoColorChange::encode, PacketAmmoColorChange::decode, PacketAmmoColorChange::handle);
		CHANNEL.registerMessage(nextId++, PacketLaserDisplayTick.class,
				PacketLaserDisplayTick::encode, PacketLaserDisplayTick::decode, PacketLaserDisplayTick::handle);
		CHANNEL.registerMessage(nextId++, PacketWormholeParticles.class,
				PacketWormholeParticles::encode, PacketWormholeParticles::decode, PacketWormholeParticles::handle);
		CHANNEL.registerMessage(nextId++, PacketBuilderGridSaver.class,
				PacketBuilderGridSaver::encode, PacketBuilderGridSaver::decode, PacketBuilderGridSaver::handle);
		CHANNEL.registerMessage(nextId++, PacketBuilderArm.class,
				PacketBuilderArm::encode, PacketBuilderArm::decode, PacketBuilderArm::handle);
		CHANNEL.registerMessage(nextId++, PacketBuilderRestoreBackup.class,
				PacketBuilderRestoreBackup::encode, PacketBuilderRestoreBackup::decode, PacketBuilderRestoreBackup::handle);
	}

	private PacketHandler() {
	}
}
