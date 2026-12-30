package com.jeconfections.client.jei;

import com.jeconfections.block.CuttingBoardBlock;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.recipe.CuttingRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.ItemStack;

/** Meat, the knife over an arrow, and the pieces. */
class CuttingPage extends AbstractRecipeCategory<RecipeHolder<CuttingRecipe>> {
	static final String TITLE = "jeconfections.jei.cutting";

	CuttingPage(IGuiHelper helper) {
		super(JeiPages.CUTTING, Component.translatable(TITLE), helper.createDrawableItemLike(ModBlocks.CUTTING_BOARD_ITEM), 94, 46);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CuttingRecipe> recipe, IFocusGroup focuses) {
		builder.addInputSlot(5, 25).setStandardSlotBackground().add(recipe.value().input());
		BuiltInRegistries.ITEM.get(CuttingBoardBlock.KNIVES).ifPresent(knives ->
				builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 35, 4).add(Ingredient.of(knives)));
		builder.addOutputSlot(71, 25).setOutputSlotBackground().add(recipe.value().assemble(new SingleRecipeInput(ItemStack.EMPTY)));
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<CuttingRecipe> recipe, IFocusGroup focuses) {
		builder.addRecipeArrow().setPosition(32, 25);
	}
}
