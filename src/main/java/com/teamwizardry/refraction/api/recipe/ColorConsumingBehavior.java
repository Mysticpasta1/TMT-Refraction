package com.teamwizardry.refraction.api.recipe;

import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.Utils;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import com.teamwizardry.refraction.common.caps.RefractionItemHandler;


import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: inputs stored as {@link Ingredient}s (see {@link AssemblyRecipe}); the crafted
 * result is stamped with the summed beam colour under the {@code color} NBT key (replacing
 * LibrarianLib's {@code ItemNBTHelper.setInt}).</p>
 */
public class ColorConsumingBehavior implements IAssemblyBehavior {

	private final List<Ingredient> recipe;

	private final ItemStack result;

	public ColorConsumingBehavior(ItemStack result, Object... items) {
		this.result = result;
		this.recipe = new ArrayList<>();

		for (Object obj : items) {
			if (obj instanceof ItemStack stack) {
				int stackSize = stack.getCount();
				ItemStack single = stack.copy();
				single.setCount(1);
				for (int i = 0; i < stackSize; i++) {
					this.recipe.add(Ingredient.of(single.getItem()));
				}
			} else if (obj instanceof Item item) {
				this.recipe.add(Ingredient.of(item));
			} else if (obj instanceof Block block) {
				this.recipe.add(Ingredient.of(block));
			} else if (obj instanceof Ingredient ingredient) {
				this.recipe.add(ingredient);
			} else if (obj instanceof String name) {
				this.recipe.add(Ingredient.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getOrThrow(AssemblyRecipe.tag(name))));
			}
		}
	}

	public List<Ingredient> getRecipe() {
		return recipe;
	}

	public ItemStack getResult() {
		return result;
	}

	@Override
	public boolean canAccept(Color color, RefractionItemHandler items) {
		return recipe.size() == CapsUtils.getOccupiedSlotCount(items) &&
				Utils.matchIngredients(CapsUtils.getListOfItems(items), recipe);
	}

	@Override
	public boolean tick(Color color, RefractionItemHandler items, RefractionItemHandler output, int ticks) {
		if (ticks >= 200) {
			CapsUtils.clearInventory(items);
			ItemStack stack = result.copy();
			com.teamwizardry.refraction.api.ItemData.putInt(stack, "color", color.getRGB());
			output.setStackInSlot(0, stack);
			return false;
		}
		return true;
	}

	@Override
	public boolean canEditItems(RefractionItemHandler items, RefractionItemHandler output, int ticks) {
		return false;
	}
}
