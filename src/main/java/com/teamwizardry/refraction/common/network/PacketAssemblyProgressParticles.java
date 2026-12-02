package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketAssemblyProgressParticles(BlockPos pos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketAssemblyProgressParticles> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "assembly_progress"));

    public static final StreamCodec<FriendlyByteBuf, PacketAssemblyProgressParticles> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> buf.writeBlockPos(msg.pos), buf -> new PacketAssemblyProgressParticles(buf.readBlockPos()));

    public static void handle(PacketAssemblyProgressParticles msg, IPayloadContext ctx) {
        // TODO: spawn assembly progress particles using vanilla particle system.
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
