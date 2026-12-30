package com.jeconfections.worldgen;

import com.jeconfections.JEConfections;
import com.jeconfections.plant.Fruit;
import com.jeconfections.plant.ModPlants;
import com.jeconfections.plant.Vegetable;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Adds the plants to vanilla's biomes. The features themselves are made by ModWorldGenProvider. */
public final class ModWorldGen {
	public static final ResourceKey<Feature> FRUIT_TREES = ResourceKey.create(Registries.FEATURE, JEConfections.id("fruit_trees"));
	public static final ResourceKey<PlacedFeature> PLACED_FRUIT_TREES = ResourceKey.create(Registries.PLACED_FEATURE, JEConfections.id("fruit_trees"));

	private ModWorldGen() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, JEConfections.id("fruit_trees"), FruitTreesFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, JEConfections.id("grown_fruit_tree"), GrownFruitTreeFeature.CODEC);

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
				BiomeModifications.addFeature(BiomeSelectors.tag(vegetable.biomes(rarity)), GenerationStep.Decoration.VEGETAL_DECORATION, vegetable.patch(rarity));
			}
		}
		// Added features run after the biome's own, so its trees are already standing.
		BiomeModifications.addFeature(
				context -> ModPlants.FRUITS.stream().anyMatch(fruit -> context.hasTag(fruit.commonBiomes()) || context.hasTag(fruit.uncommonBiomes())),
				GenerationStep.Decoration.VEGETAL_DECORATION, PLACED_FRUIT_TREES);
	}

	public static FruitTree tree(Fruit fruit) {
		return new FruitTree(fruit.log(), fruit.treeLeaves(), fruit.leaves());
	}
}
