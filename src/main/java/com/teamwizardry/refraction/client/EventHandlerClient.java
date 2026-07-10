package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.IAmmo;
import com.teamwizardry.refraction.api.IAmmoConsumer;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.common.network.PacketAmmoColorChange;
import com.teamwizardry.refraction.common.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class EventHandlerClient {
	public static final EventHandlerClient INSTANCE = new EventHandlerClient();
	public static int index = 0;

	private EventHandlerClient() {
		MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void onMouseEvent(InputEvent.MouseScrollingEvent event) {
		if (event.getScrollDelta() != 0 && Minecraft.getInstance().player.isShiftKeyDown()) {
			ItemStack stack = Minecraft.getInstance().player.getMainHandItem();
			if (stack.getItem() instanceof IAmmoConsumer) {

				List<ItemStack> ammoList = IAmmoConsumer.findAllAmmo(Minecraft.getInstance().player);
				if (ammoList.size() <= 0) {
					event.setCanceled(true);
					return;
				}
				Set<Color> colorSet = ammoList.stream().map(ammo -> new Color(((IAmmo) ammo.getItem()).getInternalColor(ammo), true)).collect(Collectors.toSet());
				List<Color> colors = new ArrayList<>(colorSet);

				CompoundTag tag = stack.getTag();
				Color gunColor = new Color(tag != null ? tag.getInt("color") : 0xFFFFFF, true);
				int slot = -1;
				for (Color color : colors)
					if (Utils.doColorsMatchNoAlpha(color, gunColor)) {
						slot = colors.indexOf(color);
						break;
					}
				if (slot == -1) slot = 0;

				if (event.getScrollDelta() > 0) {
					if (colors.size() - 1 >= slot + 1)
						PacketHandler.CHANNEL.sendToServer(new PacketAmmoColorChange(Minecraft.getInstance().player.getInventory().findSlotMatchingItem(stack), colors.get(slot + 1)));
					else
						PacketHandler.CHANNEL.sendToServer(new PacketAmmoColorChange(Minecraft.getInstance().player.getInventory().findSlotMatchingItem(stack), colors.get(0)));
				} else if (event.getScrollDelta() < 0) {
					if (slot - 1 >= 0)
						PacketHandler.CHANNEL.sendToServer(new PacketAmmoColorChange(Minecraft.getInstance().player.getInventory().findSlotMatchingItem(stack), colors.get(slot - 1)));
					else
						PacketHandler.CHANNEL.sendToServer(new PacketAmmoColorChange(Minecraft.getInstance().player.getInventory().findSlotMatchingItem(stack), colors.get(colors.size() - 1)));
				}
				event.setCanceled(true);
			}
		}
	}
}
