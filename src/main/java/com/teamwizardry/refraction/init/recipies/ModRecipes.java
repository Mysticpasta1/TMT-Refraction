package com.teamwizardry.refraction.init.recipies;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.recipe.AssemblyTableRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipes {

	public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
			DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Constants.MOD_ID);

	public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
			DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, Constants.MOD_ID);

	public static final RegistryObject<RecipeSerializer<RecipeScrewDriver>> SCREW_DRIVER =
			RECIPE_SERIALIZERS.register("screw_driver", () -> RecipeScrewDriver.SERIALIZER);

	/**
	 * Assembly Table recipes live in {@code data/<pack>/recipes/} like any other recipe. That is what
	 * lets recipe packs, KubeJS and CraftTweaker see them without this mod depending on any of them.
	 */
	public static final RegistryObject<RecipeSerializer<AssemblyTableRecipe>> ASSEMBLY_SERIALIZER =
			RECIPE_SERIALIZERS.register("assembly", AssemblyTableRecipe.Serializer::new);

	public static final RegistryObject<RecipeType<AssemblyTableRecipe>> ASSEMBLY_TYPE =
			RECIPE_TYPES.register("assembly", () -> new RecipeType<>() {
				@Override
				public String toString() {
					return new ResourceLocation(Constants.MOD_ID, "assembly").toString();
				}
			});

	private ModRecipes() {
	}
}
