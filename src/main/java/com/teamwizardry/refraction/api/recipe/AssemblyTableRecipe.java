package com.teamwizardry.refraction.api.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.init.recipies.ModRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * A data-driven Assembly Table recipe: a bag of ingredients, a beam-colour box the table's summed
 * output beam must fall inside, and a result.
 *
 * <p>This is a real {@link Recipe} so recipe packs, KubeJS and CraftTweaker can all see it. The
 * table does not use {@link #matches}, though — matching needs the beam colour, which no
 * {@link Container} carries — so it keeps implementing {@link IAssemblyBehavior} and the tile calls
 * {@link #canAccept} directly. That also keeps the old code-registered
 * {@link AssemblyBehaviors} path alive for addons.</p>
 *
 * <p>Ingredients are unordered and one-per-slot: a recipe of n ingredients needs exactly n occupied
 * slots. {@code count} on an ingredient is shorthand for repeating it.</p>
 */
public class AssemblyTableRecipe implements Recipe<Container>, IAssemblyBehavior {

	/** Ticks a craft takes once the table has locked onto a recipe. */
	public static final int DEFAULT_TIME = 200;

	private final ResourceLocation id;
	private final List<Ingredient> ingredients;
	private final ItemStack result;
	private final int minRed, minGreen, minBlue, minStrength;
	private final int maxRed, maxGreen, maxBlue, maxStrength;
	/** When true the result is stamped with the beam's colour under the {@code color} NBT key. */
	private final boolean colorFromBeam;
	private final int time;

	public AssemblyTableRecipe(ResourceLocation id, List<Ingredient> ingredients, ItemStack result,
							   Color min, Color max, boolean colorFromBeam, int time) {
		this.id = id;
		this.ingredients = List.copyOf(ingredients);
		this.result = result;
		this.minRed = Math.min(min.getRed(), max.getRed());
		this.maxRed = Math.max(min.getRed(), max.getRed());
		this.minGreen = Math.min(min.getGreen(), max.getGreen());
		this.maxGreen = Math.max(min.getGreen(), max.getGreen());
		this.minBlue = Math.min(min.getBlue(), max.getBlue());
		this.maxBlue = Math.max(min.getBlue(), max.getBlue());
		this.minStrength = Math.min(min.getAlpha(), max.getAlpha());
		this.maxStrength = Math.max(min.getAlpha(), max.getAlpha());
		this.colorFromBeam = colorFromBeam;
		this.time = time;
	}

	public Color getMinColor() {
		return new Color(minRed, minGreen, minBlue, minStrength);
	}

	public Color getMaxColor() {
		return new Color(maxRed, maxGreen, maxBlue, maxStrength);
	}

	/** The recipe's inputs, one per occupied table slot. */
	public List<Ingredient> getRecipe() {
		return ingredients;
	}

	public ItemStack getResult() {
		return result;
	}

	public boolean isColorFromBeam() {
		return colorFromBeam;
	}

	// ─── IAssemblyBehavior: what the table actually calls ──────────────────────

	@Override
	public boolean canAccept(Color color, IItemHandler items) {
		return ingredients.size() == CapsUtils.getOccupiedSlotCount(items)
				&& color.getRed() >= minRed && color.getRed() <= maxRed
				&& color.getGreen() >= minGreen && color.getGreen() <= maxGreen
				&& color.getBlue() >= minBlue && color.getBlue() <= maxBlue
				&& color.getAlpha() >= minStrength && color.getAlpha() <= maxStrength
				&& Utils.matchIngredients(CapsUtils.getListOfItems(items), ingredients);
	}

	@Override
	public boolean tick(Color color, IItemHandlerModifiable items, IItemHandlerModifiable output, int ticks) {
		if (ticks < time) return true;
		CapsUtils.clearInventory(items);
		ItemStack crafted = result.copy();
		if (colorFromBeam) crafted.getOrCreateTag().putInt("color", color.getRGB());
		output.setStackInSlot(0, crafted);
		return false;
	}

	@Override
	public boolean canEditItems(IItemHandlerModifiable items, IItemHandlerModifiable output, int ticks) {
		return false;
	}

	// ─── Recipe: present for datapacks, JEI and scripting, unused by the table ──

	/** Always false: a table match depends on the beam colour, so {@link #canAccept} decides. */
	@Override
	public boolean matches(@Nonnull Container container, @Nonnull Level level) {
		return false;
	}

	@Nonnull
	@Override
	public ItemStack assemble(@Nonnull Container container, @Nonnull net.minecraft.core.RegistryAccess access) {
		return result.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Nonnull
	@Override
	public ItemStack getResultItem(@Nonnull net.minecraft.core.RegistryAccess access) {
		return result;
	}

	@Nonnull
	@Override
	public net.minecraft.core.NonNullList<Ingredient> getIngredients() {
		net.minecraft.core.NonNullList<Ingredient> list = net.minecraft.core.NonNullList.create();
		list.addAll(ingredients);
		return list;
	}

	@Nonnull
	@Override
	public ResourceLocation getId() {
		return id;
	}

	@Nonnull
	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.ASSEMBLY_SERIALIZER.get();
	}

	@Nonnull
	@Override
	public RecipeType<?> getType() {
		return ModRecipes.ASSEMBLY_TYPE.get();
	}

	// ─── Serialization ─────────────────────────────────────────────────────────

	public static class Serializer implements RecipeSerializer<AssemblyTableRecipe> {

		/** {@code [r, g, b, strength]}, each 0-255. */
		private static Color readColor(JsonObject json, String key, Color fallback) {
			if (!json.has(key)) return fallback;
			JsonArray array = GsonHelper.getAsJsonArray(json, key);
			if (array.size() != 4)
				throw new com.google.gson.JsonSyntaxException(key + " must be [red, green, blue, strength]");
			return new Color(array.get(0).getAsInt(), array.get(1).getAsInt(),
					array.get(2).getAsInt(), array.get(3).getAsInt());
		}

		@Nonnull
		@Override
		public AssemblyTableRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
			List<Ingredient> ingredients = new ArrayList<>();
			for (JsonElement element : GsonHelper.getAsJsonArray(json, "ingredients")) {
				JsonObject entry = element.getAsJsonObject();
				// "count" repeats an ingredient; the table wants one item per slot.
				int count = GsonHelper.getAsInt(entry, "count", 1);
				Ingredient ingredient = Ingredient.fromJson(entry, false);
				if (ingredient.isEmpty())
					throw new com.google.gson.JsonSyntaxException("Empty ingredient in " + id);
				for (int i = 0; i < count; i++) ingredients.add(ingredient);
			}
			if (ingredients.isEmpty())
				throw new com.google.gson.JsonSyntaxException("Assembly recipe " + id + " has no ingredients");

			ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true, true);
			boolean colorFromBeam = GsonHelper.getAsBoolean(json, "color_from_beam", false);
			// A colour-consuming recipe accepts any beam; it copies whatever colour it is given.
			Color min = readColor(json, "min_color", new Color(0, 0, 0, 0));
			Color max = readColor(json, "max_color", new Color(255, 255, 255, 255));
			int time = GsonHelper.getAsInt(json, "time", DEFAULT_TIME);
			return new AssemblyTableRecipe(id, ingredients, result, min, max, colorFromBeam, time);
		}

		@Override
		public AssemblyTableRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
			int size = buf.readVarInt();
			List<Ingredient> ingredients = new ArrayList<>(size);
			for (int i = 0; i < size; i++) ingredients.add(Ingredient.fromNetwork(buf));
			ItemStack result = buf.readItem();
			Color min = new Color(buf.readInt(), true);
			Color max = new Color(buf.readInt(), true);
			boolean colorFromBeam = buf.readBoolean();
			int time = buf.readVarInt();
			return new AssemblyTableRecipe(id, ingredients, result, min, max, colorFromBeam, time);
		}

		@Override
		public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull AssemblyTableRecipe recipe) {
			buf.writeVarInt(recipe.ingredients.size());
			for (Ingredient ingredient : recipe.ingredients) ingredient.toNetwork(buf);
			buf.writeItem(recipe.result);
			buf.writeInt(recipe.getMinColor().getRGB());
			buf.writeInt(recipe.getMaxColor().getRGB());
			buf.writeBoolean(recipe.colorFromBeam);
			buf.writeVarInt(recipe.time);
		}
	}

	/** Registry name of the result, for logging and JEI grouping. */
	@Override
	public String toString() {
		return "AssemblyTableRecipe[" + id + " -> " + ForgeRegistries.ITEMS.getKey(result.getItem()) + "]";
	}
}
