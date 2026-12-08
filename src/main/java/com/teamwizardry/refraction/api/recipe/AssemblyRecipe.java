package com.teamwizardry.refraction.api.recipe;

import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.common.mt.OreDictEntryWithAmount;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import com.teamwizardry.refraction.common.caps.RefractionItemHandler;


import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: the recipe's inputs are now a {@link List}&lt;{@link Ingredient}&gt; instead of the
 * old {@code Object...} mix of {@code ItemStack}/{@code OreDictionary} entries. {@link Ingredient}
 * natively handles both concrete items and item {@link TagKey tags}, replacing the dead
 * {@code OreDictionary}. Matching is done by {@link Utils#matchIngredients}.</p>
 */
public class AssemblyRecipe implements IAssemblyBehavior {

	private final List<Ingredient> recipe;
	private final int minRed, minGreen, minBlue, minStrength;
	private final int maxRed, maxGreen, maxBlue, maxStrength;
	private final Color minColor, maxColor;
	private final ItemStack result;

	public AssemblyRecipe(ItemStack result, int minRed, int minGreen, int minBlue, int minStrength, int maxRed, int maxGreen, int maxBlue, int maxStrength, Object... items) {
		this.result = result;
		this.minRed = Math.min(minRed, maxRed);
		this.maxRed = Math.max(maxRed, minRed);
		this.minGreen = Math.min(minGreen, maxGreen);
		this.maxGreen = Math.max(maxGreen, minGreen);
		this.minBlue = Math.min(minBlue, maxBlue);
		this.maxBlue = Math.max(maxBlue, minBlue);
		this.minStrength = Math.min(minStrength, maxStrength);
		this.maxStrength = Math.max(maxStrength, minStrength);
		this.minColor = new Color(this.minRed, this.minGreen, this.minBlue, Math.min(this.minStrength, 255));
		this.maxColor = new Color(this.maxRed, this.maxGreen, this.maxBlue, Math.min(this.maxStrength, 255));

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
			} else if (obj instanceof OreDictEntryWithAmount entry) {
				Ingredient ingredient = Ingredient.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getOrThrow(tag(entry.oreDictName)));
				for (int i = 0; i < entry.amount; i++) this.recipe.add(ingredient);
			} else if (obj instanceof String name) {
				this.recipe.add(Ingredient.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getOrThrow(tag(name))));
			}
		}
	}

	public AssemblyRecipe(ItemStack result, Color one, Color two, Object... items) {
		this(result, one.getRed(), one.getGreen(), one.getBlue(), one.getAlpha(), two.getRed(), two.getGreen(), two.getBlue(), two.getAlpha(), items);
	}

	/**
	 * Resolves a 1.12 ore-dictionary style name to an item tag. CamelCase vanilla-material names
	 * ({@code ingotIron}, {@code gemDiamond}, {@code dustRedstone}, {@code blockIron}, ...) map to the
	 * standard {@code c:} tags; anything else is treated as a mod tag under {@code refraction:}.
	 */
	public static TagKey<Item> tag(String name) {
		String forge;
		if (name.equals("enderpearl")) {
			forge = "ender_pearls";
		} else {
			java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(ingot|dust|gem|nugget|ore|block)([A-Z].*)$").matcher(name);
			if (m.matches()) {
				String material = m.group(2).toLowerCase(java.util.Locale.ROOT);
				forge = (m.group(1).equals("block") ? "storage_blocks" : m.group(1) + "s") + "/" + material;
			} else {
				forge = null;
			}
		}
		if (forge != null)
			return ItemTags.create(Identifier.fromNamespaceAndPath("c", forge));
		return ItemTags.create(Identifier.fromNamespaceAndPath(com.teamwizardry.refraction.api.Constants.MOD_ID, name.toLowerCase(java.util.Locale.ROOT)));
	}

	public List<Ingredient> getRecipe() {
		return recipe;
	}

	public Color getMinColor() {
		return minColor;
	}

	public Color getMaxColor() {
		return maxColor;
	}

	public ItemStack getResult() {
		return result;
	}

	@Override
	public boolean canAccept(Color color, RefractionItemHandler items) {
		return recipe.size() == CapsUtils.getOccupiedSlotCount(items) &&
				color.getRed() <= maxRed &&
				color.getRed() >= minRed &&
				color.getGreen() <= maxGreen &&
				color.getGreen() >= minGreen &&
				color.getBlue() <= maxBlue &&
				color.getBlue() >= minBlue &&
				color.getAlpha() <= maxStrength &&
				color.getAlpha() >= minStrength &&
				Utils.matchIngredients(CapsUtils.getListOfItems(items), recipe);
	}

	@Override
	public boolean tick(Color color, RefractionItemHandler items, RefractionItemHandler output, int ticks) {
		if (ticks >= 200) {
			CapsUtils.clearInventory(items);
			output.setStackInSlot(0, result.copy());
			return false;
		}
		return true;
	}

	@Override
	public boolean canEditItems(RefractionItemHandler items, RefractionItemHandler output, int ticks) {
		return false;
	}
}
