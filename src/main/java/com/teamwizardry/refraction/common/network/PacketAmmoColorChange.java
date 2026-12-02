package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.ItemData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.awt.Color;

public record PacketAmmoColorChange(int slot, Color color) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PacketAmmoColorChange> TYPE =
            new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "ammo_color_change"));

    public static final StreamCodec<FriendlyByteBuf, PacketAmmoColorChange> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> {
                buf.writeInt(msg.slot);
                buf.writeInt(msg.color.getRGB());
            },
            buf -> new PacketAmmoColorChange(buf.readInt(), new Color(buf.readInt(), true)));

    public static void handle(PacketAmmoColorChange msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ctx.player();
            if (player != null) {
                ItemStack stack = player.getInventory().getItem(msg.slot);
                if (!stack.isEmpty()) ItemData.putInt(stack, "color", msg.color.getRGB());
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
