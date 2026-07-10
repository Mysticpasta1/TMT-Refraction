package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.client.render.LaserRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.awt.*;
import java.util.function.Supplier;

public record PacketLaserFX(Vec3 start, Vec3 end, Color color) {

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

    public static void handle(PacketLaserFX msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                LaserRenderer.add(msg.start, msg.end, msg.color);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
