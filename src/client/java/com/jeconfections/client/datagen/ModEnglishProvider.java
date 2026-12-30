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

		builder.add(ModItems.FRIED_EGG, "Fried Egg");
		builder.add(ModItems.TOAST, "Toast");
		builder.add(ModItems.FRIES, "Fries");
		builder.add(ModItems.HASH_BROWN, "Hash Brown");

		builder.add(ModItems.BUTTERED_TOAST, "Buttered Toast");
		builder.add(ModItems.JAM_ON_TOAST, "Jam on Toast");
		builder.add(ModItems.EGG_ON_TOAST, "Egg on Toast");
		builder.add(ModItems.FRIED_EGG_SANDWICH, "Fried Egg Sandwich");
		builder.add(ModItems.CHICKEN_SANDWICH, "Chicken Sandwich");
		builder.add(ModItems.STEAK_SANDWICH, "Steak Sandwich");
		builder.add(ModItems.PORK_SANDWICH, "Pork Sandwich");
		builder.add(ModItems.CHEESE_SANDWICH, "Cheese Sandwich");
		builder.add(ModItems.GRILLED_CHEESE, "Grilled Cheese");

		builder.add(ModBlocks.PLATE, "Plate");
		builder.add(ModBlocks.PLACED_BOWL, "Bowl of Food");
		builder.add(ModBlocks.PLACED_JAR, "Jar of Food");
	}
}
