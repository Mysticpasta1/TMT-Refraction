package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.*;
import com.teamwizardry.refraction.api.IPrecision;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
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
			var poseStack = event.getGuiGraphics().pose();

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

			poseStack.pushPose();
			poseStack.translate(posX, posY, 0);

			Tesselator tessellator = Tesselator.getInstance();

			BufferBuilder bb = tessellator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
			bb.addVertex(0, 0, 0);

			double[] vec = {0, -circleRadius};
			vec = rot(vec, -angle / 2 - 45);

			double ang = angle;
			do {
				double[] v = rot(vec, ang);
				bb.addVertex((float) v[0], (float) v[1], 0);
				ang -= 5.0;
			} while (ang > 0);

			bb.addVertex((float) vec[0], (float) vec[1], 0);

			com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(bb.buildOrThrow());

			int width = Minecraft.getInstance().font.width(text);
			event.getGuiGraphics().drawString(Minecraft.getInstance().font, text, -width - (int) (circleRadius * SQRT2), -9 - (int) (circleRadius * SQRT2), 0x000000, false);

			poseStack.popPose();

			if (highlighting != null) {
				var level = Minecraft.getInstance().level;
				BlockState state = level.getBlockState(highlighting);
				if (state.getBlock() instanceof IPrecision prec) {
					var labelPose = event.getGuiGraphics().pose();
					labelPose.pushPose();
					String s = prec.getRotX(level, highlighting) + ", " + prec.getRotY(level, highlighting);
					event.getGuiGraphics().drawString(Minecraft.getInstance().font, s, Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 - Minecraft.getInstance().font.width(s) / 2, Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2 + 30, 0xFFFFFF, false);
					labelPose.popPose();
					highlighting = null;
				}
			}
	}

	@SubscribeEvent
	public void highlight(RenderHighlightEvent.Block event) {
		var target = event.getTarget();
		if (target != null) {
			BlockPos hit = target.getBlockPos();
			BlockState targetState = event.getCamera().getEntity().level().getBlockState(hit);
			if (targetState.getBlock() instanceof IPrecision) {
				highlighting = hit;
			} else highlighting = null;
		}
	}

	private double[] rot(double[] vec, double deg) {
		double theta = Math.toRadians(deg);
		double cs = Math.cos(theta);
		double sn = Math.sin(theta);
		return new double[]{vec[0] * cs - vec[1] * sn, vec[0] * sn + vec[1] * cs};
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
