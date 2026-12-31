package com.jehomestead.client.datagen;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.Chests;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageTier;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.recipe.BakingRecipe;
import com.jehomestead.recipe.BakingRecipe.Portion;
import com.jehomestead.recipe.BakingRecipe.Tab;
import com.jehomestead.recipe.BlendingRecipe;
import com.jehomestead.recipe.CuttingRecipe;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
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
		return "JEHomestead Recipes";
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
			cuts();
			cooked();
			toasts();
			sandwich(ModItems.FRIED_EGG_SANDWICH, ModItems.FRIED_EGG);
			sandwich(ModItems.CHICKEN_SANDWICH, Items.COOKED_CHICKEN);
			sandwich(ModItems.STEAK_SANDWICH, Items.COOKED_BEEF);
			sandwich(ModItems.PORK_SANDWICH, Items.COOKED_PORKCHOP);
			sandwich(ModItems.CHEESE_SANDWICH, ModItems.CHEESE);
			sandwich(ModItems.FISH_SANDWICH, Items.COOKED_COD);
			fishAndRice();
			meals();
			mealsFromCuts();
			sweets();
			baking();
			slices();
			kitchen();
			storage();
			drinks();
		}

		private void ingredients() {
			shapeless(RecipeCategory.FOOD, ModItems.BREAD_SLICE, 2)
					.requires(Items.BREAD)
					.unlockedBy(getHasName(Items.BREAD), has(Items.BREAD))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FLOUR)
					.requires(Items.WHEAT)
					.unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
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
					.requires(ModItems.FLOUR, 3)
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

		private void cuts() {
			cut(Items.PORKCHOP, ModItems.RAW_BACON, 3);
			cut(Items.COOKED_PORKCHOP, ModItems.BACON, 3);
			cut(Items.BEEF, ModItems.RAW_BEEF_PATTY, 2);
			cut(Items.COOKED_BEEF, ModItems.BEEF_PATTY, 2);
			cut(Items.CHICKEN, ModItems.RAW_CHICKEN_STRIP, 3);
			cut(Items.COOKED_CHICKEN, ModItems.CHICKEN_STRIP, 3);
			cut(Items.MUTTON, ModItems.RAW_MUTTON_CHOP, 2);
			cut(Items.COOKED_MUTTON, ModItems.MUTTON_CHOP, 2);
			cut(Items.RABBIT, ModItems.RAW_RABBIT_LEG, 2);
			cut(Items.COOKED_RABBIT, ModItems.RABBIT_LEG, 2);
			cut(Items.COD, ModItems.RAW_COD_FILLET, 2);
			cut(Items.COOKED_COD, ModItems.COD_FILLET, 2);
			cut(Items.SALMON, ModItems.RAW_SALMON_SLICE, 2);
			cut(Items.COOKED_SALMON, ModItems.SALMON_SLICE, 2);
			cut(ModItems.TOMATO, ModItems.TOMATO_SLICES, 2);
			cut(ModItems.ONION, ModItems.ONION_SLICES, 2);
			cut(ModItems.CUCUMBER, ModItems.CUCUMBER_SLICES, 2);
			cut(Items.CARROT, ModItems.CARROT_STICKS, 3);
			cut(Items.POTATO, ModItems.RAW_FRIES, 1);
		}

		private void cooked() {
			cook(tag(ItemTags.EGGS), "has_egg", has(ItemTags.EGGS), ModItems.FRIED_EGG);
			cook(ModItems.BREAD_SLICE, ModItems.TOAST);
			cook(ModItems.RAW_FRIES, ModItems.FRIES);
			cook(ModItems.RAW_HASH_BROWN, ModItems.HASH_BROWN);
			cook(ModItems.CHEESE_SANDWICH, ModItems.GRILLED_CHEESE);
			cook(Items.CARROT, ModItems.ROASTED_CARROT);
			cook(ModItems.CORN, ModItems.GRILLED_CORN);
			cook(ModPlants.VEGETABLES.stream().filter(vegetable -> vegetable.food() == ModItems.CORN).findFirst().orElseThrow().seeds(), ModItems.POPCORN);
			cook(ModItems.RICE, ModItems.COOKED_RICE);
			cook(ModItems.PEAR, ModItems.BAKED_PEAR);
			cook(ModItems.RAW_BACON, ModItems.BACON);
			cook(ModItems.RAW_BEEF_PATTY, ModItems.BEEF_PATTY);
			cook(ModItems.RAW_CHICKEN_STRIP, ModItems.CHICKEN_STRIP);
			cook(ModItems.RAW_MUTTON_CHOP, ModItems.MUTTON_CHOP);
			cook(ModItems.RAW_RABBIT_LEG, ModItems.RABBIT_LEG);
			cook(ModItems.RAW_COD_FILLET, ModItems.COD_FILLET);
			cook(ModItems.RAW_SALMON_SLICE, ModItems.SALMON_SLICE);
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
					.requires(Ingredient.of(ModItems.SWEET_BERRY_JAM, ModItems.PLUM_JAM, ModItems.NETHER_WART_JAM))
					.unlockedBy(getHasName(ModItems.SWEET_BERRY_JAM), has(ModItems.SWEET_BERRY_JAM))
					.unlockedBy(getHasName(ModItems.PLUM_JAM), has(ModItems.PLUM_JAM))
					.unlockedBy(getHasName(ModItems.NETHER_WART_JAM), has(ModItems.NETHER_WART_JAM))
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

		private void mealsFromCuts() {
			shapeless(RecipeCategory.FOOD, ModItems.BACON_AND_EGGS)
					.requires(ModItems.BACON, 2)
					.requires(ModItems.FRIED_EGG)
					.unlockedBy(getHasName(ModItems.BACON), has(ModItems.BACON))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FULL_BREAKFAST)
					.requires(ModItems.BACON)
					.requires(ModItems.FRIED_EGG)
					.requires(ModItems.TOAST)
					.requires(ModItems.HASH_BROWN)
					.unlockedBy(getHasName(ModItems.BACON), has(ModItems.BACON))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.LOADED_POTATO)
					.requires(Items.BAKED_POTATO)
					.requires(ModItems.BACON)
					.requires(ModItems.CHEESE)
					.unlockedBy(getHasName(Items.BAKED_POTATO), has(Items.BAKED_POTATO))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.HAMBURGER)
					.requires(ModItems.BURGER_BUN)
					.requires(ModItems.BEEF_PATTY)
					.requires(ModItems.LETTUCE)
					.requires(Ingredient.of(ModItems.TOMATO, ModItems.TOMATO_SLICES))
					.requires(Ingredient.of(ModItems.ONION, ModItems.ONION_SLICES))
					.unlockedBy(getHasName(ModItems.BEEF_PATTY), has(ModItems.BEEF_PATTY))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BACON_CHEESEBURGER)
					.requires(ModItems.BURGER_BUN)
					.requires(ModItems.BEEF_PATTY)
					.requires(ModItems.BACON)
					.requires(ModItems.CHEESE)
					.unlockedBy(getHasName(ModItems.BEEF_PATTY), has(ModItems.BEEF_PATTY))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHICKEN_AND_FRIES)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(ModItems.FRIES)
					.unlockedBy(getHasName(ModItems.CHICKEN_STRIP), has(ModItems.CHICKEN_STRIP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MUTTON_CHOPS_AND_CORN)
					.requires(ModItems.MUTTON_CHOP, 2)
					.requires(ModItems.GRILLED_CORN)
					.unlockedBy(getHasName(ModItems.MUTTON_CHOP), has(ModItems.MUTTON_CHOP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RABBIT_AND_CARROTS)
					.requires(ModItems.RABBIT_LEG)
					.requires(ModItems.ROASTED_CARROT)
					.unlockedBy(getHasName(ModItems.RABBIT_LEG), has(ModItems.RABBIT_LEG))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHICKEN_SALAD)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(ModItems.LETTUCE)
					.requires(Ingredient.of(ModItems.CUCUMBER, ModItems.CUCUMBER_SLICES))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.CHICKEN_STRIP), has(ModItems.CHICKEN_STRIP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BEEF_TACOS)
					.requires(ModItems.CORN)
					.requires(ModItems.BEEF_PATTY)
					.requires(ModItems.LETTUCE)
					.requires(ModItems.TOMATO_SLICES)
					.unlockedBy(getHasName(ModItems.BEEF_PATTY), has(ModItems.BEEF_PATTY))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.OMELETTE)
					.requires(tag(ItemTags.EGGS))
					.requires(ModItems.CHEESE)
					.requires(ModItems.BELL_PEPPER)
					.unlockedBy(getHasName(ModItems.CHEESE), has(ModItems.CHEESE))
					.save(output);
		}

		private void fishAndRice() {
			shapeless(RecipeCategory.FOOD, ModItems.SALMON_ROLL, 2)
					.requires(ModItems.COOKED_RICE)
					.requires(Items.DRIED_KELP)
					.requires(ModItems.RAW_SALMON_SLICE)
					.requires(ModItems.CUCUMBER_SLICES)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.GARDEN_ROLL, 2)
					.requires(ModItems.COOKED_RICE)
					.requires(Items.DRIED_KELP)
					.requires(ModItems.CUCUMBER_SLICES)
					.requires(ModItems.CARROT_STICKS)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.SALMON_NIGIRI)
					.requires(ModItems.COOKED_RICE)
					.requires(ModItems.RAW_SALMON_SLICE)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.SALMON_RICE_BOWL)
					.requires(ModItems.COOKED_RICE)
					.requires(ModItems.SALMON_SLICE, 2)
					.requires(ModItems.CUCUMBER_SLICES)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRIED_RICE)
					.requires(ModItems.COOKED_RICE)
					.requires(ModItems.FRIED_EGG)
					.requires(ModItems.CARROT_STICKS)
					.requires(ModItems.ONION_SLICES)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FISH_STEW)
					.requires(ModItems.COD_FILLET)
					.requires(ModItems.SALMON_SLICE)
					.requires(ModItems.TOMATO_SLICES)
					.requires(ModItems.ONION_SLICES)
					.requires(ModItems.CARROT_STICKS)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COD_FILLET), has(ModItems.COD_FILLET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FISH_BURGER)
					.requires(ModItems.BURGER_BUN)
					.requires(ModItems.COD_FILLET)
					.requires(ModItems.TOMATO_SLICES)
					.requires(ModItems.LETTUCE)
					.unlockedBy(getHasName(ModItems.COD_FILLET), has(ModItems.COD_FILLET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FISH_TACOS)
					.requires(ModItems.CORN)
					.requires(ModItems.COD_FILLET)
					.requires(ModItems.TOMATO_SLICES)
					.requires(ModItems.ONION_SLICES)
					.unlockedBy(getHasName(ModItems.COD_FILLET), has(ModItems.COD_FILLET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.ORANGE_CHICKEN)
					.requires(ModItems.COOKED_RICE)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(ModItems.ORANGE)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RICE_PUDDING)
					.requires(ModItems.COOKED_RICE)
					.requires(Items.MILK_BUCKET)
					.requires(Items.SUGAR)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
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
			shaped(RecipeCategory.FOOD, ModItems.BLT_SANDWICH)
					.define('B', ModItems.BREAD_SLICE)
					.define('L', ModItems.LETTUCE)
					.define('P', ModItems.BACON)
					.define('T', Ingredient.of(ModItems.TOMATO, ModItems.TOMATO_SLICES))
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
					.requires(Ingredient.of(ModItems.ONION, ModItems.ONION_SLICES))
					.requires(Ingredient.of(ModItems.TOMATO, ModItems.TOMATO_SLICES))
					.requires(Items.STICK)
					.unlockedBy(getHasName(ModItems.BELL_PEPPER), has(ModItems.BELL_PEPPER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRESH_SALAD)
					.requires(ModItems.LETTUCE)
					.requires(Ingredient.of(ModItems.TOMATO, ModItems.TOMATO_SLICES))
					.requires(Ingredient.of(ModItems.CUCUMBER, ModItems.CUCUMBER_SLICES))
					.requires(Ingredient.of(ModItems.ONION, ModItems.ONION_SLICES))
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
			shapeless(RecipeCategory.FOOD, ModItems.PANCAKES, 2)
					.requires(ModItems.FLOUR, 2)
					.requires(tag(ItemTags.EGGS))
					.requires(Items.MILK_BUCKET)
					.requires(Items.HONEY_BOTTLE)
					.unlockedBy(getHasName(Items.HONEY_BOTTLE), has(Items.HONEY_BOTTLE))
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
		}

		private void baking() {
			Portion egg = new Portion(tag(ItemTags.EGGS), 1);
			Portion sugar = some(Items.SUGAR, 1);
			Portion butter = some(ModItems.BUTTER, 1);
			Portion crust = some(ModItems.PIE_CRUST, 1);
			Portion milk = some(Items.MILK_BUCKET, 1);
			bake(Tab.BREAD, Items.BREAD, 1, flour(2));
			bake(Tab.BREAD, ModItems.BAGUETTE, 2, flour(3));
			bake(Tab.BREAD, ModItems.BURGER_BUN, 2, flour(2), butter);
			bake(Tab.BREAD, ModItems.PRETZEL, 2, flour(2), butter);
			bake(Tab.BREAD, ModItems.CHEESE_ROLL, 2, flour(2), some(ModItems.CHEESE, 1));
			bake(Tab.BREAD, ModItems.BANANA_BREAD, 1, flour(2), some(ModItems.BANANA, 2), egg, sugar);
			bake(Tab.BREAD, ModItems.CORNBREAD, 1, flour(2), some(ModItems.CORN, 2), egg);
			bake(Tab.BREAD, ModItems.PIZZA, 1, flour(3), some(ModItems.TOMATO_SLICES, 1), some(ModItems.CHEESE, 1));
			bake(Tab.PASTRIES, Items.COOKIE, 10, flour(2), some(Items.COCOA_BEANS, 1));
			bake(Tab.PASTRIES, ModItems.JAM_COOKIE, 8, flour(2), butter,
					new Portion(Ingredient.of(ModItems.SWEET_BERRY_JAM, ModItems.PLUM_JAM, ModItems.NETHER_WART_JAM), 1));
			bake(Tab.PASTRIES, ModItems.CROISSANT, 3, flour(3), butter);
			bake(Tab.PASTRIES, ModItems.HONEY_BUN, 2, flour(2), some(Items.HONEY_BOTTLE, 1));
			bake(Tab.PASTRIES, ModItems.DOUGHNUT, 3, flour(2), sugar, egg);
			bake(Tab.PASTRIES, ModItems.CHOCOLATE_DOUGHNUT, 3, flour(2), sugar, egg, some(Items.COCOA_BEANS, 1));
			bake(Tab.PASTRIES, ModItems.GLOW_BERRY_MUFFIN, 2, flour(2), egg, some(Items.GLOW_BERRIES, 2));
			bake(Tab.PASTRIES, ModItems.CHERRY_CUPCAKE, 2, flour(2), sugar, egg, some(ModItems.CHERRIES, 2));
			bake(Tab.PASTRIES, ModItems.BROWNIE, 3, flour(1), some(Items.COCOA_BEANS, 2), butter, sugar);
			bake(Tab.PASTRIES, ModItems.ECLAIR, 3, flour(2), egg, milk, some(Items.COCOA_BEANS, 1));
			bake(Tab.CAKES, Items.CAKE, 1, flour(3), some(Items.SUGAR, 2), egg, milk);
			bake(Tab.CAKES, ModItems.CHOCOLATE_CAKE, 1, flour(3), some(Items.SUGAR, 2), egg, milk, some(Items.COCOA_BEANS, 2));
			bake(Tab.CAKES, ModItems.CARROT_CAKE, 1, flour(3), some(Items.SUGAR, 2), egg, milk, some(Items.CARROT, 2));
			bake(Tab.CAKES, ModItems.ORANGE_CAKE, 1, flour(3), some(Items.SUGAR, 2), egg, milk, some(ModItems.ORANGE, 2));
			bake(Tab.CAKES, ModItems.BERRY_CHEESECAKE, 1, flour(2), some(ModItems.CHEESE, 2), sugar, egg, some(Items.SWEET_BERRIES, 3));
			bake(Tab.PIES, ModItems.APPLE_PIE, 1, crust, some(Items.APPLE, 2), sugar);
			bake(Tab.PIES, ModItems.CHERRY_PIE, 1, crust, some(ModItems.CHERRIES, 3), sugar);
			bake(Tab.PIES, ModItems.PLUM_PIE, 1, crust, some(ModItems.PLUM, 3), sugar);
			bake(Tab.PIES, ModItems.BANANA_CREAM_PIE, 1, crust, some(ModItems.BANANA, 2), milk, sugar);
			bake(Tab.PIES, Items.PUMPKIN_PIE, 1, crust, some(Items.PUMPKIN, 1), sugar, egg);
			bake(Tab.PIES, ModItems.RABBIT_POT_PIE, 1, crust, some(Items.COOKED_RABBIT, 1), some(Items.CARROT, 1), new Portion(tag(ItemTags.MUSHROOMS), 1));
			bake(Tab.PIES, ModItems.CHORUS_TART, 1, crust, some(Items.POPPED_CHORUS_FRUIT, 2), sugar);
		}

		private void slices() {
			Sliceable.ALL.forEach(good -> shapeless(RecipeCategory.FOOD, good.slice(), good.slices())
					.requires(good.whole())
					.unlockedBy(getHasName(good.whole()), has(good.whole()))
					.save(output));
		}

		private static Portion flour(int count) {
			return some(ModItems.FLOUR, count);
		}

		private static Portion some(ItemLike ingredient, int count) {
			return new Portion(Ingredient.of(ingredient), count);
		}

		private void bake(Tab tab, ItemLike result, int count, Portion... ingredients) {
			output.accept(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(result) + "_from_baking")),
					new BakingRecipe(tab, List.of(ingredients), new ItemStackTemplate(result.asItem(), count), FURNACE_TIME, EXPERIENCE), null);
		}

		private void kitchen() {
			shaped(RecipeCategory.DECORATIONS, ModBlocks.CUTTING_BOARD_ITEM)
					.define('S', ItemTags.WOODEN_SLABS)
					.pattern("SSS")
					.unlockedBy(getHasName(ModItems.KNIFE), has(ModItems.KNIFE))
					.unlockedBy("has_wooden_slab", has(ItemTags.WOODEN_SLABS))
					.save(output);
			shaped(RecipeCategory.DECORATIONS, ModBlocks.BLENDER_ITEM)
					.define('G', Items.GLASS)
					.define('I', Items.IRON_INGOT)
					.define('C', Items.COPPER_INGOT)
					.define('R', Items.REDSTONE)
					.pattern("GIG")
					.pattern("G G")
					.pattern("CRC")
					.unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
					.save(output);
			// Windows have no recipes of their own: the glass cutter knows all of them.
			shaped(RecipeCategory.DECORATIONS, ModBlocks.FURNITURE_WORKBENCH_ITEM)
					.define('I', Items.IRON_INGOT)
					.define('S', Items.STICK)
					.define('P', ItemTags.PLANKS)
					.pattern("IS")
					.pattern("PP")
					.pattern("PP")
					.unlockedBy(getHasName(Items.CRAFTING_TABLE), has(Items.CRAFTING_TABLE))
					.save(output);
			shaped(RecipeCategory.DECORATIONS, ModBlocks.GLASS_CUTTER_ITEM)
					.define('I', Items.IRON_INGOT)
					.define('G', Items.GLASS)
					.define('P', ItemTags.PLANKS)
					.pattern("IG")
					.pattern("PP")
					.pattern("PP")
					.unlockedBy(getHasName(Items.GLASS), has(Items.GLASS))
					.save(output);
			shapeless(RecipeCategory.MISC, ModItems.GUIDEBOOK)
					.requires(Items.BOOK)
					.requires(Items.WHEAT)
					.unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
					.save(output);
			shaped(RecipeCategory.TOOLS, ModItems.KNIFE)
					.define('I', ItemTags.IRON_TOOL_MATERIALS)
					.define('S', Items.STICK)
					.pattern("I")
					.pattern("S")
					.unlockedBy(getHasName(Items.IRON_INGOT), has(ItemTags.IRON_TOOL_MATERIALS))
					.save(output);
		}

		private void storage() {
			for (Chests.Chest chest : Chests.ALL) {
				Item material = chest.tier().material();
				boolean netherite = chest.tier() == StorageTier.NETHERITE;
				ShapedRecipeBuilder upgrade = shaped(RecipeCategory.DECORATIONS, chest.upgrade())
						.define('M', netherite ? Items.OBSIDIAN : material)
						.define('P', ItemTags.PLANKS)
						.pattern("MPM");

				if (netherite) {
					upgrade.define('N', material).pattern("PNP");
				} else {
					upgrade.pattern("P P");
				}

				upgrade.pattern("MPM").unlockedBy(getHasName(material), has(material)).save(output);
				shapeless(RecipeCategory.DECORATIONS, chest.block())
						.requires(chest.previous())
						.requires(chest.upgrade())
						.unlockedBy(getHasName(chest.upgrade()), has(chest.upgrade()))
						.save(output);
			}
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

		/** Special recipes aren't in the recipe book, so nothing has to unlock them. */
		private void cut(ItemLike input, ItemLike piece, int count) {
			output.accept(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(piece) + "_from_cutting")),
					new CuttingRecipe(new Recipe.CommonInfo(false), Ingredient.of(input), new ItemStackTemplate(piece.asItem(), count)), null);
		}

		private void drinks() {
			blend(ModItems.ORANGE_JUICE, ModItems.ORANGE, ModItems.ORANGE, ModItems.ORANGE);
			blend(ModItems.APPLE_JUICE, Items.APPLE, Items.APPLE, Items.APPLE);
			blend(ModItems.PEAR_JUICE, ModItems.PEAR, ModItems.PEAR, ModItems.PEAR);
			blend(ModItems.CHERRY_JUICE, ModItems.CHERRIES, ModItems.CHERRIES, ModItems.CHERRIES);
			blend(ModItems.PLUM_JUICE, ModItems.PLUM, ModItems.PLUM, ModItems.PLUM);
			blend(ModItems.MELON_JUICE, Items.MELON_SLICE, Items.MELON_SLICE, Items.MELON_SLICE);
			blend(ModItems.SWEET_BERRY_JUICE, Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.SWEET_BERRIES);
			blend(ModItems.GLOW_BERRY_JUICE, Items.GLOW_BERRIES, Items.GLOW_BERRIES, Items.GLOW_BERRIES);
			blend(ModItems.BANANA_SMOOTHIE, ModItems.BANANA, ModItems.BANANA, ModItems.BANANA);
			blend(ModItems.TROPICAL_SMOOTHIE, ModItems.ORANGE, ModItems.BANANA, Items.MELON_SLICE);
			blend(ModItems.BERRY_SMOOTHIE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, ModItems.CHERRIES);
			blend(ModItems.ORCHARD_SMOOTHIE, Items.APPLE, ModItems.PEAR, ModItems.PLUM);
			// Any three fruits that don't make one of the others.
			blend(ModItems.MIXED_FRUIT_SMOOTHIE, Collections.nCopies(BlendingRecipe.FRUITS, tag(BlenderBlockEntity.BLENDABLE)), true);
		}

		private void blend(ItemLike drink, ItemLike... fruit) {
			blend(drink, Stream.of(fruit).map(Ingredient::of).toList(), false);
		}

		private void blend(ItemLike drink, List<Ingredient> fruit, boolean fallback) {
			output.accept(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(drink))),
					new BlendingRecipe(fruit, new ItemStackTemplate(drink.asItem()), fallback), null);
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
			String name = "jehomestead:" + getItemName(result);
			SimpleCookingRecipeBuilder.smoking(input, RecipeCategory.FOOD, result, EXPERIENCE, SMOKER_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output, name + "_from_smoking");
			SimpleCookingRecipeBuilder.campfireCooking(input, RecipeCategory.FOOD, result, EXPERIENCE, CAMPFIRE_TIME)
					.unlockedBy(criterionName, criterion)
					.save(output, name + "_from_campfire_cooking");
		}
	}
}
