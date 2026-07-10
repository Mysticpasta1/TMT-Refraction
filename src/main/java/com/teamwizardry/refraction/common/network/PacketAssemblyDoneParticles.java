package com.teamwizardry.refraction.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PacketAssemblyDoneParticles(BlockPos pos) {

    public static void encode(PacketAssemblyDoneParticles msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
    }

    public static PacketAssemblyDoneParticles decode(FriendlyByteBuf buf) {
        return new PacketAssemblyDoneParticles(buf.readBlockPos());
    }

    public static void handle(PacketAssemblyDoneParticles msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // TODO: spawn assembly done particles using vanilla particle system
        });
        ctx.get().setPacketHandled(true);
    }
}
