package com.jehomestead.client.datagen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.Chests;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageTier;
import com.jehomestead.item.IceCream;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.SharedTags;
import com.jehomestead.item.Sliceable;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.recipe.BatchRecipe;
import com.jehomestead.recipe.BatchRecipe.Portion;
import com.jehomestead.recipe.BatchRecipe.Substitute;
import com.jehomestead.recipe.BatchRecipe.Tab;
import com.jehomestead.recipe.BlendingRecipe;
import com.jehomestead.recipe.CuttingRecipe;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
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

		/** Every recipe so far. The cooking station makes the same dishes from the same ingredients as a crafting table. */
		private final Map<ResourceKey<Recipe<?>>, Recipe<?>> made;
		/** What each food is cut or cooked from. The cooking station does that by itself. */
		private final Map<Item, List<Source>> sources = new HashMap<>();

		Recipes(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
			this(new HashMap<>(), recipes, advancements);
		}

		private Recipes(Map<ResourceKey<Recipe<?>>, Recipe<?>> made, BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
			super(new BootstrapContext<>() {
				@Override
				public Holder.Reference<Recipe<?>> register(ResourceKey<Recipe<?>> key, Recipe<?> recipe) {
					made.put(key, recipe);
					return recipes.register(key, recipe);
				}

				@Override
				public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
					return recipes.lookup(key);
				}

				@Deprecated
				@Override
				public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
					return recipes.listContextElements(key);
				}
			}, advancements);
			this.made = made;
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
			lebanese();
			sweets();
			iceCream();
			baking();
			slices();
			kitchen();
			storage();
			drinks();
			dishes();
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
					.requires(any(Items.MILK_BUCKET))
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
					.requires(any(Items.POTATO), 2)
					.requires(any(ModItems.BUTTER))
					.unlockedBy(getHasName(ModItems.BUTTER), has(ModItems.BUTTER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.NETHER_WART_JAM)
					.requires(any(Items.NETHER_WART), 3)
					.requires(Items.SUGAR)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(Items.NETHER_WART), has(Items.NETHER_WART))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PIE_CRUST, 2)
					.requires(any(ModItems.FLOUR), 3)
					.requires(any(ModItems.BUTTER))
					.unlockedBy(getHasName(ModItems.BUTTER), has(ModItems.BUTTER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PLUM_JAM)
					.requires(any(ModItems.PLUM), 3)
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
			cook(ModItems.EGGPLANT, ModItems.GRILLED_EGGPLANT);
			cook(ModPlants.VEGETABLES.stream().filter(vegetable -> vegetable.food() == ModItems.CORN).findFirst().orElseThrow().seeds(), ModItems.POPCORN);
			cook(ModItems.RICE, ModItems.COOKED_RICE);
			cook(ModItems.PEAR, ModItems.BAKED_PEAR);
			cook(ModItems.RAW_FALAFEL, ModItems.FALAFEL);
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
					.requires(any(ModItems.BUTTER))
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
					.requires(any(ModItems.FRIED_EGG))
					.unlockedBy(getHasName(ModItems.TOAST), has(ModItems.TOAST))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MUSHROOMS_ON_TOAST)
					.requires(ModItems.TOAST)
					.requires(any(ModItems.BUTTER))
					.requires(tag(ItemTags.MUSHROOMS))
					.unlockedBy(getHasName(ModItems.TOAST), has(ModItems.TOAST))
					.save(output);
		}

		private void mealsFromCuts() {
			shapeless(RecipeCategory.FOOD, ModItems.BACON_AND_EGGS)
					.requires(any(ModItems.BACON), 2)
					.requires(any(ModItems.FRIED_EGG))
					.unlockedBy(getHasName(ModItems.BACON), has(ModItems.BACON))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FULL_BREAKFAST)
					.requires(any(ModItems.BACON))
					.requires(any(ModItems.FRIED_EGG))
					.requires(ModItems.TOAST)
					.requires(ModItems.HASH_BROWN)
					.unlockedBy(getHasName(ModItems.BACON), has(ModItems.BACON))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.LOADED_POTATO)
					.requires(Items.BAKED_POTATO)
					.requires(any(ModItems.BACON))
					.requires(any(ModItems.CHEESE))
					.unlockedBy(getHasName(Items.BAKED_POTATO), has(Items.BAKED_POTATO))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.HAMBURGER)
					.requires(ModItems.BURGER_BUN)
					.requires(ModItems.BEEF_PATTY)
					.requires(any(ModItems.LETTUCE))
					.requires(tag(SharedTags.TOMATOES))
					.requires(tag(SharedTags.ONIONS))
					.unlockedBy(getHasName(ModItems.BEEF_PATTY), has(ModItems.BEEF_PATTY))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BACON_CHEESEBURGER)
					.requires(ModItems.BURGER_BUN)
					.requires(ModItems.BEEF_PATTY)
					.requires(any(ModItems.BACON))
					.requires(any(ModItems.CHEESE))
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
					.requires(any(ModItems.LETTUCE))
					.requires(tag(SharedTags.CUCUMBERS))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.CHICKEN_STRIP), has(ModItems.CHICKEN_STRIP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHICKEN_CAESAR_SALAD)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(any(ModItems.LETTUCE))
					.requires(ModItems.TOAST)
					.requires(any(ModItems.CHEESE))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.CHICKEN_STRIP), has(ModItems.CHICKEN_STRIP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHICKEN_CAESAR_SANDWICH)
					.requires(ModItems.TOAST, 2)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(any(ModItems.LETTUCE))
					.requires(any(ModItems.CHEESE))
					.unlockedBy(getHasName(ModItems.CHICKEN_STRIP), has(ModItems.CHICKEN_STRIP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BEEF_TACOS)
					.requires(any(ModItems.CORN))
					.requires(ModItems.BEEF_PATTY)
					.requires(any(ModItems.LETTUCE))
					.requires(ModItems.TOMATO_SLICES)
					.unlockedBy(getHasName(ModItems.BEEF_PATTY), has(ModItems.BEEF_PATTY))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.OMELETTE)
					.requires(tag(ItemTags.EGGS))
					.requires(any(ModItems.CHEESE))
					.requires(any(ModItems.BELL_PEPPER))
					.unlockedBy(getHasName(ModItems.CHEESE), has(ModItems.CHEESE))
					.save(output);
		}

		private void lebanese() {
			shapeless(RecipeCategory.FOOD, ModItems.HUMMUS)
					.requires(any(ModItems.CHICKPEAS), 2)
					.requires(any(ModItems.LEMON))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.CHICKPEAS), has(ModItems.CHICKPEAS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MOUTABAL)
					.requires(ModItems.GRILLED_EGGPLANT)
					.requires(any(ModItems.LEMON))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.GRILLED_EGGPLANT), has(ModItems.GRILLED_EGGPLANT))
					.save(output);
			// The wheat becomes bulgur.
			shapeless(RecipeCategory.FOOD, ModItems.TABBOULEH)
					.requires(any(ModItems.PARSLEY), 2)
					.requires(ModItems.TOMATO_SLICES)
					.requires(ModItems.ONION_SLICES)
					.requires(any(ModItems.LEMON))
					.requires(any(Items.WHEAT))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.PARSLEY), has(ModItems.PARSLEY))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RAW_FALAFEL, 3)
					.requires(any(ModItems.CHICKPEAS), 2)
					.requires(any(ModItems.PARSLEY))
					.requires(ModItems.ONION_SLICES)
					.unlockedBy(getHasName(ModItems.CHICKPEAS), has(ModItems.CHICKPEAS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FALAFEL_WRAP)
					.requires(ModItems.PITA_BREAD)
					.requires(ModItems.FALAFEL, 2)
					.requires(ModItems.TOMATO_SLICES)
					.requires(any(ModItems.PARSLEY))
					.unlockedBy(getHasName(ModItems.FALAFEL), has(ModItems.FALAFEL))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHICKEN_SHAWARMA)
					.requires(ModItems.PITA_BREAD)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(any(ModItems.LETTUCE))
					.requires(ModItems.CUCUMBER_SLICES)
					.unlockedBy(getHasName(ModItems.PITA_BREAD), has(ModItems.PITA_BREAD))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BEEF_SHAWARMA)
					.requires(ModItems.PITA_BREAD)
					.requires(ModItems.BEEF_PATTY)
					.requires(ModItems.TOMATO_SLICES)
					.requires(ModItems.ONION_SLICES)
					.requires(any(ModItems.PARSLEY))
					.unlockedBy(getHasName(ModItems.PITA_BREAD), has(ModItems.PITA_BREAD))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.KNAFEH_SANDWICH)
					.requires(ModItems.KAAK)
					.requires(ModItems.KNAFEH_SLICE)
					.unlockedBy(getHasName(ModItems.KNAFEH_SLICE), has(ModItems.KNAFEH_SLICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.SHISH_TAOUK)
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(any(ModItems.LEMON))
					.requires(any(ModItems.BELL_PEPPER))
					.requires(any(Items.STICK))
					.unlockedBy(getHasName(ModItems.CHICKEN_STRIP), has(ModItems.CHICKEN_STRIP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.KAFTA_SKEWER)
					.requires(ModItems.BEEF_PATTY)
					.requires(any(ModItems.PARSLEY))
					.requires(ModItems.ONION_SLICES)
					.requires(any(Items.STICK))
					.unlockedBy(getHasName(ModItems.BEEF_PATTY), has(ModItems.BEEF_PATTY))
					.save(output);
		}

		private void fishAndRice() {
			shapeless(RecipeCategory.FOOD, ModItems.SALMON_ROLL, 2)
					.requires(any(ModItems.COOKED_RICE))
					.requires(Items.DRIED_KELP)
					.requires(ModItems.RAW_SALMON_SLICE)
					.requires(ModItems.CUCUMBER_SLICES)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.GARDEN_ROLL, 2)
					.requires(any(ModItems.COOKED_RICE))
					.requires(Items.DRIED_KELP)
					.requires(ModItems.CUCUMBER_SLICES)
					.requires(ModItems.CARROT_STICKS)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.SALMON_NIGIRI)
					.requires(any(ModItems.COOKED_RICE))
					.requires(ModItems.RAW_SALMON_SLICE)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.SALMON_RICE_BOWL)
					.requires(any(ModItems.COOKED_RICE))
					.requires(ModItems.SALMON_SLICE, 2)
					.requires(ModItems.CUCUMBER_SLICES)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRIED_RICE)
					.requires(any(ModItems.COOKED_RICE))
					.requires(any(ModItems.FRIED_EGG))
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
					.requires(any(ModItems.LETTUCE))
					.unlockedBy(getHasName(ModItems.COD_FILLET), has(ModItems.COD_FILLET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FISH_TACOS)
					.requires(any(ModItems.CORN))
					.requires(ModItems.COD_FILLET)
					.requires(ModItems.TOMATO_SLICES)
					.requires(ModItems.ONION_SLICES)
					.unlockedBy(getHasName(ModItems.COD_FILLET), has(ModItems.COD_FILLET))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.ORANGE_CHICKEN)
					.requires(any(ModItems.COOKED_RICE))
					.requires(ModItems.CHICKEN_STRIP, 2)
					.requires(any(ModItems.ORANGE))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.COOKED_RICE), has(ModItems.COOKED_RICE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.RICE_PUDDING)
					.requires(any(ModItems.COOKED_RICE))
					.requires(any(Items.MILK_BUCKET))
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
					.requires(any(Items.CARROT))
					.unlockedBy(getHasName(Items.DRIED_KELP), has(Items.DRIED_KELP))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MUTTON_SKEWER)
					.requires(Items.COOKED_MUTTON)
					.requires(any(Items.CARROT))
					.requires(any(Items.STICK))
					.unlockedBy(getHasName(Items.COOKED_MUTTON), has(Items.COOKED_MUTTON))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FUNGUS_SKEWER)
					.requires(Items.CRIMSON_FUNGUS)
					.requires(Items.WARPED_FUNGUS)
					.requires(any(Items.STICK))
					.unlockedBy(getHasName(Items.WARPED_FUNGUS), has(Items.WARPED_FUNGUS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.GARDEN_SALAD)
					.requires(any(Items.CARROT))
					.requires(any(Items.BEETROOT), 2)
					.requires(Items.DANDELION)
					.requires(Items.BOWL)
					.unlockedBy(getHasName(Items.BEETROOT), has(Items.BEETROOT))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.PUMPKIN_SOUP)
					.requires(any(Items.PUMPKIN))
					.requires(any(ModItems.BUTTER))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(Items.PUMPKIN), has(Items.PUMPKIN))
					.save(output);
			shaped(RecipeCategory.FOOD, ModItems.BLT_SANDWICH)
					.define('B', ModItems.BREAD_SLICE)
					.define('L', any(ModItems.LETTUCE))
					.define('P', any(ModItems.BACON))
					.define('T', tag(SharedTags.TOMATOES))
					.pattern(" B ")
					.pattern("LPT")
					.pattern(" B ")
					.unlockedBy(getHasName(ModItems.LETTUCE), has(ModItems.LETTUCE))
					.unlockedBy(getHasName(ModItems.TOMATO), has(ModItems.TOMATO))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.STUFFED_PEPPER)
					.requires(any(ModItems.BELL_PEPPER))
					.requires(Items.COOKED_BEEF)
					.requires(any(ModItems.CHEESE))
					.unlockedBy(getHasName(ModItems.BELL_PEPPER), has(ModItems.BELL_PEPPER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.VEGETABLE_SKEWER)
					.requires(any(ModItems.BELL_PEPPER))
					.requires(tag(SharedTags.ONIONS))
					.requires(tag(SharedTags.TOMATOES))
					.requires(any(Items.STICK))
					.unlockedBy(getHasName(ModItems.BELL_PEPPER), has(ModItems.BELL_PEPPER))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRESH_SALAD)
					.requires(any(ModItems.LETTUCE))
					.requires(tag(SharedTags.TOMATOES))
					.requires(tag(SharedTags.CUCUMBERS))
					.requires(tag(SharedTags.ONIONS))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.LETTUCE), has(ModItems.LETTUCE))
					.save(output);
			// The toast becomes croutons.
			shapeless(RecipeCategory.FOOD, ModItems.CAESAR_SALAD)
					.requires(any(ModItems.LETTUCE))
					.requires(ModItems.TOAST)
					.requires(any(ModItems.CHEESE))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.LETTUCE), has(ModItems.LETTUCE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.FRUIT_SALAD)
					.requires(any(ModItems.PEAR))
					.requires(any(ModItems.ORANGE))
					.requires(any(ModItems.BANANA))
					.requires(any(ModItems.CHERRIES))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.CHERRIES), has(ModItems.CHERRIES))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.TOMATO_SOUP)
					.requires(any(ModItems.TOMATO), 3)
					.requires(any(ModItems.ONION))
					.requires(Items.BOWL)
					.unlockedBy(getHasName(ModItems.TOMATO), has(ModItems.TOMATO))
					.save(output);
		}

		private void sweets() {
			shapeless(RecipeCategory.FOOD, ModItems.PANCAKES, 2)
					.requires(any(ModItems.FLOUR), 2)
					.requires(tag(ItemTags.EGGS))
					.requires(any(Items.MILK_BUCKET))
					.requires(any(Items.HONEY_BOTTLE))
					.unlockedBy(getHasName(Items.HONEY_BOTTLE), has(Items.HONEY_BOTTLE))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHOCOLATE_BAR, 3)
					.requires(any(Items.COCOA_BEANS), 3)
					.requires(Items.SUGAR)
					.requires(any(Items.MILK_BUCKET))
					.unlockedBy(getHasName(Items.COCOA_BEANS), has(Items.COCOA_BEANS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.MELON_POPSICLE)
					.requires(Items.MELON_SLICE, 2)
					.requires(Ingredient.of(Items.SNOWBALL, Items.ICE_BALL))
					.requires(any(Items.STICK))
					.unlockedBy(getHasName(Items.MELON_SLICE), has(Items.MELON_SLICE))
					.save(output);
		}

		private void iceCream() {
			shapeless(RecipeCategory.FOOD, ModItems.VANILLA_EXTRACT)
					.requires(any(ModPlants.VANILLA_BEANS), 2)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(ModPlants.VANILLA_BEANS), has(ModPlants.VANILLA_BEANS))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CHOCOLATE_SAUCE)
					.requires(ModItems.CHOCOLATE_BAR)
					.requires(Items.SUGAR)
					.requires(Items.GLASS_BOTTLE)
					.unlockedBy(getHasName(ModItems.CHOCOLATE_BAR), has(ModItems.CHOCOLATE_BAR))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.CREPE, 3)
					.requires(any(ModItems.FLOUR))
					.requires(tag(ItemTags.EGGS))
					.requires(any(Items.MILK_BUCKET))
					.requires(any(ModItems.BUTTER))
					.unlockedBy(getHasName(ModItems.FLOUR), has(ModItems.FLOUR))
					.save(output);

			for (IceCream flavor : ModItems.ICE_CREAMS) {
				shapeless(RecipeCategory.FOOD, flavor.scoop(), 3)
						.requires(any(flavor.from()), flavor.count())
						.requires(any(Items.MILK_BUCKET))
						.requires(Items.SUGAR)
						.requires(Ingredient.of(Items.SNOWBALL, Items.ICE_BALL))
						.unlockedBy(getHasName(flavor.from()), has(flavor.from()))
						.save(output);
				shapeless(RecipeCategory.FOOD, flavor.crepe())
						.requires(ModItems.CREPE)
						.requires(flavor.scoop())
						.requires(ModItems.OREO, 2)
						.requires(ModItems.CHOCOLATE_SAUCE)
						.unlockedBy(getHasName(ModItems.CREPE), has(ModItems.CREPE))
						.save(output);
				shapeless(RecipeCategory.FOOD, flavor.cone())
						.requires(ModItems.WAFFLE_CONE)
						.requires(flavor.scoop())
						.unlockedBy(getHasName(ModItems.WAFFLE_CONE), has(ModItems.WAFFLE_CONE))
						.save(output);
			}

			Item vanilla = scoop("vanilla");
			shapeless(RecipeCategory.FOOD, ModItems.WAFFLE_CONE, 4)
					.requires(any(ModItems.FLOUR), 2)
					.requires(Items.SUGAR)
					.requires(any(ModItems.BUTTER))
					.unlockedBy(getHasName(ModItems.FLOUR), has(ModItems.FLOUR))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BANANA_SPLIT, 2)
					.requires(any(ModItems.BANANA))
					.requires(vanilla)
					.requires(scoop("chocolate"))
					.requires(scoop("sweet_berry"))
					.requires(ModItems.CHOCOLATE_SAUCE)
					.requires(any(ModItems.CHERRIES))
					.unlockedBy(getHasName(vanilla), has(vanilla))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.BROWNIE_SUNDAE)
					.requires(ModItems.BROWNIE)
					.requires(vanilla)
					.requires(ModItems.CHOCOLATE_SAUCE)
					.requires(any(ModItems.CHERRIES))
					.unlockedBy(getHasName(vanilla), has(vanilla))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.ICE_CREAM_SANDWICH)
					.requires(Items.COOKIE, 2)
					.requires(vanilla)
					.unlockedBy(getHasName(vanilla), has(vanilla))
					.save(output);
			shapeless(RecipeCategory.FOOD, ModItems.APPLE_PIE_A_LA_MODE)
					.requires(ModItems.APPLE_PIE_SLICE)
					.requires(vanilla)
					.unlockedBy(getHasName(vanilla), has(vanilla))
					.save(output);
		}

		private static Item scoop(String flavor) {
			return ModItems.ICE_CREAMS.stream().filter(iceCream -> iceCream.name().equals(flavor)).findFirst().orElseThrow().scoop();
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
			bake(Tab.BREAD, ModItems.PITA_BREAD, 2, flour(2));
			// The seeds stand in for sesame.
			bake(Tab.BREAD, ModItems.KAAK, 2, flour(2), some(Items.WHEAT_SEEDS, 1));
			bake(Tab.BREAD, ModItems.MANOUSHE_JEBNEH, 1, flour(2), some(ModItems.CHEESE, 1));
			bake(Tab.BREAD, ModItems.LAHM_BI_AJIN, 2, flour(2), some(ModItems.BEEF_PATTY, 1), some(ModItems.TOMATO_SLICES, 1), some(ModItems.ONION_SLICES, 1));
			bake(Tab.PASTRIES, ModItems.SAMBOUSEK, 2, crust, some(ModItems.BEEF_PATTY, 1), some(ModItems.ONION_SLICES, 1));
			bake(Tab.PASTRIES, ModItems.RAKAKAT, 2, crust, some(ModItems.CHEESE, 1));
			bake(Tab.PASTRIES, Items.COOKIE, 10, flour(2), some(Items.COCOA_BEANS, 1));
			bake(Tab.PASTRIES, ModItems.JAM_COOKIE, 8, flour(2), butter,
					new Portion(Ingredient.of(ModItems.SWEET_BERRY_JAM, ModItems.PLUM_JAM, ModItems.NETHER_WART_JAM), 1));
			bake(Tab.PASTRIES, ModItems.OREO, 8, flour(2), some(Items.COCOA_BEANS, 2), sugar, some(ModItems.VANILLA_EXTRACT, 1));
			bake(Tab.PASTRIES, ModItems.CROISSANT, 3, flour(3), butter);
			bake(Tab.PASTRIES, ModItems.HONEY_BUN, 2, flour(2), some(Items.HONEY_BOTTLE, 1));
			bake(Tab.PASTRIES, ModItems.DOUGHNUT, 3, flour(2), sugar, egg);
			bake(Tab.PASTRIES, ModItems.CHOCOLATE_DOUGHNUT, 3, flour(2), sugar, egg, some(Items.COCOA_BEANS, 1));
			bake(Tab.PASTRIES, ModItems.GLOW_BERRY_MUFFIN, 2, flour(2), egg, some(Items.GLOW_BERRIES, 2));
			bake(Tab.PASTRIES, ModItems.CHERRY_CUPCAKE, 2, flour(2), sugar, egg, some(ModItems.CHERRIES, 2));
			bake(Tab.PASTRIES, ModItems.BROWNIE, 3, flour(1), some(Items.COCOA_BEANS, 2), butter, sugar);
			bake(Tab.PASTRIES, ModItems.ECLAIR, 3, flour(2), egg, milk, some(Items.COCOA_BEANS, 1));
			bake(Tab.PASTRIES, ModItems.BAKLAWA, 4, crust, butter, some(Items.HONEY_BOTTLE, 1), some(Items.PUMPKIN_SEEDS, 2));
			bake(Tab.PASTRIES, ModItems.MAAMOUL, 3, flour(2), butter, some(ModItems.PLUM, 1));
			bake(Tab.PASTRIES, ModItems.AWAMAT, 3, flour(2), sugar, some(Items.HONEY_BOTTLE, 1));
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
			bake(Tab.PIES, ModItems.KNAFEH, 1, flour(2), some(ModItems.CHEESE, 2), butter, sugar, some(Items.HONEY_BOTTLE, 1));
		}

		/** Everything on the cooking station's menu. Like the recipes of the oven, these are not in the recipe book. */
		private void dishes() {
			source(ModItems.BREAD_SLICE, Ingredient.of(Items.BREAD), 2, false);
			source(ModItems.FLOUR, Ingredient.of(Items.WHEAT), 1, false);
			source(Items.COOKED_BEEF, Ingredient.of(Items.BEEF), 1, true);
			source(Items.COOKED_PORKCHOP, Ingredient.of(Items.PORKCHOP), 1, true);
			source(Items.COOKED_CHICKEN, Ingredient.of(Items.CHICKEN), 1, true);
			source(Items.COOKED_MUTTON, Ingredient.of(Items.MUTTON), 1, true);
			source(Items.COOKED_RABBIT, Ingredient.of(Items.RABBIT), 1, true);
			source(Items.COOKED_COD, Ingredient.of(Items.COD), 1, true);
			source(Items.COOKED_SALMON, Ingredient.of(Items.SALMON), 1, true);
			source(Items.BAKED_POTATO, Ingredient.of(Items.POTATO), 1, true);
			source(Items.DRIED_KELP, Ingredient.of(Items.KELP), 1, true);
			source(ModItems.RAW_HASH_BROWN, Ingredient.of(Items.POTATO), 1, false);

			dishes(Tab.BREAKFAST, ModItems.BUTTERED_TOAST, ModItems.JAM_ON_TOAST, ModItems.EGG_ON_TOAST, ModItems.MUSHROOMS_ON_TOAST,
					ModItems.BACON_AND_EGGS, ModItems.OMELETTE, ModItems.FULL_BREAKFAST, ModItems.PANCAKES);
			dishes(Tab.SANDWICHES, ModItems.FRIED_EGG_SANDWICH, ModItems.CHICKEN_SANDWICH, ModItems.STEAK_SANDWICH, ModItems.PORK_SANDWICH,
					ModItems.CHEESE_SANDWICH, ModItems.FISH_SANDWICH, ModItems.BLT_SANDWICH, ModItems.CHICKEN_CAESAR_SANDWICH, ModItems.HAMBURGER, ModItems.BACON_CHEESEBURGER,
					ModItems.FISH_BURGER, ModItems.BEEF_TACOS, ModItems.FISH_TACOS, ModItems.CHICKEN_SHAWARMA, ModItems.BEEF_SHAWARMA, ModItems.FALAFEL_WRAP,
					ModItems.KNAFEH_SANDWICH);
			dish(Tab.SANDWICHES, new ItemStackTemplate(ModItems.GRILLED_CHEESE), List.of(some(ModItems.BREAD_SLICE, 2), some(ModItems.CHEESE, 1)));
			dishes(Tab.BOWLS, ModItems.GARDEN_SALAD, ModItems.FRESH_SALAD, ModItems.CHICKEN_SALAD, ModItems.CAESAR_SALAD, ModItems.CHICKEN_CAESAR_SALAD,
					ModItems.FRUIT_SALAD, ModItems.TOMATO_SOUP, ModItems.PUMPKIN_SOUP, ModItems.FISH_STEW, ModItems.TABBOULEH, ModItems.HUMMUS, ModItems.MOUTABAL);
			dish(Tab.BOWLS, new ItemStackTemplate(Items.MUSHROOM_STEW), List.of(new Portion(tag(ItemTags.MUSHROOMS), 2), some(Items.BOWL, 1)));
			dish(Tab.BOWLS, new ItemStackTemplate(Items.BEETROOT_SOUP), List.of(some(Items.BEETROOT, 6), some(Items.BOWL, 1)));
			dish(Tab.BOWLS, new ItemStackTemplate(Items.RABBIT_STEW), List.of(some(Items.COOKED_RABBIT, 1), some(Items.CARROT, 1), some(Items.BAKED_POTATO, 1),
					new Portion(tag(ItemTags.MUSHROOMS), 1), some(Items.BOWL, 1)));
			dishes(Tab.MAINS, ModItems.FISH_AND_CHIPS, ModItems.LOADED_POTATO, ModItems.CHICKEN_AND_FRIES, ModItems.MUTTON_CHOPS_AND_CORN, ModItems.RABBIT_AND_CARROTS,
					ModItems.STUFFED_PEPPER, ModItems.MUTTON_SKEWER, ModItems.FUNGUS_SKEWER, ModItems.VEGETABLE_SKEWER,
					ModItems.SHISH_TAOUK, ModItems.KAFTA_SKEWER);
			dishes(Tab.RICE, ModItems.KELP_ROLL, ModItems.SALMON_ROLL, ModItems.GARDEN_ROLL, ModItems.SALMON_NIGIRI, ModItems.SALMON_RICE_BOWL,
					ModItems.FRIED_RICE, ModItems.ORANGE_CHICKEN, ModItems.RICE_PUDDING);
			cookedFoods(Tab.SIDES, ModItems.FRIED_EGG, ModItems.TOAST, ModItems.FRIES, ModItems.HASH_BROWN, ModItems.ROASTED_CARROT, ModItems.GRILLED_CORN, ModItems.GRILLED_EGGPLANT, ModItems.POPCORN,
					ModItems.COOKED_RICE, ModItems.BAKED_PEAR, ModItems.GRILLED_CACTUS, Items.BAKED_POTATO, Items.DRIED_KELP);
			dish(Tab.SIDES, new ItemStackTemplate(ModItems.FALAFEL, 3), List.of(some(ModItems.CHICKPEAS, 2), some(ModItems.PARSLEY, 1), some(ModItems.ONION_SLICES, 1)));
			cookedFoods(Tab.MEATS, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.COOKED_MUTTON, Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON,
					ModItems.BACON, ModItems.BEEF_PATTY, ModItems.CHICKEN_STRIP, ModItems.MUTTON_CHOP, ModItems.RABBIT_LEG, ModItems.COD_FILLET, ModItems.SALMON_SLICE);
			dishes(Tab.CREPES, ModItems.CREPE);
			dishes(Tab.CREPES, ModItems.ICE_CREAMS.stream().map(IceCream::crepe).toArray(ItemLike[]::new));
			dishes(Tab.ICE_CREAM, ModItems.ICE_CREAMS.stream().map(IceCream::scoop).toArray(ItemLike[]::new));
			dishes(Tab.ICE_CREAM, ModItems.ICE_CREAMS.stream().map(IceCream::cone).toArray(ItemLike[]::new));
			dishes(Tab.ICE_CREAM, ModItems.WAFFLE_CONE, ModItems.BANANA_SPLIT, ModItems.BROWNIE_SUNDAE, ModItems.ICE_CREAM_SANDWICH, ModItems.APPLE_PIE_A_LA_MODE);
		}

		/**
		 * @param pieces how many of the food one of these is cut into
		 * @param raw whether it is cooked too
		 */
		private record Source(Ingredient ingredient, int pieces, boolean raw) {
		}

		private void source(ItemLike food, Ingredient source, int pieces, boolean raw) {
			Item item = singleItem(source);
			sources.computeIfAbsent(food.asItem(), key -> new ArrayList<>()).add(new Source(item == null ? source : any(item), pieces, raw));
		}

		private void dishes(Tab tab, ItemLike... dishes) {
			for (ItemLike dish : dishes) {
				Recipe<?> recipe = made.get(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(dish))));
				Map<Ingredient, Integer> ingredients = new LinkedHashMap<>();
				RecipeDisplay display = recipe.display().getFirst();
				List<SlotDisplay> slots = display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.ingredients() : ((ShapelessCraftingRecipeDisplay) display).ingredients();

				for (SlotDisplay slot : slots) {
					if (slot instanceof SlotDisplay.TagSlotDisplay(HolderSet<Item> items)) {
						ingredients.merge(Ingredient.of(items), 1, Integer::sum);
					}
				}

				ItemStackTemplate result = ((SlotDisplay.ItemStackSlotDisplay) display.result()).stack();
				dish(tab, result, ingredients.entrySet().stream().map(entry -> new Portion(entry.getKey(), entry.getValue())).toList());
			}
		}

		/** What a furnace makes, from the same food. */
		private void cookedFoods(Tab tab, ItemLike... foods) {
			for (ItemLike food : foods) {
				Ingredient raw = sources.get(food.asItem()).stream().filter(Source::raw).findFirst().orElseThrow().ingredient();
				dish(tab, new ItemStackTemplate(food.asItem()), List.of(new Portion(raw, 1)));
			}
		}

		private void dish(Tab tab, ItemStackTemplate result, List<Portion> ingredients) {
			output.accept(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(result.item().value()) + "_from_cooking_station")),
					new BatchRecipe(tab, ingredients.stream().map(portion -> new Portion(portion.ingredient(), portion.count(), substitutes(portion.ingredient()))).toList(),
							result, tab.kind.defaultTime, 0), null);
		}

		/** What the ingredient is made from, then what that is made from, and so on. */
		private List<Substitute> substitutes(Ingredient ingredient) {
			List<Source> found = new ArrayList<>();
			Set<Ingredient> seen = new HashSet<>();
			Deque<Source> left = new ArrayDeque<>(List.of(new Source(ingredient, 1, false)));

			while (!left.isEmpty()) {
				Source next = left.remove();
				Item item = singleItem(next.ingredient());

				for (Source source : sources.getOrDefault(item, List.of())) {
					if (seen.add(source.ingredient())) {
						Source substitute = new Source(source.ingredient(), source.pieces() * next.pieces(), source.raw() || next.raw());
						found.add(substitute);
						left.add(substitute);
					}
				}
			}

			// What is ready is used up first.
			return found.stream().sorted(Comparator.comparing(Source::raw)).map(food -> new Substitute(food.ingredient(), food.pieces())).toList();
		}

		/** Nothing for ingredients with a choice, which already have the whole food in them. */
		private static @Nullable Item singleItem(Ingredient ingredient) {
			if (!(ingredient.display() instanceof SlotDisplay.TagSlotDisplay(HolderSet<Item> items))) {
				return null;
			}

			if (items instanceof HolderSet.Named<Item> tag) {
				return SharedTags.item(tag.key());
			}

			return items.size() == 1 ? items.get(0).value() : null;
		}

		/**
		 * The same thing from any mod. Recipes that take only one item, like those of furnaces, don't use this,
		 * because another mod could have its own for that item.
		 */
		private Ingredient any(ItemLike item) {
			TagKey<Item> tag = SharedTags.of(item);
			return tag == null ? Ingredient.of(item) : tag(tag);
		}

		@Override
		public Criterion<InventoryChangeTrigger.TriggerInstance> has(ItemLike item) {
			TagKey<Item> tag = SharedTags.of(item);
			return tag == null ? super.has(item) : has(tag);
		}

		private void slices() {
			Sliceable.ALL.forEach(good -> shapeless(RecipeCategory.FOOD, good.slice(), good.slices())
					.requires(good.whole())
					.unlockedBy(getHasName(good.whole()), has(good.whole()))
					.save(output));
		}

		private Portion flour(int count) {
			return some(ModItems.FLOUR, count);
		}

		private Portion some(ItemLike ingredient, int count) {
			return new Portion(any(ingredient), count);
		}

		private void bake(Tab tab, ItemLike result, int count, Portion... ingredients) {
			output.accept(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(result) + "_from_baking")),
					new BatchRecipe(tab, List.of(ingredients), new ItemStackTemplate(result.asItem(), count), tab.kind.defaultTime, EXPERIENCE), null);
		}

		private void kitchen() {
			shaped(RecipeCategory.DECORATIONS, ModBlocks.CUTTING_BOARD_ITEM)
					.define('S', ItemTags.WOODEN_SLABS)
					.pattern("SSS")
					.unlockedBy(getHasName(ModItems.KNIFE), has(ModItems.KNIFE))
					.unlockedBy("has_wooden_slab", has(ItemTags.WOODEN_SLABS))
					.save(output);
			shaped(RecipeCategory.DECORATIONS, ModBlocks.BLENDER_ITEM)
					.define('G', any(Items.GLASS))
					.define('I', any(Items.IRON_INGOT))
					.define('C', any(Items.COPPER_INGOT))
					.define('R', any(Items.REDSTONE))
					.pattern("GIG")
					.pattern("G G")
					.pattern("CRC")
					.unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
					.save(output);
			shaped(RecipeCategory.DECORATIONS, ModBlocks.COOKING_STATION_ITEM)
					.define('D', any(Items.DIAMOND))
					.define('B', ModBlocks.CUTTING_BOARD_ITEM)
					.define('C', Ingredient.of(Items.COPPER_BLOCK.weathering().unaffected(), Items.COPPER_BLOCK.waxed().unaffected()))
					.define('S', ModBlocks.STOVE_ITEM)
					.define('N', any(Items.NETHERITE_INGOT))
					.pattern("DBD")
					.pattern("CSC")
					.pattern("CNC")
					.unlockedBy(getHasName(ModBlocks.STOVE_ITEM), has(ModBlocks.STOVE_ITEM))
					.save(output);
			// Windows have no recipes of their own: the glass cutter knows all of them.
			shaped(RecipeCategory.DECORATIONS, ModBlocks.FURNITURE_WORKBENCH_ITEM)
					.define('I', any(Items.IRON_INGOT))
					.define('S', any(Items.STICK))
					.define('P', ItemTags.PLANKS)
					.pattern("IS")
					.pattern("PP")
					.pattern("PP")
					.unlockedBy(getHasName(Items.CRAFTING_TABLE), has(Items.CRAFTING_TABLE))
					.save(output);
			shaped(RecipeCategory.DECORATIONS, ModBlocks.GLASS_CUTTER_ITEM)
					.define('I', any(Items.IRON_INGOT))
					.define('G', any(Items.GLASS))
					.define('P', ItemTags.PLANKS)
					.pattern("IG")
					.pattern("PP")
					.pattern("PP")
					.unlockedBy(getHasName(Items.GLASS), has(Items.GLASS))
					.save(output);
			shaped(RecipeCategory.TOOLS, ModItems.KNIFE)
					.define('I', ItemTags.IRON_TOOL_MATERIALS)
					.define('S', any(Items.STICK))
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
						.define('M', any(netherite ? Items.OBSIDIAN : material))
						.define('P', ItemTags.PLANKS)
						.pattern("MPM");

				if (netherite) {
					upgrade.define('N', any(material)).pattern("PNP");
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
			source(piece, Ingredient.of(input), count, false);
			output.accept(ResourceKey.create(Registries.RECIPE, JEHomestead.id(getItemName(piece) + "_from_cutting")),
					new CuttingRecipe(new Recipe.CommonInfo(false), any(input), new ItemStackTemplate(piece.asItem(), count)), null);
		}

		private void drinks() {
			blend(ModItems.ORANGE_JUICE, ModItems.ORANGE, ModItems.ORANGE, ModItems.ORANGE);
			blend(ModItems.LIMONADA, ModItems.LEMON, ModItems.LEMON, ModItems.LEMON);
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
			blend(ModItems.MIXED_FRUIT_SMOOTHIE, Collections.nCopies(BlendingRecipe.FRUITS, tag(BlenderBlockEntity.BLENDABLE_FRUIT)), true);
			ModItems.ICE_CREAMS.forEach(flavor -> blend(flavor.milkshake(), flavor.scoop(), flavor.scoop(), flavor.scoop()));
			// Any other mix with at least one scoop.
			blend(ModItems.SWIRL_MILKSHAKE, List.of(tag(BlenderBlockEntity.ICE_CREAM), tag(BlenderBlockEntity.BLENDABLE), tag(BlenderBlockEntity.BLENDABLE)), true);
		}

		private void blend(ItemLike drink, ItemLike... fruit) {
			blend(drink, Stream.of(fruit).map(this::any).toList(), false);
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
			source(result, input, 1, true);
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
