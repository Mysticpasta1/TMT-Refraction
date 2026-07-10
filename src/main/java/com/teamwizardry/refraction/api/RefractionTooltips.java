package com.teamwizardry.refraction.api;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Replacement for LibrarianLib's {@code TooltipHelper#addToTooltip}.
 *
 * <p>1.20.1 tooltips are {@link Component}s; a translatable line is added with
 * {@link Component#translatable}. Block registry names come from {@link ForgeRegistries#BLOCKS}
 * ({@code getRegistryName()} was removed). The lang key format ({@code simple_name.refraction:<path>})
 * is preserved.</p>
 */
public final class RefractionTooltips {

	private RefractionTooltips() {
	}

	public static void simpleName(Block block, List<Component> tooltip) {
		var id = ForgeRegistries.BLOCKS.getKey(block);
		if (id != null)
			tooltip.add(Component.translatable("simple_name." + Constants.MOD_ID + ":" + id.getPath()));
	}

	/** Adds a line showing the stack's {@code color} NBT (the tint the guns/grenade/ammo use). */
	public static void colorLine(ItemStack stack, List<Component> tooltip) {
		if (stack.getTag() != null && stack.getTag().contains("color")) {
			int rgb = stack.getTag().getInt("color") & 0xFFFFFF;
			tooltip.add(Component.translatable("tooltip." + Constants.MOD_ID + ".color", String.format("#%06X", rgb))
					.withStyle(ChatFormatting.GRAY));
		} else {
			tooltip.add(Component.translatable("tooltip." + Constants.MOD_ID + ".uncolored")
					.withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
