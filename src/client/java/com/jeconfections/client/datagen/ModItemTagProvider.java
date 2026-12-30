package com.jeconfections.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.jeconfections.block.PlateBlock;
import com.jeconfections.item.ModItems;
import com.jeconfections.plant.ModPlants;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class ModItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
	public ModItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		builder(PlateBlock.PLATE_FOODS).add(key(Items.CAKE));

		ModPlants.VEGETABLES.forEach(vegetable -> {
			builder(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(key(vegetable.seeds()));
			builder(ItemTags.CHICKEN_FOOD).add(key(vegetable.seeds()));
			builder(ItemTags.PARROT_FOOD).add(key(vegetable.seeds()));
			builder(ConventionalItemTags.SEEDS).add(key(vegetable.seeds()));
			builder(ConventionalItemTags.CROPS).add(key(vegetable.food()));
			builder(ConventionalItemTags.VEGETABLE_FOODS).add(key(vegetable.food()));
		});
		builder(ItemTags.PIG_FOOD).add(key(ModItems.TOMATO)).add(key(ModItems.LETTUCE)).add(key(ModItems.CORN)).add(key(ModItems.CUCUMBER));
		builder(ItemTags.RABBIT_FOOD).add(key(ModItems.LETTUCE));

		ModPlants.FRUITS.forEach(fruit -> {
			builder(ItemTags.LEAVES).add(key(fruit.leaves().asItem()));
			builder(ItemTags.SAPLINGS).add(key(fruit.sapling().asItem()));
			// Apples are in here already.
			if (fruit.food() != Items.APPLE) {
				builder(ConventionalItemTags.FRUIT_FOODS).add(key(fruit.food()));
			}
		});
		builder(ConventionalItemTags.JUICE_DRINKS).add(key(ModItems.ORANGE_JUICE));
	}

	private static ResourceKey<Item> key(Item item) {
		return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
	}
}
