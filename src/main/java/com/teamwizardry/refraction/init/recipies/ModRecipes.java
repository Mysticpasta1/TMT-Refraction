package com.teamwizardry.refraction.init.recipies;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.recipe.AssemblyTableRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {

	public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
			DeferredRegister.create(Registries.RECIPE_SERIALIZER, Constants.MOD_ID);

	public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
			DeferredRegister.create(Registries.RECIPE_TYPE, Constants.MOD_ID);

	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RecipeScrewDriver>> SCREW_DRIVER =
			RECIPE_SERIALIZERS.register("screw_driver", () -> RecipeScrewDriver.SERIALIZER);

	/**
	 * Assembly Table recipes live in {@code data/<pack>/recipe/} like any other recipe. That is what
	 * lets recipe packs, KubeJS and the recipe viewer see them without this mod depending on any of them.
	 */
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AssemblyTableRecipe>> ASSEMBLY_SERIALIZER =
			RECIPE_SERIALIZERS.register("assembly", AssemblyTableRecipe.Serializer::new);

	public static final DeferredHolder<RecipeType<?>, RecipeType<AssemblyTableRecipe>> ASSEMBLY_TYPE =
			RECIPE_TYPES.register("assembly", () -> new RecipeType<>() {
				@Override
				public String toString() {
					return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "assembly").toString();
				}
			});

	private ModRecipes() {
	}
}
