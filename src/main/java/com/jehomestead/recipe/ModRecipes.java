package com.jehomestead.recipe;

import com.jehomestead.JEHomestead;

import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;

public final class ModRecipes {
	public static final RecipeType<CuttingRecipe> CUTTING = type("cutting");
	public static final RecipeSerializer<CuttingRecipe> CUTTING_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
			JEHomestead.id("cutting"), new RecipeSerializer<>(
					SingleItemRecipe.simpleMapCodec(CuttingRecipe::new), SingleItemRecipe.simpleStreamCodec(CuttingRecipe::new)));

	public static final RecipeType<BlendingRecipe> BLENDING = type("blending");
	public static final RecipeSerializer<BlendingRecipe> BLENDING_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
			JEHomestead.id("blending"), new RecipeSerializer<>(BlendingRecipe.MAP_CODEC, BlendingRecipe.STREAM_CODEC));

	public static final RecipeType<BatchRecipe> BAKING = type("baking");
	public static final RecipeSerializer<BatchRecipe> BAKING_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
			JEHomestead.id("baking"), new RecipeSerializer<>(BatchRecipe.Kind.BAKING.codec(), BatchRecipe.STREAM_CODEC));

	public static final RecipeType<BatchRecipe> COOKING = type("cooking");
	public static final RecipeSerializer<BatchRecipe> COOKING_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
			JEHomestead.id("cooking"), new RecipeSerializer<>(BatchRecipe.Kind.COOKING.codec(), BatchRecipe.STREAM_CODEC));

	private ModRecipes() {
	}

	/** Loads this class, which registers everything above, and sends the recipes to clients. */
	public static void initialize() {
		RecipeSynchronization.synchronizeRecipeSerializer(CUTTING_SERIALIZER);
		RecipeSynchronization.synchronizeRecipeSerializer(BLENDING_SERIALIZER);
		RecipeSynchronization.synchronizeRecipeSerializer(BAKING_SERIALIZER);
		RecipeSynchronization.synchronizeRecipeSerializer(COOKING_SERIALIZER);
	}

	private static <T extends Recipe<?>> RecipeType<T> type(String name) {
		return Registry.register(BuiltInRegistries.RECIPE_TYPE, JEHomestead.id(name), new RecipeType<T>() {
			@Override
			public String toString() {
				return name;
			}
		});
	}
}
