package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketAssemblyDoneParticles(BlockPos pos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketAssemblyDoneParticles> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "assembly_done"));

    public static final StreamCodec<FriendlyByteBuf, PacketAssemblyDoneParticles> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> buf.writeBlockPos(msg.pos), buf -> new PacketAssemblyDoneParticles(buf.readBlockPos()));

    public static void handle(PacketAssemblyDoneParticles msg, IPayloadContext ctx) {
        // TODO: spawn assembly done particles using vanilla particle system.
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
