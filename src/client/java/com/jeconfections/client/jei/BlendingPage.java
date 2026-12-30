package com.jeconfections.client.jei;

import com.jeconfections.block.BlenderBlockEntity;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.recipe.BlendingRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Laid out like the blender's menu. */
class BlendingPage extends AbstractRecipeCategory<RecipeHolder<BlendingRecipe>> {
	static final String TITLE = "jeconfections.jei.blending";
	static final String ANY_OTHER_MIX = "jeconfections.jei.any_other_mix";

	private static final int WIDTH = 124;
	private static final int TEXT_COLOR = 0xFF808080;

	BlendingPage(IGuiHelper helper) {
		super(JeiPages.BLENDING, Component.translatable(TITLE), helper.createDrawableItemLike(ModBlocks.BLENDER_ITEM), WIDTH, 60);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<BlendingRecipe> recipe, IFocusGroup focuses) {
		// In the order of the blender's slots, which JEI's + button relies on.
		for (int slot = 0; slot < BlenderBlockEntity.FRUITS; slot++) {
			builder.addInputSlot(5 + slot * 18, 3).setStandardSlotBackground().add(recipe.value().ingredients().get(slot));
		}

		builder.addInputSlot(23, 29).setStandardSlotBackground().add(Items.GLASS_BOTTLE);
		builder.addOutputSlot(99, 16).setOutputSlotBackground().add(recipe.value().result());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<BlendingRecipe> recipe, IFocusGroup focuses) {
		builder.addAnimatedRecipeArrow(BlenderBlockEntity.BLENDING_TIME).setPosition(64, 16);

		if (recipe.value().fallback()) {
			builder.addText(Component.translatable(ANY_OTHER_MIX), WIDTH - 5, 10).setPosition(5, 50).setColor(TEXT_COLOR);
		}
	}
}
