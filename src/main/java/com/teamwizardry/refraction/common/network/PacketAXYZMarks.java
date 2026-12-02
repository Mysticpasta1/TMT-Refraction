package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public record PacketAXYZMarks(BlockPos[] positions, BlockPos[] originPositions) implements CustomPacketPayload {

    public static final Map<BlockPos, BlockPos> controlPoints = new HashMap<>();

    public static final CustomPacketPayload.Type<PacketAXYZMarks> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "axyz_marks"));

    public static final StreamCodec<FriendlyByteBuf, PacketAXYZMarks> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> encode(msg, buf), PacketAXYZMarks::decode);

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

    public static void handle(PacketAXYZMarks msg, IPayloadContext ctx) {
        // TODO: spawn wormhole connection particles using vanilla particle system.
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
