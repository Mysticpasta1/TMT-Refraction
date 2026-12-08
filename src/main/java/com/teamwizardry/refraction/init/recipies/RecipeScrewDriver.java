package com.teamwizardry.refraction.init.recipies;

import com.mojang.serialization.MapCodec;
import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Swaps the screwdriver's rotation mode. 26.4 recipes are codec-based, so the serializer is a plain
 * unit codec/codec pair rather than a class implementing {@code RecipeSerializer}.
 */
public class RecipeScrewDriver extends CustomRecipe {

	public static final MapCodec<RecipeScrewDriver> CODEC = MapCodec.unit(RecipeScrewDriver::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, RecipeScrewDriver> STREAM_CODEC =
			StreamCodec.unit(new RecipeScrewDriver());
	public static final RecipeSerializer<RecipeScrewDriver> SERIALIZER =
			new RecipeSerializer<>(CODEC, STREAM_CODEC);

	public RecipeScrewDriver() {
	}

	@Override
	public boolean matches(@NotNull CraftingInput inv, @NotNull Level worldIn) {
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.getItem() == ModItems.SCREW_DRIVER.get()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(@NotNull CraftingInput inv) {
		ItemStack baseItem = null;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.getItem() == ModItems.SCREW_DRIVER.get()) {
				baseItem = stack;
				break;
			}
		}
		if (baseItem == null) return ItemStack.EMPTY;

		ItemStack copy = baseItem.copy();
		ItemData.putBoolean(copy, "invertX", !ItemData.getBoolean(copy, "invertX"));
		return copy;
	}

	@Override
	public RecipeSerializer<RecipeScrewDriver> getSerializer() {
		return SERIALIZER;
	}
}
