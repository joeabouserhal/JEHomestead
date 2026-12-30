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
			sandwich(ModItems.FISH_SANDWICH, Items.COOKED_COD);
			meals();
			sweets();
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
			shapeless(RecipeCategory.FOOD, ModItems.NETHER_WART_JAM)
					.requires(Items.NETHER_WART, 3)
					.requires(Items.SUGAR)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(Items.NETHER_WART), has(Items.NETHER_WART))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PIE_CRUST, 2)
					.requires(Items.WHEAT, 3)
					.requires(ModItems.BUTTER)
					.unlockedBy(getHasName(ModItems.BUTTER), has(ModItems.BUTTER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PLUM_JAM)
					.requires(ModItems.PLUM, 3)
					.requires(Items.SUGAR)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(ModItems.PLUM), has(ModItems.PLUM))
					.save(output);
		}

		private void cooked() {
			cook(tag(ItemTags.EGGS), "has_egg", has(ItemTags.EGGS), ModItems.FRIED_EGG);
			cook(ModItems.BREAD_SLICE, ModItems.TOAST);
			cook(ModItems.RAW_FRIES, ModItems.FRIES);
			cook(ModItems.RAW_HASH_BROWN, ModItems.HASH_BROWN);
			cook(ModItems.CHEESE_SANDWICH, ModItems.GRILLED_CHEESE);
			cook(Items.CARROT, ModItems.ROASTED_CARROT);
			cook(ModItems.CORN, ModItems.GRILLED_CORN);
			cook(ModItems.PEAR, ModItems.BAKED_PEAR);
			// No furnace recipe: vanilla furnaces turn cactus into green dye.
			cookOverFire(Ingredient.of(Items.CACTUS), getHasName(Items.CACTUS), has(Items.CACTUS), ModItems.GRILLED_CACTUS);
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
			shapeless(RecipeCategory.FOOD, ModItems.MUSHROOMS_ON_TOAST)
					.requires(ModItems.TOAST)
					.requires(ModItems.BUTTER)
					.requires(tag(ItemTags.MUSHROOMS))
					.unlockedBy(getHasName(ModItems.TOAST), has(ModItems.TOAST))
					.save(output);
		}

		private void meals() {
			shapeless(RecipeCategory.FOOD, ModItems.FISH_AND_CHIPS)
					.requires(Items.COOKED_COD)
					.requires(ModItems.FRIES)
					.unlockedBy(getHasName(ModItems.FRIES), has(ModItems.FRIES))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.KELP_ROLL, 2)
					.requires(Items.DRIED_KELP, 2)
					.requires(Ingredient.of(Items.SALMON, Items.TROPICAL_FISH))
					.requires(Items.CARROT)
					.unlockedBy(getHasName(Items.DRIED_KELP), has(Items.DRIED_KELP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MUTTON_SKEWER)
					.requires(Items.COOKED_MUTTON)
					.requires(Items.CARROT)
					.requires(Items.STICK)
					.unlockedBy(getHasName(Items.COOKED_MUTTON), has(Items.COOKED_MUTTON))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FUNGUS_SKEWER)
					.requires(Items.CRIMSON_FUNGUS)
					.requires(Items.WARPED_FUNGUS)
					.requires(Items.STICK)
					.unlockedBy(getHasName(Items.WARPED_FUNGUS), has(Items.WARPED_FUNGUS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.GARDEN_SALAD)
					.requires(Items.CARROT)
					.requires(Items.BEETROOT, 2)
					.requires(Items.DANDELION)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(Items.BEETROOT), has(Items.BEETROOT))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PUMPKIN_SOUP)
					.requires(Items.PUMPKIN)
					.requires(ModItems.BUTTER)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(Items.PUMPKIN), has(Items.PUMPKIN))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RABBIT_POT_PIE)
					.requires(ModItems.PIE_CRUST)
					.requires(Items.COOKED_RABBIT)
					.requires(Items.CARROT)
					.requires(tag(ItemTags.MUSHROOMS))
					.unlockedBy(getHasName(ModItems.PIE_CRUST), has(ModItems.PIE_CRUST))
					.save(output);
			shaped(RecipeCategory.FOOD, ModItems.BLT_SANDWICH)
					.define('B', ModItems.BREAD_SLICE)
					.define('L', ModItems.LETTUCE)
					.define('P', Items.COOKED_PORKCHOP)
					.define('T', ModItems.TOMATO)
					.pattern(" B ")
					.pattern("LPT")
					.pattern(" B ")
					.unlockedBy(getHasName(ModItems.LETTUCE), has(ModItems.LETTUCE))
					.unlockedBy(getHasName(ModItems.TOMATO), has(ModItems.TOMATO))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.STUFFED_PEPPER)
					.requires(ModItems.BELL_PEPPER)
					.requires(Items.COOKED_BEEF)
					.requires(ModItems.CHEESE)
					.unlockedBy(getHasName(ModItems.BELL_PEPPER), has(ModItems.BELL_PEPPER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.VEGETABLE_SKEWER)
					.requires(ModItems.BELL_PEPPER)
					.requires(ModItems.ONION)
					.requires(ModItems.TOMATO)
					.requires(Items.STICK)
					.unlockedBy(getHasName(ModItems.BELL_PEPPER), has(ModItems.BELL_PEPPER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRESH_SALAD)
					.requires(ModItems.LETTUCE)
					.requires(ModItems.TOMATO)
					.requires(ModItems.CUCUMBER)
					.requires(ModItems.ONION)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.LETTUCE), has(ModItems.LETTUCE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRUIT_SALAD)
					.requires(ModItems.PEAR)
					.requires(ModItems.ORANGE)
					.requires(ModItems.BANANA)
					.requires(ModItems.CHERRIES)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.CHERRIES), has(ModItems.CHERRIES))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.TOMATO_SOUP)
					.requires(ModItems.TOMATO, 3)
					.requires(ModItems.ONION)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.TOMATO), has(ModItems.TOMATO))
					.save(output);
		}

		private void sweets() {
			shapeless(RecipeCategory.FOOD, ModItems.APPLE_PIE)
					.requires(ModItems.PIE_CRUST)
					.requires(Items.APPLE, 2)
					.requires(Items.SUGAR)
					.unlockedBy(getHasName(ModItems.PIE_CRUST), has(ModItems.PIE_CRUST))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHORUS_TART)
					.requires(ModItems.PIE_CRUST)
					.requires(Items.POPPED_CHORUS_FRUIT, 2)
					.requires(Items.SUGAR)
					.unlockedBy(getHasName(Items.POPPED_CHORUS_FRUIT), has(Items.POPPED_CHORUS_FRUIT))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PANCAKES, 2)
					.requires(Items.WHEAT, 2)
					.requires(tag(ItemTags.EGGS))
					.requires(Items.MILK_BUCKET)
					.requires(Items.HONEY_BOTTLE)
					.unlockedBy(getHasName(Items.HONEY_BOTTLE), has(Items.HONEY_BOTTLE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.HONEY_BUN, 2)
					.requires(Items.BREAD)
					.requires(Items.HONEY_BOTTLE)
					.unlockedBy(getHasName(Items.HONEY_BOTTLE), has(Items.HONEY_BOTTLE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.GLOW_BERRY_MUFFIN, 2)
					.requires(Items.WHEAT, 2)
					.requires(tag(ItemTags.EGGS))
					.requires(Items.GLOW_BERRIES, 2)
					.unlockedBy(getHasName(Items.GLOW_BERRIES), has(Items.GLOW_BERRIES))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHOCOLATE_BAR, 3)
					.requires(Items.COCOA_BEANS, 3)
					.requires(Items.SUGAR)
					.requires(Items.MILK_BUCKET)
					.unlockedBy(getHasName(Items.COCOA_BEANS), has(Items.COCOA_BEANS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MELON_POPSICLE)
					.requires(Items.MELON_SLICE, 2)
					.requires(Ingredient.of(Items.SNOWBALL, Items.ICE_BALL))
					.requires(Items.STICK)
					.unlockedBy(getHasName(Items.MELON_SLICE), has(Items.MELON_SLICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHERRY_PIE)
					.requires(ModItems.PIE_CRUST)
					.requires(ModItems.CHERRIES, 3)
					.requires(Items.SUGAR)
					.unlockedBy(getHasName(ModItems.CHERRIES), has(ModItems.CHERRIES))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BANANA_BREAD, 2)
					.requires(ModItems.BANANA, 2)
					.requires(Items.WHEAT, 2)
					.requires(tag(ItemTags.EGGS))
					.requires(Items.SUGAR)
					.unlockedBy(getHasName(ModItems.BANANA), has(ModItems.BANANA))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.ORANGE_JUICE)
					.requires(ModItems.ORANGE, 3)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(ModItems.ORANGE), has(ModItems.ORANGE))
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
			SimpleCookingRecipeBuilder.smelting(input, RecipeCategory.FOOD, CookingBookCategory.FOOD, result, EXPERIENCE, FURNACE_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output);
			cookOverFire(input, criterionName, criterion, result);
		}

		/** Adds only the smoker and campfire recipes. */
		private void cookOverFire(Ingredient input, String criterionName, Criterion<?> criterion, ItemLike result) {
			String name = "jeconfections:" + getItemName(result);
			SimpleCookingRecipeBuilder.smoking(input, RecipeCategory.FOOD, result, EXPERIENCE, SMOKER_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output, name + "_from_smoking");
			SimpleCookingRecipeBuilder.campfireCooking(input, RecipeCategory.FOOD, result, EXPERIENCE, CAMPFIRE_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output, name + "_from_campfire_cooking");
		}
	}
}
