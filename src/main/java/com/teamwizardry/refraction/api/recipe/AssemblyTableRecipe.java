package com.teamwizardry.refraction.api.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.init.recipies.ModRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import com.teamwizardry.refraction.common.caps.RefractionItemHandler;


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
 * {@link RecipeInput} carries — so it keeps implementing {@link IAssemblyBehavior} and the tile calls
 * {@link #canAccept} directly. That also keeps the old code-registered
 * {@link AssemblyBehaviors} path alive for addons.</p>
 *
 * <p>Ingredients are unordered and one-per-slot: a recipe of n ingredients needs exactly n occupied
 * slots. The 1.20.1 {@code count} shorthand is gone; repeat the ingredient entry instead.</p>
 */
public class AssemblyTableRecipe implements Recipe<RecipeInput>, IAssemblyBehavior {

	/** Ticks a craft takes once the table has locked onto a recipe. */
	public static final int DEFAULT_TIME = 200;

	public static final Codec<Color> COLOR_CODEC = Codec.INT.listOf().comapFlatMap(
			list -> list.size() == 4
					? DataResult.success(new Color(list.get(0), list.get(1), list.get(2), list.get(3)))
					: DataResult.error(() -> "Color must be [red, green, blue, strength]"),
			color -> List.of(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()));

	private final List<Ingredient> ingredients;
	/** Result parsed from a data pack; kept as a template until item components are available. */
	private final ItemStackTemplate resultTemplate;
	/** Result supplied in code (already-built stack). */
	private final ItemStack resultOverride;
	private final int minRed, minGreen, minBlue, minStrength;
	private final int maxRed, maxGreen, maxBlue, maxStrength;
	/** When true the result is stamped with the beam's colour under the {@code color} data key. */
	private final boolean colorFromBeam;
	private final int time;

	public AssemblyTableRecipe(List<Ingredient> ingredients, ItemStack result,
							   Color min, Color max, boolean colorFromBeam, int time) {
		this(ingredients, result, null, min, max, colorFromBeam, time);
	}

	private AssemblyTableRecipe(List<Ingredient> ingredients, ItemStackTemplate resultTemplate,
								Color min, Color max, boolean colorFromBeam, int time) {
		this(ingredients, null, resultTemplate, min, max, colorFromBeam, time);
	}

	private AssemblyTableRecipe(List<Ingredient> ingredients, ItemStack resultOverride, ItemStackTemplate resultTemplate,
								Color min, Color max, boolean colorFromBeam, int time) {
		this.ingredients = List.copyOf(ingredients);
		this.resultOverride = resultOverride;
		this.resultTemplate = resultTemplate;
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
		return resultOverride != null ? resultOverride : resultTemplate.create();
	}

	public boolean isColorFromBeam() {
		return colorFromBeam;
	}

	// ─── IAssemblyBehavior: what the table actually calls ──────────────────────

	@Override
	public boolean canAccept(Color color, RefractionItemHandler items) {
		return ingredients.size() == CapsUtils.getOccupiedSlotCount(items)
				&& color.getRed() >= minRed && color.getRed() <= maxRed
				&& color.getGreen() >= minGreen && color.getGreen() <= maxGreen
				&& color.getBlue() >= minBlue && color.getBlue() <= maxBlue
				&& color.getAlpha() >= minStrength && color.getAlpha() <= maxStrength
				&& Utils.matchIngredients(CapsUtils.getListOfItems(items), ingredients);
	}

	@Override
	public boolean tick(Color color, RefractionItemHandler items, RefractionItemHandler output, int ticks) {
		if (ticks < time) return true;
		CapsUtils.clearInventory(items);
		ItemStack crafted = getResult().copy();
		if (colorFromBeam) com.teamwizardry.refraction.api.ItemData.putInt(crafted, "color", color.getRGB());
		output.setStackInSlot(0, crafted);
		return false;
	}

	@Override
	public boolean canEditItems(RefractionItemHandler items, RefractionItemHandler output, int ticks) {
		return false;
	}

	// ─── Recipe: present for datapacks and scripting, unused by the table ──

	/** Always false: a table match depends on the beam colour, so {@link #canAccept} decides. */
	@Override
	public boolean matches(@Nonnull RecipeInput input, @Nonnull Level level) {
		return false;
	}

	@Nonnull
	@Override
	public ItemStack assemble(@Nonnull RecipeInput input) {
		return getResult().copy();
	}

	@Nonnull
	@Override
	public RecipeSerializer<? extends Recipe<RecipeInput>> getSerializer() {
		return ModRecipes.ASSEMBLY_SERIALIZER.get();
	}

	@Nonnull
	@Override
	public RecipeType<? extends Recipe<RecipeInput>> getType() {
		return ModRecipes.ASSEMBLY_TYPE.get();
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public boolean showNotification() {
		return true;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_MISC;
	}

	// ─── Serialization ─────────────────────────────────────────────────────────

	public static final MapCodec<AssemblyTableRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
			Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.resultTemplate != null ? recipe.resultTemplate : ItemStackTemplate.fromStack(recipe.resultOverride)),
			COLOR_CODEC.optionalFieldOf("min_color", new Color(0, 0, 0, 0)).forGetter(AssemblyTableRecipe::getMinColor),
			COLOR_CODEC.optionalFieldOf("max_color", new Color(255, 255, 255, 255)).forGetter(AssemblyTableRecipe::getMaxColor),
			Codec.BOOL.optionalFieldOf("color_from_beam", false).forGetter(recipe -> recipe.colorFromBeam),
			Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(recipe -> recipe.time)
	).apply(inst, AssemblyTableRecipe::new));

	/** Ingredient list, result, min colour, max colour, colour-from-beam, craft time. */
	public static final StreamCodec<RegistryFriendlyByteBuf, AssemblyTableRecipe> STREAM_CODEC = StreamCodec.of(
			(buf, recipe) -> {
				buf.writeVarInt(recipe.ingredients.size());
				for (Ingredient ingredient : recipe.ingredients)
					Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient);
				ItemStackTemplate.STREAM_CODEC.encode(buf, recipe.resultTemplate != null ? recipe.resultTemplate : ItemStackTemplate.fromStack(recipe.resultOverride));
				buf.writeInt(recipe.getMinColor().getRGB());
				buf.writeInt(recipe.getMaxColor().getRGB());
				buf.writeBoolean(recipe.colorFromBeam);
				buf.writeVarInt(recipe.time);
			},
			buf -> {
				int size = buf.readVarInt();
				List<Ingredient> ingredients = new ArrayList<>(size);
				for (int i = 0; i < size; i++)
					ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
				ItemStackTemplate result = ItemStackTemplate.STREAM_CODEC.decode(buf);
				Color min = new Color(buf.readInt(), true);
				Color max = new Color(buf.readInt(), true);
				boolean colorFromBeam = buf.readBoolean();
				int time = buf.readVarInt();
				return new AssemblyTableRecipe(ingredients, null, result, min, max, colorFromBeam, time);
			});

	public static final RecipeSerializer<AssemblyTableRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	/** Registry name of the result, for logging. */
	@Override
	public String toString() {
		return "AssemblyTableRecipe[" + (resultTemplate != null ? resultTemplate.item().getRegisteredName() : BuiltInRegistries.ITEM.getKey(resultOverride.getItem())) + "]";
	}
}
