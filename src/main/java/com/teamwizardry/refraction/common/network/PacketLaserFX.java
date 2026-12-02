package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.awt.Color;

public record PacketLaserFX(Vec3 start, Vec3 end, Color color) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketLaserFX> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "laser_fx"));

    public static final StreamCodec<FriendlyByteBuf, PacketLaserFX> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> encode(msg, buf), PacketLaserFX::decode);

    public static void encode(PacketLaserFX msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.start.x);
        buf.writeDouble(msg.start.y);
        buf.writeDouble(msg.start.z);
        buf.writeDouble(msg.end.x);
        buf.writeDouble(msg.end.y);
        buf.writeDouble(msg.end.z);
        buf.writeInt(msg.color.getRGB());
    }

    public static PacketLaserFX decode(FriendlyByteBuf buf) {
        Vec3 start = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 end = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Color color = new Color(buf.readInt(), true);
        return new PacketLaserFX(start, end, color);
    }

    public static void handle(PacketLaserFX msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientPacketHandler.laserFx(msg.start, msg.end, msg.color));
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
