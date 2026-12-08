package com.teamwizardry.refraction.client.core;

import com.teamwizardry.refraction.api.IPrecision;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;

import static com.teamwizardry.refraction.api.IPrecision.Helper.getRotationIndex;
import static com.teamwizardry.refraction.api.IPrecision.Helper.getRotationMultiplier;

public class ScrewdriverOverlay {
	public static final ScrewdriverOverlay INSTANCE = new ScrewdriverOverlay();
	private BlockPos highlighting;

	private ScrewdriverOverlay() {
		NeoForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void overlay(RenderGuiEvent.Post event) {
		ItemStack stack = getItemInHand(ModItems.SCREW_DRIVER.get());
		if (stack == null)
			return;

		var res = Minecraft.getInstance().getWindow();
		GuiGraphicsExtractor graphics = event.getGuiGraphics();
		var poseStack = graphics.pose();

		double SQRT2 = Math.sqrt(0.5);

		double angle = getRotationMultiplier(stack);
		int textIndex = getRotationIndex(stack);
		String text = Component.translatable("gui.screw_driver.angle." + textIndex).getString();

		int circleRadius = 75;
		int posX = res.getGuiScaledWidth();
		int posY = res.getGuiScaledHeight();

		if (angle < 5) {
			double radiusAdd = 500;
			posX += SQRT2 * radiusAdd;
			posY += SQRT2 * radiusAdd;
			circleRadius += radiusAdd;
		}

		poseStack.pushMatrix();
		poseStack.translate(posX, posY);

		// Filled arc, drawn as a fan of thin wedges. The old immediate-mode triangle fan is not
		// available in the render-state extraction pipeline, so each wedge is a rotated quad.
		double start = -135 - angle / 2;
		int steps = Math.max(1, (int) Math.ceil(angle));
		for (int s = 0; s < steps; s++) {
			double a0 = Math.toRadians(start + angle * s / steps);
			double a1 = Math.toRadians(start + angle * (s + 1) / steps);
			double mid = (a0 + a1) / 2;
			int halfChord = (int) Math.max(1.0, circleRadius * Math.abs(a1 - a0) / 2);
			poseStack.pushMatrix();
			poseStack.rotate((float) mid);
			graphics.fill(0, -halfChord, circleRadius, halfChord, 0xFFFFFFFF);
			poseStack.popMatrix();
		}

		int width = Minecraft.getInstance().font.width(text);
		graphics.text(Minecraft.getInstance().font, text, -width - (int) (circleRadius * SQRT2), -9 - (int) (circleRadius * SQRT2), 0x000000, false);

		poseStack.popMatrix();

		// Track the crosshair target; the outline event no longer provides a per-frame target.
		highlighting = null;
		if (Minecraft.getInstance().hitResult instanceof BlockHitResult hit) {
			var level = Minecraft.getInstance().level;
			BlockState state = level.getBlockState(hit.getBlockPos());
			if (state.getBlock() instanceof IPrecision) highlighting = hit.getBlockPos();
		}

		if (highlighting != null) {
			var level = Minecraft.getInstance().level;
			BlockState state = level.getBlockState(highlighting);
			if (state.getBlock() instanceof IPrecision prec) {
				String s = prec.getRotX(level, highlighting) + ", " + prec.getRotY(level, highlighting);
				graphics.text(Minecraft.getInstance().font, s,
						Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 - Minecraft.getInstance().font.width(s) / 2,
						Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2 + 30, 0xFFFFFF, false);
				highlighting = null;
			}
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
