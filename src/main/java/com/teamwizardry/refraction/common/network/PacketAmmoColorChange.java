package com.teamwizardry.refraction.common.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.awt.*;
import java.util.function.Supplier;

public record PacketAmmoColorChange(int slot, Color color) {

    public static void encode(PacketAmmoColorChange msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.slot);
        buf.writeInt(msg.color.getRGB());
    }

    public static PacketAmmoColorChange decode(FriendlyByteBuf buf) {
        int slot = buf.readInt();
        Color color = new Color(buf.readInt(), true);
        return new PacketAmmoColorChange(slot, color);
    }

    public static void handle(PacketAmmoColorChange msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var player = ctx.get().getSender();
            if (player != null) {
                ItemStack stack = player.getInventory().getItem(msg.slot);
                if (!stack.isEmpty()) {
                    CompoundTag tag = stack.getOrCreateTag();
                    tag.putInt("color", msg.color.getRGB());
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
