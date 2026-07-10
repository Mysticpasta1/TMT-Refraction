package com.teamwizardry.refraction.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public record PacketAXYZMarks(BlockPos[] positions, BlockPos[] originPositions) {

    public static final Map<BlockPos, BlockPos> controlPoints = new HashMap<>();

    public static void encode(PacketAXYZMarks msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.positions.length);
        for (int i = 0; i < msg.positions.length; i++) {
            buf.writeBlockPos(msg.positions[i]);
            buf.writeBlockPos(msg.originPositions[i]);
        }
    }

    public static PacketAXYZMarks decode(FriendlyByteBuf buf) {
        int len = buf.readInt();
        BlockPos[] positions = new BlockPos[len];
        BlockPos[] origins = new BlockPos[len];
        for (int i = 0; i < len; i++) {
            positions[i] = buf.readBlockPos();
            origins[i] = buf.readBlockPos();
        }
        return new PacketAXYZMarks(positions, origins);
    }

    public static void handle(PacketAXYZMarks msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // TODO: spawn wormhole connection particles using vanilla particle system
        });
        ctx.get().setPacketHandled(true);
    }
}
