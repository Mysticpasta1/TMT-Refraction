package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.client.render.LaserRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketLaserDisplayTick {

    public PacketLaserDisplayTick() {
    }

    public static void encode(PacketLaserDisplayTick msg, FriendlyByteBuf buf) {
    }

    public static PacketLaserDisplayTick decode(FriendlyByteBuf buf) {
        return new PacketLaserDisplayTick();
    }

    public static void handle(PacketLaserDisplayTick msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                LaserRenderer.INSTANCE.update();
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
