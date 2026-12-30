package com.jeconfections.recipe;

import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Turns one item on a cutting board into its pieces. */
public class CuttingRecipe extends SingleItemRecipe {
	public CuttingRecipe(Recipe.CommonInfo commonInfo, Ingredient ingredient, ItemStackTemplate result) {
		super(commonInfo, ingredient, result);
	}

	/** Works on both sides, since the server sends these recipes to clients. */
	public static Optional<RecipeHolder<CuttingRecipe>> find(Level level, ItemStack stack) {
		if (stack.isEmpty()) {
			return Optional.empty();
		}

		SingleRecipeInput input = new SingleRecipeInput(stack);
		return level instanceof ServerLevel server
				? server.recipeAccess().getRecipeFor(ModRecipes.CUTTING, input, level)
				: level.recipeAccess().getSynchronizedRecipes().getFirstMatch(ModRecipes.CUTTING, input, level);
	}

	@Override
	public RecipeSerializer<CuttingRecipe> getSerializer() {
		return ModRecipes.CUTTING_SERIALIZER;
	}

	@Override
	public RecipeType<CuttingRecipe> getType() {
		return ModRecipes.CUTTING;
	}

	@Override
	public String group() {
		return "";
	}

	/** Keeps it out of the recipe book, which has no page for cutting boards. */
	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.STONECUTTER;
	}
}
