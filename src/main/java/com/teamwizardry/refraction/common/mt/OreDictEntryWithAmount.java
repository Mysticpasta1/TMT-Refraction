package com.teamwizardry.refraction.common.mt;

/**
 * A tag-ingredient with a required amount.
 *
 * <p>1.20.1 port: the old Forge {@code OreDictionary} is gone; {@code oreDictName} now holds an item
 * <b>tag</b> {@code ResourceLocation} string (e.g. {@code forge:ingots/iron}). Consumed by
 * {@link com.teamwizardry.refraction.api.recipe.AssemblyRecipe} which turns it into an
 * {@link net.minecraft.world.item.crafting.Ingredient}.</p>
 */
public class OreDictEntryWithAmount {
	public OreDictEntryWithAmount(String name, int amount) {
		this.oreDictName = name;
		this.amount = amount;
	}

	public String oreDictName;
	public int amount;
}
