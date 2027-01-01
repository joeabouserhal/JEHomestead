package com.jehomestead.client.jei;

import com.jehomestead.block.ModBlocks;
import java.util.Locale;

import com.jehomestead.recipe.BatchRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;

/** What each recipe of the baker's oven or the cooking station needs. */
class BatchPage extends AbstractRecipeCategory<RecipeHolder<BatchRecipe>> {
	private final int arrow;

	BatchPage(IGuiHelper helper, IRecipeHolderType<BatchRecipe> type, BatchRecipe.Kind kind, Item station) {
		super(type, title(kind), helper.createDrawableItemLike(station), 68 + kind.maxIngredients * 18, 28);
		arrow = 9 + kind.maxIngredients * 18;
	}

	static Component title(BatchRecipe.Kind kind) {
		return Component.translatable("jehomestead.jei." + kind.name().toLowerCase(Locale.ROOT));
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<BatchRecipe> recipe, IFocusGroup focuses) {
		for (int i = 0; i < recipe.value().ingredients().size(); i++) {
			BatchRecipe.Portion portion = recipe.value().ingredients().get(i);
			builder.addInputSlot(3 + i * 18, 6).setStandardSlotBackground().addItemStacks(portion.stacks())
					.addItemStacks(portion.substitutes().stream().flatMap(substitute -> substitute.stacks(portion.count()).stream()).toList());
		}

		builder.addOutputSlot(arrow + 36, 6).setOutputSlotBackground().add(recipe.value().result());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<BatchRecipe> recipe, IFocusGroup focuses) {
		(recipe.value().time() > 0 ? builder.addAnimatedRecipeArrow(recipe.value().time()) : builder.addRecipeArrow()).setPosition(arrow, 6);
	}
}
