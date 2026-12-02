package com.teamwizardry.refraction.init.recipies;

import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RecipeScrewDriver extends CustomRecipe {

	public static final RecipeSerializer<RecipeScrewDriver> SERIALIZER = new SimpleCraftingRecipeSerializer<>(RecipeScrewDriver::new);

	public RecipeScrewDriver(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput inv, Level worldIn) {
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.getItem() == ModItems.SCREW_DRIVER.get()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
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
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@NotNull
	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput inv) {
		NonNullList<ItemStack> remaining = NonNullList.withSize(inv.size(), ItemStack.EMPTY);
		for (int i = 0; i < remaining.size(); i++) {
			ItemStack item = inv.getItem(i);
			if (item.hasCraftingRemainingItem()) {
				remaining.set(i, item.getCraftingRemainingItem());
			}
		}
		return remaining;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<?> getType() {
		return RecipeType.CRAFTING;
	}
}
