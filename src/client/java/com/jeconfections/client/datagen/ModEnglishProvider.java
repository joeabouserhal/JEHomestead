package com.jeconfections.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.jeconfections.block.ModBlocks;
import com.jeconfections.item.ModCreativeTabs;
import com.jeconfections.item.ModItems;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import net.minecraft.core.HolderLookup;

public class ModEnglishProvider extends FabricLanguageProvider {
	public ModEnglishProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
		builder.add(ModCreativeTabs.TITLE_KEY, "JEConfections");

		builder.add(ModItems.BREAD_SLICE, "Bread Slice");
		builder.add(ModItems.BUTTER, "Butter");
		builder.add(ModItems.CHEESE, "Cheese");
		builder.add(ModItems.SWEET_BERRY_JAM, "Sweet Berry Jam");
		builder.add(ModItems.RAW_FRIES, "Raw Fries");
		builder.add(ModItems.RAW_HASH_BROWN, "Raw Hash Brown");
		builder.add(ModItems.NETHER_WART_JAM, "Nether Wart Jam");
		builder.add(ModItems.PIE_CRUST, "Pie Crust");

		builder.add(ModItems.FRIED_EGG, "Fried Egg");
		builder.add(ModItems.TOAST, "Toast");
		builder.add(ModItems.FRIES, "Fries");
		builder.add(ModItems.HASH_BROWN, "Hash Brown");
		builder.add(ModItems.ROASTED_CARROT, "Roasted Carrot");
		builder.add(ModItems.GRILLED_CACTUS, "Grilled Cactus");

		builder.add(ModItems.BUTTERED_TOAST, "Buttered Toast");
		builder.add(ModItems.JAM_ON_TOAST, "Jam on Toast");
		builder.add(ModItems.EGG_ON_TOAST, "Egg on Toast");
		builder.add(ModItems.FRIED_EGG_SANDWICH, "Fried Egg Sandwich");
		builder.add(ModItems.CHICKEN_SANDWICH, "Chicken Sandwich");
		builder.add(ModItems.STEAK_SANDWICH, "Steak Sandwich");
		builder.add(ModItems.PORK_SANDWICH, "Pork Sandwich");
		builder.add(ModItems.CHEESE_SANDWICH, "Cheese Sandwich");
		builder.add(ModItems.GRILLED_CHEESE, "Grilled Cheese");
		builder.add(ModItems.MUSHROOMS_ON_TOAST, "Mushrooms on Toast");
		builder.add(ModItems.FISH_SANDWICH, "Fish Sandwich");
		builder.add(ModItems.FISH_AND_CHIPS, "Fish and Chips");
		builder.add(ModItems.KELP_ROLL, "Kelp Roll");
		builder.add(ModItems.MUTTON_SKEWER, "Mutton Skewer");
		builder.add(ModItems.FUNGUS_SKEWER, "Fungus Skewer");
		builder.add(ModItems.GARDEN_SALAD, "Garden Salad");
		builder.add(ModItems.PUMPKIN_SOUP, "Pumpkin Soup");
		builder.add(ModItems.RABBIT_POT_PIE, "Rabbit Pot Pie");

		builder.add(ModItems.APPLE_PIE, "Apple Pie");
		builder.add(ModItems.CHORUS_TART, "Chorus Tart");
		builder.add(ModItems.PANCAKES, "Pancakes");
		builder.add(ModItems.HONEY_BUN, "Honey Bun");
		builder.add(ModItems.GLOW_BERRY_MUFFIN, "Glow Berry Muffin");
		builder.add(ModItems.CHOCOLATE_BAR, "Chocolate Bar");
		builder.add(ModItems.MELON_POPSICLE, "Melon Popsicle");

		builder.add(ModBlocks.PLATE, "Plate");
		builder.add(ModBlocks.PLACED_BOWL, "Bowl of Food");
		builder.add(ModBlocks.PLACED_JAR, "Jar of Food");
	}
}
