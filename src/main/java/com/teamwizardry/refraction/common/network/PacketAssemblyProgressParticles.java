package com.teamwizardry.refraction.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PacketAssemblyProgressParticles(BlockPos pos) {

    public static void encode(PacketAssemblyProgressParticles msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
    }

    public static PacketAssemblyProgressParticles decode(FriendlyByteBuf buf) {
        return new PacketAssemblyProgressParticles(buf.readBlockPos());
    }

    public static void handle(PacketAssemblyProgressParticles msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // TODO: spawn assembly progress particles using vanilla particle system
        });
        ctx.get().setPacketHandled(true);
    }
}
