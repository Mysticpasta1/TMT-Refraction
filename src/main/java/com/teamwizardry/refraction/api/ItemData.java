package com.teamwizardry.refraction.api;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Small bridge between the pre-1.20.5 item-NBT API and 1.21 data components.
 *
 * <p>Items in 1.21 carry arbitrary tags through {@link DataComponents#CUSTOM_DATA}. Refraction only
 * needs a handful of primitive keys (beam colour, screwdriver mode, ammo flags), so these helpers keep
 * the call sites readable without inventing a component type for every flag.</p>
 */
public final class ItemData {

	public static CompoundTag get(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	public static boolean contains(ItemStack stack, String key) {
		return get(stack).contains(key);
	}

	public static int getInt(ItemStack stack, String key, int fallback) {
		CompoundTag tag = get(stack);
		return tag.contains(key) ? tag.getIntOr(key, 0) : fallback;
	}

	public static boolean getBoolean(ItemStack stack, String key) {
		return get(stack).getBooleanOr(key, false);
	}

	public static String getString(ItemStack stack, String key) {
		return get(stack).getStringOr(key, "");
	}

	public static void putInt(ItemStack stack, String key, int value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(key, value));
	}

	public static void putBoolean(ItemStack stack, String key, boolean value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(key, value));
	}

	public static void putString(ItemStack stack, String key, String value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(key, value));
	}

	private ItemData() {
	}
}
