package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.awt.Color;

public record PacketBeamParticle(Vec3 initPos, Vec3 endPos, Color color) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketBeamParticle> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "beam_particle"));

    public static final StreamCodec<FriendlyByteBuf, PacketBeamParticle> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> encode(msg, buf), PacketBeamParticle::decode);

    public static void encode(PacketBeamParticle msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.initPos.x);
        buf.writeDouble(msg.initPos.y);
        buf.writeDouble(msg.initPos.z);
        buf.writeDouble(msg.endPos.x);
        buf.writeDouble(msg.endPos.y);
        buf.writeDouble(msg.endPos.z);
        buf.writeInt(msg.color.getRGB());
    }

    public static PacketBeamParticle decode(FriendlyByteBuf buf) {
        Vec3 initPos = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 endPos = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Color color = new Color(buf.readInt(), true);
        return new PacketBeamParticle(initPos, endPos, color);
    }

    public static void handle(PacketBeamParticle msg, IPayloadContext ctx) {
        // TODO: spawn beam particles using vanilla particle system.
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
