package com.jehomestead.client.jei;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.jehomestead.block.Furniture;
import com.jehomestead.block.ModBlocks;

import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One piece, with all woods in turn, and all stones if it is a counter with a stone top. */
class FurniturePage extends AbstractRecipeCategory<Furniture.Piece> {
	FurniturePage(IGuiHelper helper) {
		super(JeiPages.FURNITURE, Component.translatable("jehomestead.jei.furniture"), helper.createDrawableItemLike(ModBlocks.FURNITURE_WORKBENCH_ITEM), 136, 26);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Furniture.Piece piece, IFocusGroup focuses) {
		List<Furniture.Make> makes = piece.makes();
		Stream<IRecipeSlotBuilder> costs = IntStream.range(0, makes.getFirst().costs().size()).mapToObj(cost -> builder.addInputSlot(1 + cost * 18, 5)
				.setStandardSlotBackground().addItemStacks(makes.stream().flatMap(make -> make.costs().get(cost).stacks().stream()).toList()));
		IRecipeSlotBuilder result = builder.addOutputSlot(115, 5).setOutputSlotBackground().addItemStacks(makes.stream().map(Furniture.Make::result).toList());
		IIngredientAcceptor<?>[] slots = Stream.concat(costs, Stream.of(result)).toArray(IIngredientAcceptor[]::new);

		// Only slots with one entry for each wood can be linked.
		if (makes.size() > 1) {
			builder.createFocusLink(slots);
		}
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, Furniture.Piece piece, IFocusGroup focuses) {
		builder.addRecipeArrow().setPosition(80, 5);
	}
}
