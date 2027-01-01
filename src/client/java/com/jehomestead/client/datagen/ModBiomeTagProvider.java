package com.jehomestead.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.plant.Vegetable.Rarity;
import com.jehomestead.worldgen.ModWorldGen;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Where each plant grows, and how often. */
public class ModBiomeTagProvider extends FabricTagsProvider<Biome> {
	private static final List<ResourceKey<Biome>> SAVANNAS = List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
	private static final List<ResourceKey<Biome>> PLAINS = List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
	private static final List<ResourceKey<Biome>> TAIGAS = List.of(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
	private static final List<ResourceKey<Biome>> JUNGLES = List.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);

	public ModBiomeTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, Registries.BIOME, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		vegetable("tomato", SAVANNAS, PLAINS, List.of(Biomes.FOREST, Biomes.SPARSE_JUNGLE));
		vegetable("lettuce", List.of(Biomes.MEADOW),
				List.of(Biomes.PLAINS, Biomes.FLOWER_FOREST, Biomes.CHERRY_GROVE),
				List.of(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.RIVER));
		vegetable("onion", TAIGAS,
				List.of(Biomes.PLAINS, Biomes.MEADOW, Biomes.WINDSWEPT_FOREST),
				List.of(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST));
		vegetable("corn", PLAINS, SAVANNAS, List.of(Biomes.FLOWER_FOREST, Biomes.RIVER));
		vegetable("bell_pepper", JUNGLES, SAVANNAS, List.of(Biomes.SWAMP));
		vegetable("cucumber", List.of(Biomes.SWAMP),
				List.of(Biomes.FLOWER_FOREST, Biomes.PLAINS),
				List.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.MANGROVE_SWAMP));
		vegetable("chickpea", SAVANNAS, PLAINS, List.of(Biomes.WOODED_BADLANDS, Biomes.SPARSE_JUNGLE));
		vegetable("parsley", List.of(Biomes.FLOWER_FOREST, Biomes.MEADOW),
				List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST),
				List.of(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST));
		vegetable("eggplant", JUNGLES, SAVANNAS, List.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP));
		vegetable("rice", List.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP), JUNGLES,
				List.of(Biomes.PLAINS, Biomes.FOREST));
		builder(vegetable("cucumber").biomes(Rarity.RIVERBANK)).add(Biomes.RIVER);
		builder(vegetable("rice").biomes(Rarity.RIVERBANK)).add(Biomes.RIVER);

		fruit("apple", List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.MEADOW),
				List.of(Biomes.DARK_FOREST, Biomes.SWAMP, Biomes.RIVER, Biomes.WOODED_BADLANDS,
						Biomes.WINDSWEPT_FOREST, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS,
						Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA,
						Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE));
		fruit("pear", List.of(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST),
				List.of(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.DARK_FOREST, Biomes.MEADOW));
		fruit("sweet_cherry", List.of(Biomes.CHERRY_GROVE), List.of());
		fruit("plum", List.of(Biomes.DARK_FOREST), List.of());
		fruit("orange", List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU), List.of(Biomes.WINDSWEPT_SAVANNA));
		fruit("lemon", List.of(Biomes.WINDSWEPT_SAVANNA), List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU));
		fruit("banana", List.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE), List.of(Biomes.BAMBOO_JUNGLE));
		JUNGLES.forEach(builder(ModWorldGen.GROWS_VANILLA)::add);
	}

	private void vegetable(String name, List<ResourceKey<Biome>> common, List<ResourceKey<Biome>> uncommon, List<ResourceKey<Biome>> rare) {
		Vegetable vegetable = vegetable(name);
		builder(vegetable.biomes(Rarity.RIVERBANK));
		common.forEach(builder(vegetable.biomes(Rarity.COMMON))::add);
		uncommon.forEach(builder(vegetable.biomes(Rarity.UNCOMMON))::add);
		rare.forEach(builder(vegetable.biomes(Rarity.RARE))::add);
	}

	private static Vegetable vegetable(String name) {
		return ModPlants.VEGETABLES.stream().filter(entry -> entry.name().equals(name)).findFirst().orElseThrow();
	}

	private void fruit(String name, List<ResourceKey<Biome>> common, List<ResourceKey<Biome>> uncommon) {
		Fruit fruit = ModPlants.FRUITS.stream().filter(entry -> entry.name().equals(name)).findFirst().orElseThrow();
		common.forEach(builder(fruit.commonBiomes())::add);
		uncommon.forEach(builder(fruit.uncommonBiomes())::add);
	}
}
