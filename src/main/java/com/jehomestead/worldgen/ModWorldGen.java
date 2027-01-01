package com.jehomestead.worldgen;

import com.jehomestead.JEHomestead;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Adds the plants to vanilla's biomes. The features themselves are made by ModWorldGenProvider. */
public final class ModWorldGen {
	public static final ResourceKey<Feature> FRUIT_TREES = ResourceKey.create(Registries.FEATURE, JEHomestead.id("fruit_trees"));
	public static final ResourceKey<PlacedFeature> PLACED_FRUIT_TREES = ResourceKey.create(Registries.PLACED_FEATURE, JEHomestead.id("fruit_trees"));
	public static final ResourceKey<Feature> VANILLA_ORCHIDS = ResourceKey.create(Registries.FEATURE, JEHomestead.id("vanilla_orchids"));
	public static final ResourceKey<PlacedFeature> PLACED_VANILLA_ORCHIDS = ResourceKey.create(Registries.PLACED_FEATURE, JEHomestead.id("vanilla_orchids"));
	/** The biomes where orchids climb some of the jungle trees. Data packs can change this tag. */
	public static final TagKey<Biome> GROWS_VANILLA = TagKey.create(Registries.BIOME, JEHomestead.id("grows_vanilla"));
	/** One in this many jungle trees has an orchid. */
	public static final int ORCHID_TREES = 8;

	private ModWorldGen() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, JEHomestead.id("fruit_trees"), FruitTreesFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, JEHomestead.id("grown_fruit_tree"), GrownFruitTreeFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, JEHomestead.id("vanilla_orchids"), VanillaOrchidsFeature.CODEC);

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
				BiomeModifications.addFeature(BiomeSelectors.tag(vegetable.biomes(rarity)), GenerationStep.Decoration.VEGETAL_DECORATION, vegetable.patch(rarity));
			}
		}
		// Added features run after the biome's own, so its trees are already standing.
		BiomeModifications.addFeature(
				context -> ModPlants.FRUITS.stream().anyMatch(fruit -> context.hasTag(fruit.commonBiomes()) || context.hasTag(fruit.uncommonBiomes())),
				GenerationStep.Decoration.VEGETAL_DECORATION, PLACED_FRUIT_TREES);
		BiomeModifications.addFeature(BiomeSelectors.tag(GROWS_VANILLA), GenerationStep.Decoration.VEGETAL_DECORATION, PLACED_VANILLA_ORCHIDS);
	}

	public static FruitTree tree(Fruit fruit) {
		return new FruitTree(fruit.log(), fruit.treeLeaves(), fruit.leaves());
	}
}
