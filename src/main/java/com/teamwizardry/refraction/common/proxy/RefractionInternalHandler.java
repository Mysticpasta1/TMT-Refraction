package com.teamwizardry.refraction.common.proxy;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.internal.ClientRunnable;
import com.teamwizardry.refraction.api.internal.IInternalHandler;
import com.teamwizardry.refraction.common.network.PacketHandler;
import com.teamwizardry.refraction.common.network.PacketLaserFX;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nonnull;

public class RefractionInternalHandler implements IInternalHandler {
	@Override
	public void fireLaserPacket(@Nonnull Beam beam) {
		if (beam.world instanceof ServerLevel serverLevel) {
			// Target the beam's ORIGIN chunk: it is the laser's own chunk, which nearby players always
			// track. Targeting the far end (finalLoc) would miss when the beam shoots into open air.
			PacketHandler.CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() ->
					serverLevel.getChunkAt(BlockPos.containing(beam.initLoc))), new PacketLaserFX(beam.initLoc, beam.finalLoc, beam.getColor()));
		}
	}

	@Override
	public void runIfClient(@Nonnull ClientRunnable runnable) {
		// NO-OP on server
	}
}
