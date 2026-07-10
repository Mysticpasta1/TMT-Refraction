package com.teamwizardry.refraction.init.recipies;

import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RecipeScrewDriver extends CustomRecipe {

	public static final RecipeSerializer<RecipeScrewDriver> SERIALIZER = new SimpleCraftingRecipeSerializer<>(RecipeScrewDriver::new);

	public RecipeScrewDriver(ResourceLocation id, CraftingBookCategory category) {
		super(id, category);
	}

	@Override
	public boolean matches(CraftingContainer inv, Level worldIn) {
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.getItem() == ModItems.SCREW_DRIVER.get()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(CraftingContainer inv, net.minecraft.core.RegistryAccess access) {
		ItemStack baseItem = null;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.getItem() == ModItems.SCREW_DRIVER.get()) {
				baseItem = stack;
				break;
			}
		}
		if (baseItem == null) return ItemStack.EMPTY;

		ItemStack copy = baseItem.copy();
		CompoundTag tag = copy.getOrCreateTag();
		tag.putBoolean("invertX", !tag.getBoolean("invertX"));
		return copy;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public ItemStack getResultItem(net.minecraft.core.RegistryAccess access) {
		return ItemStack.EMPTY;
	}

	@NotNull
	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
		NonNullList<ItemStack> remaining = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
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
}
