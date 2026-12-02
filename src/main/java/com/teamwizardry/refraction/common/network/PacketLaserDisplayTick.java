package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketLaserDisplayTick implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketLaserDisplayTick> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "laser_display_tick"));

    public static final StreamCodec<FriendlyByteBuf, PacketLaserDisplayTick> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> {
            }, (buf) -> new PacketLaserDisplayTick());

    public PacketLaserDisplayTick() {
    }

    public static void handle(PacketLaserDisplayTick msg, IPayloadContext ctx) {
        ctx.enqueueWork(ClientPacketHandler::laserDisplayTick);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
