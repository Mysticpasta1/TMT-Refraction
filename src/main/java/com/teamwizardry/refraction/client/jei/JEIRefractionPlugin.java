package com.teamwizardry.refraction.client.jei;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.recipe.AssemblyBehaviors;
import com.teamwizardry.refraction.api.recipe.AssemblyTableRecipe;
import com.teamwizardry.refraction.api.recipe.IAssemblyBehavior;
import com.teamwizardry.refraction.init.recipies.ModRecipes;
import com.teamwizardry.refraction.init.ModBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

@JeiPlugin
public class JEIRefractionPlugin implements IModPlugin {

	public static final RecipeType<AssemblyTableRecipe> ASSEMBLY_TYPE =
			RecipeType.create(Constants.MOD_ID, "assembly_table", AssemblyTableRecipe.class);

	@Nonnull
	@Override
	public ResourceLocation getPluginUid() {
		return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "jei_plugin");
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(new AssemblyTableRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		// Data-driven recipes come from the recipe manager, so anything a pack, KubeJS or
		// CraftTweaker adds shows up here too. Code-registered addon behaviours are appended.
		java.util.List<AssemblyTableRecipe> recipes = new java.util.ArrayList<>();
		net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
		if (level != null)
			for (net.minecraft.world.item.crafting.RecipeHolder<AssemblyTableRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.ASSEMBLY_TYPE.get())) recipes.add(holder.value());
		for (IAssemblyBehavior behavior : AssemblyBehaviors.getBehaviors().values())
			if (behavior instanceof AssemblyTableRecipe recipe) recipes.add(recipe);
		registration.addRecipes(ASSEMBLY_TYPE, recipes);

		// Usage notes for blocks whose function isn't obvious from a recipe.
		registration.addIngredientInfo(new ItemStack(ModBlocks.BUILDER.get()),
				mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
				net.minecraft.network.chat.Component.translatable("jei.refraction.builder.info"));
		registration.addIngredientInfo(new ItemStack(ModBlocks.WORMHOLE.get()),
				mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
				net.minecraft.network.chat.Component.translatable("jei.refraction.wormhole.info"));
		registration.addIngredientInfo(new ItemStack(ModBlocks.FRICTION_DRILL.get()),
				mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
				net.minecraft.network.chat.Component.translatable("jei.refraction.friction_drill.info"));
		registration.addIngredientInfo(new ItemStack(ModBlocks.PROJECTOR.get()),
				mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
				net.minecraft.network.chat.Component.translatable("jei.refraction.projector.info"));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.ASSEMBLY_TABLE.get()), ASSEMBLY_TYPE);
	}
}
