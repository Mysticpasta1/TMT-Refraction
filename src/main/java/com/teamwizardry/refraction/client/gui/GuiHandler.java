package com.teamwizardry.refraction.client.gui;

import com.teamwizardry.refraction.client.gui.builder.GuiBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side screen opener. Only ever call from client-side code paths (the callers guard on
 * {@code level.isClientSide()}); the class lives in the client package and touches client classes.
 */
public class GuiHandler {

	public static void openBuilderGui(Player player, BlockPos pos) {
		if (player.level().isClientSide()) {
			Minecraft.getInstance().gui.setScreen(new GuiBuilder(pos));
		}
	}
}
