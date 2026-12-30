package com.jeconfections.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.jeconfections.block.ModBlocks;
import com.jeconfections.item.ModItems;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

public class ModRecipeProvider extends FabricRecipeProvider {
	public ModRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries,
			BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
		return new Recipes(recipes, advancements);
	}

	@Override
	public String getName() {
		return "JEConfections Recipes";
	}

	private static class Recipes extends RecipeProvider {
		// Same values as vanilla's cooked chicken.
		private static final float EXPERIENCE = 0.35F;
		private static final int FURNACE_TIME = 200;
		private static final int SMOKER_TIME = 200;
		private static final int CAMPFIRE_TIME = 600;

		Recipes(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
			super(recipes, advancements);
		}

		@Override
		public void buildRecipes() {
			ingredients();
			cooked();
			toasts();
			sandwich(ModItems.FRIED_EGG_SANDWICH, ModItems.FRIED_EGG);
			sandwich(ModItems.CHICKEN_SANDWICH, Items.COOKED_CHICKEN);
			sandwich(ModItems.STEAK_SANDWICH, Items.COOKED_BEEF);
			sandwich(ModItems.PORK_SANDWICH, Items.COOKED_PORKCHOP);
			sandwich(ModItems.CHEESE_SANDWICH, ModItems.CHEESE);
			plate();
		}

		private void ingredients() {
			shapeless(RecipeCategory.FOOD, ModItems.BREAD_SLICE, 2)
					.requires(Items.BREAD)
					.unlockedBy(getHasName(Items.BREAD), has(Items.BREAD))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BUTTER, 2)
					.requires(Items.MILK_BUCKET)
					.unlockedBy(getHasName(Items.MILK_BUCKET), has(Items.MILK_BUCKET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHEESE, 3)
					.requires(Items.MILK_BUCKET)
					.requires(Items.BROWN_MUSHROOM)
					.unlockedBy(getHasName(Items.MILK_BUCKET), has(Items.MILK_BUCKET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.SWEET_BERRY_JAM)
					.requires(Items.SWEET_BERRIES, 3)
					.requires(Items.SUGAR)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(Items.SWEET_BERRIES), has(Items.SWEET_BERRIES))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RAW_FRIES)
					.requires(Items.POTATO)
					.unlockedBy(getHasName(Items.POTATO), has(Items.POTATO))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RAW_HASH_BROWN, 2)
					.requires(Items.POTATO, 2)
					.requires(ModItems.BUTTER)
					.unlockedBy(getHasName(ModItems.BUTTER), has(ModItems.BUTTER))
					.save(output);
		}

		private void cooked() {
			cook(tag(ItemTags.EGGS), "has_egg", has(ItemTags.EGGS), ModItems.FRIED_EGG);
			cook(ModItems.BREAD_SLICE, ModItems.TOAST);
			cook(ModItems.RAW_FRIES, ModItems.FRIES);
			cook(ModItems.RAW_HASH_BROWN, ModItems.HASH_BROWN);
			cook(ModItems.CHEESE_SANDWICH, ModItems.GRILLED_CHEESE);
		}

		private void toasts() {
			shapeless(RecipeCategory.FOOD, ModItems.BUTTERED_TOAST)
					.requires(ModItems.TOAST)
					.requires(ModItems.BUTTER)
					.unlockedBy(getHasName(ModItems.TOAST), has(ModItems.TOAST))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.JAM_ON_TOAST, 3)
					.requires(ModItems.TOAST, 3)
					.requires(ModItems.SWEET_BERRY_JAM)
					.unlockedBy(getHasName(ModItems.SWEET_BERRY_JAM), has(ModItems.SWEET_BERRY_JAM))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.EGG_ON_TOAST)
					.requires(ModItems.TOAST)
					.requires(ModItems.FRIED_EGG)
					.unlockedBy(getHasName(ModItems.TOAST), has(ModItems.TOAST))
					.save(output);
		}

		private void plate() {
			shaped(RecipeCategory.DECORATIONS, ModBlocks.PLATE_ITEM, 2)
					.define('M', Items.BONE_MEAL)
					.define('B', Items.BRICK)
					.pattern(" M ")
					.pattern("BBB")
					.unlockedBy(getHasName(Items.BRICK), has(Items.BRICK))
					.save(output);
		}

		private void sandwich(ItemLike result, ItemLike filling) {
			shaped(RecipeCategory.FOOD, result)
					.define('B', ModItems.BREAD_SLICE)
					.define('F', filling)
					.pattern("B")
					.pattern("F")
					.pattern("B")
					.unlockedBy(getHasName(ModItems.BREAD_SLICE), has(ModItems.BREAD_SLICE))
					.save(output);
		}

		private void cook(ItemLike input, ItemLike result) {
			cook(Ingredient.of(input), getHasName(input), has(input), result);
		}

		/** Adds the furnace, smoker and campfire recipes for one cooked food. */
		private void cook(Ingredient input, String criterionName, Criterion<?> criterion, ItemLike result) {
			String name = "jeconfections:" + getItemName(result);
			SimpleCookingRecipeBuilder.smelting(input, RecipeCategory.FOOD, CookingBookCategory.FOOD, result, EXPERIENCE, FURNACE_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output);
			SimpleCookingRecipeBuilder.smoking(input, RecipeCategory.FOOD, result, EXPERIENCE, SMOKER_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output, name + "_from_smoking");
			SimpleCookingRecipeBuilder.campfireCooking(input, RecipeCategory.FOOD, result, EXPERIENCE, CAMPFIRE_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output, name + "_from_campfire_cooking");
		}
	}
}
