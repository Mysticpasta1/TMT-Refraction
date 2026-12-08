package com.teamwizardry.refraction.client.core;

import com.teamwizardry.refraction.api.IAmmo;
import com.teamwizardry.refraction.api.IAmmoConsumer;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;

import java.awt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GunOverlay {

	public static final GunOverlay INSTANCE = new GunOverlay();

	private static final int SELECTOR_RADIUS = 30;
	private static final int SELECTOR_WIDTH = 10;
	private static final int SELECTOR_SHIFT = 3;
	private static final float SELECTOR_ALPHA = 0.7F;

	public GunOverlay() {
		NeoForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void overlay(RenderGuiEvent.Post event) {
		ItemStack stack = getItemInHand(ModItems.PHOTON_CANNON.get());
		if (stack == null) return;

		var res = Minecraft.getInstance().getWindow();
		int posX = res.getGuiScaledWidth();
		int posY = res.getGuiScaledHeight();

		var player = Minecraft.getInstance().player;
		if (player.isShiftKeyDown()) {
			List<ItemStack> ammoList = IAmmoConsumer.findAllAmmo(player);
			Set<Color> colors = new HashSet<>();
			for (ItemStack item : ammoList) {
				IAmmo ammo = (IAmmo) item.getItem();
				colors.add(new Color(ammo.getInternalColor(item)));
			}
			if (colors.isEmpty()) return;

			int numSegmentsPerArc = (int) Math.ceil(360d / colors.size());
			float anglePerColor = (float) (2 * Math.PI / colors.size());
			float anglePerSegment = anglePerColor / numSegmentsPerArc;
			float angle = 0;

			Color gunColor = new Color(com.teamwizardry.refraction.api.ItemData.getInt(stack, "color", 0xFFFFFF));
			int alpha = Math.round(SELECTOR_ALPHA * 255.0F);

			GuiGraphicsExtractor graphics = event.getGuiGraphics();
			var pose = graphics.pose();
			pose.pushMatrix();
			pose.translate(posX / 2f, posY / 2f);

			for (Color color : colors) {
				int rgb = color.getRGB() | (alpha << 24);
				for (int i = 0; i < numSegmentsPerArc; i++) {
					int currentRadius = SELECTOR_RADIUS + (gunColor.equals(color) ? SELECTOR_SHIFT : 0);
					float currentAngle = i * anglePerSegment + angle;
					// Draw one tangential slice of the colour band. The pose rotation places the
					// slice on the ring; fill() draws the band thickness in local space.
					pose.pushMatrix();
					pose.rotate(currentAngle + anglePerSegment / 2f);
					int halfTangent = Math.max(1, Math.round(currentRadius * anglePerSegment / 2f));
					graphics.fill(currentRadius - SELECTOR_WIDTH / 2, -halfTangent,
							currentRadius + SELECTOR_WIDTH / 2, halfTangent, rgb);
					pose.popMatrix();
				}
				angle += anglePerColor;
			}

			pose.popMatrix();
		}
	}

	private ItemStack getItemInHand(net.minecraft.world.item.Item item) {
		ItemStack stack = Minecraft.getInstance().player.getMainHandItem();
		if (stack.isEmpty())
			stack = Minecraft.getInstance().player.getOffhandItem();

		if (stack.isEmpty())
			return null;
		if (stack.getItem() != item)
			return null;

		return stack;
	}
}
