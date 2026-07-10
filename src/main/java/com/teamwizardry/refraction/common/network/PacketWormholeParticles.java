package com.teamwizardry.refraction.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PacketWormholeParticles(BlockPos pos, Direction facing) {

    public static void encode(PacketWormholeParticles msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeEnum(msg.facing);
    }

    public static PacketWormholeParticles decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Direction facing = buf.readEnum(Direction.class);
        return new PacketWormholeParticles(pos, facing);
    }

    public static void handle(PacketWormholeParticles msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // TODO: spawn wormhole particles using vanilla particle system
        });
        ctx.get().setPacketHandled(true);
    }
}
