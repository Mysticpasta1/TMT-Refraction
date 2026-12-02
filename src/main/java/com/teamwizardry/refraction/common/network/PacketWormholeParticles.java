package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketWormholeParticles(BlockPos pos, Direction facing) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketWormholeParticles> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "wormhole_particles"));

    public static final StreamCodec<FriendlyByteBuf, PacketWormholeParticles> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> encode(msg, buf), PacketWormholeParticles::decode);

    public static void encode(PacketWormholeParticles msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeEnum(msg.facing);
    }

    public static PacketWormholeParticles decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Direction facing = buf.readEnum(Direction.class);
        return new PacketWormholeParticles(pos, facing);
    }

    public static void handle(PacketWormholeParticles msg, IPayloadContext ctx) {
        // TODO: spawn wormhole particles using vanilla particle system.
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
