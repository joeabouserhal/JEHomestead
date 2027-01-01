package com.jehomestead.client.jei;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.jehomestead.block.Furniture;
import com.jehomestead.block.ModBlocks;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.runtime.IIngredientManager;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One piece, with all woods in turn, and all stones if it is a counter with a stone top. */
class FurniturePage extends AbstractRecipeCategory<Furniture.Piece> {
	private final IIngredientManager ingredients;

	FurniturePage(IGuiHelper helper, IIngredientManager ingredients) {
		super(JeiPages.FURNITURE, Component.translatable("jehomestead.jei.furniture"), helper.createDrawableItemLike(ModBlocks.FURNITURE_WORKBENCH_ITEM), 136, 26);
		this.ingredients = ingredients;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Furniture.Piece piece, IFocusGroup focuses) {
		List<Furniture.Make> makes = piece.makes();
		List<List<ItemStack>> costSlots = piece.costSlots();
		List<IRecipeSlotBuilder> costs = IntStream.range(0, costSlots.size()).mapToObj(cost -> builder.addInputSlot(1 + cost * 18, 5)
				.setStandardSlotBackground().addOptionalTypedIngredients(costSlots.get(cost).stream().map(this::typed).toList())).toList();
		IRecipeSlotBuilder result = builder.addOutputSlot(115, 5).setOutputSlotBackground().addItemStacks(makes.stream().map(Furniture.Make::result).toList());
		// Only slots with one entry for each make can be linked, and not those that take any wood or egg.
		IIngredientAcceptor<?>[] slots = Stream.concat(IntStream.range(0, costs.size()).filter(cost -> costSlots.get(cost).size() == makes.size()).mapToObj(costs::get),
				Stream.of(result)).toArray(IIngredientAcceptor[]::new);

		if (slots.length > 1) {
			builder.createFocusLink(slots);
		}
	}

	/** Empty where a piece needs nothing in a slot, so that all slots keep changing together. */
	private Optional<ITypedIngredient<?>> typed(ItemStack stack) {
		return stack.isEmpty() ? Optional.empty() : ingredients.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).map(Function.identity());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, Furniture.Piece piece, IFocusGroup focuses) {
		builder.addRecipeArrow().setPosition(80, 5);
	}
}
