package com.teamwizardry.refraction.client.jei;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.recipe.AssemblyTableRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

public class AssemblyTableRecipeCategory implements IRecipeCategory<AssemblyTableRecipe> {

	private final IDrawable background;

	public AssemblyTableRecipeCategory(IGuiHelper guiHelper) {
		background = guiHelper.createBlankDrawable(180, 140);
	}

	@Nonnull
	@Override
	public RecipeType<AssemblyTableRecipe> getRecipeType() {
		return JEIRefractionPlugin.ASSEMBLY_TYPE;
	}

	@Nonnull
	@Override
	public Component getTitle() {
		return Component.translatable(Constants.MOD_ID + ".jei.assembly_table");
	}

	@Nonnull
	@Override
	public IDrawable getBackground() {
		return background;
	}

	@Override
	public IDrawable getIcon() {
		return null;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, AssemblyTableRecipe recipe, IFocusGroup focuses) {
		List<Ingredient> inputs = recipe.getRecipe();
		double slice = 2 * Math.PI / inputs.size();
		for (int i = 0; i < inputs.size(); i++) {
			double angle = slice * i;
			int newX = (int) (82 + 50 * Math.cos(angle));
			int newY = (int) (51 + 50 * Math.sin(angle));
			builder.addSlot(RecipeIngredientRole.INPUT, newX, newY).addIngredients(inputs.get(i));
		}
		builder.addSlot(RecipeIngredientRole.OUTPUT, 82, 51).addItemStack(recipe.getResult());
	}

	@Override
	public void draw(AssemblyTableRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
		Font font = Minecraft.getInstance().font;
		Color min = recipe.getMinColor();
		Color max = recipe.getMaxColor();

		int y = 118;
		// Swatch of the representative (max) colour.
		guiGraphics.fill(4, y, 20, y + 16, 0xFF000000 | (max.getRGB() & 0xFFFFFF));
		guiGraphics.renderOutline(4, y, 16, 16, 0xFF555555);

		int tx = 26;
		guiGraphics.drawString(font, Component.translatable("jei." + Constants.MOD_ID + ".color_range",
				String.format("#%06X", min.getRGB() & 0xFFFFFF), String.format("#%06X", max.getRGB() & 0xFFFFFF)), tx, y + 1, 0x404040, false);
		guiGraphics.drawString(font, Component.translatable("jei." + Constants.MOD_ID + ".strength",
				min.getAlpha(), max.getAlpha()), tx, y + 12, 0x404040, false);
	}
}
