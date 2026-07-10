package com.teamwizardry.refraction.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.awt.*;
import java.util.function.Supplier;

public record PacketBeamParticle(Vec3 initPos, Vec3 endPos, Color color) {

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

    public static void handle(PacketBeamParticle msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // TODO: spawn beam particles using vanilla particle system
            // Previously used LibrarianLib's ParticleBuilder/ParticleSpawner
        });
        ctx.get().setPacketHandled(true);
    }
}
