package com.jehomestead.client.jei;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.recipe.BakingRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

/** What each recipe of the baker's oven needs. */
class BakingPage extends AbstractRecipeCategory<RecipeHolder<BakingRecipe>> {
	static final String TITLE = "jehomestead.jei.baking";

	BakingPage(IGuiHelper helper) {
		super(JeiPages.BAKING, Component.translatable(TITLE), helper.createDrawableItemLike(ModBlocks.BAKERS_OVEN_ITEM), 158, 28);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<BakingRecipe> recipe, IFocusGroup focuses) {
		for (int i = 0; i < recipe.value().ingredients().size(); i++) {
			builder.addInputSlot(3 + i * 18, 6).setStandardSlotBackground().addItemStacks(recipe.value().ingredients().get(i).stacks());
		}

		builder.addOutputSlot(135, 6).setOutputSlotBackground().add(recipe.value().result());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<BakingRecipe> recipe, IFocusGroup focuses) {
		builder.addAnimatedRecipeArrow(recipe.value().time()).setPosition(99, 6);
	}
}
