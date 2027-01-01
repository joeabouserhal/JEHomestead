package com.jehomestead.client.datagen;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.jehomestead.block.Chests;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Dining;
import com.jehomestead.block.Icons;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.Windows;
import com.jehomestead.plant.ModPlants;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;

public class ModBlockTagProvider extends FabricTagsProvider.BlockTagsProvider {
	public ModBlockTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		builder(BlockTags.MINEABLE_WITH_AXE).add(key(ModBlocks.CUTTING_BOARD)).add(key(ModBlocks.GLASS_CUTTER)).add(key(ModBlocks.FURNITURE_WORKBENCH)).add(key(ModBlocks.BREAD_BASKET));
		// Like vanilla's glass, no water drips through it.
		Windows.ALL.stream().filter(window -> window.shape() == Windows.Shape.BLOCK).forEach(window -> builder(BlockTags.IMPERMEABLE).add(key(window.block())));
		Counters.displayCases().forEach(display -> builder(BlockTags.MINEABLE_WITH_AXE).add(key(display)));
		// Lets flint and steel, fire charges and burning arrows light them.
		builder(BlockTags.CANDLES).add(key(ModBlocks.CHURCH_CANDLE));
		Icons.blocks().forEach(block -> builder(BlockTags.MINEABLE_WITH_AXE).add(key(block)));
		Dining.blocks().forEach(block -> builder(BlockTags.MINEABLE_WITH_AXE).add(key(block)));
		Tableware.wooden().forEach(block -> builder(BlockTags.MINEABLE_WITH_AXE).add(key(block)));
		Counters.blocks().forEach(counter -> builder(BlockTags.MINEABLE_WITH_AXE).add(key(counter)));
		Counters.storageBlocks().forEach(counter -> builder(BlockTags.GUARDED_BY_PIGLINS).add(key(counter)));
		Counters.drinksRacks().forEach(rack -> builder(BlockTags.MINEABLE_WITH_AXE).add(key(rack)));
		Stream.concat(Counters.wallCabinets(), Counters.pantries()).forEach(cabinet -> {
			builder(BlockTags.MINEABLE_WITH_AXE).add(key(cabinet));
			builder(BlockTags.GUARDED_BY_PIGLINS).add(key(cabinet));
		});
		builder(BlockTags.GUARDED_BY_PIGLINS).add(key(ModBlocks.FRIDGE)).add(key(ModBlocks.FREEZER));
		builder(BlockTags.MINEABLE_WITH_PICKAXE).add(key(ModBlocks.BLENDER)).add(key(ModBlocks.PENDANT_LAMP)).add(key(ModBlocks.RANGE_HOOD)).add(key(ModBlocks.UTENSIL_RAIL)).add(key(ModBlocks.STOVE)).add(key(ModBlocks.BAKERS_OVEN)).add(key(ModBlocks.COOKING_STATION)).add(key(ModBlocks.FRIDGE)).add(key(ModBlocks.FREEZER));
		Chests.blocks().forEach(chest -> {
			builder(BlockTags.MINEABLE_WITH_AXE).add(key(chest));
			builder(BlockTags.GUARDED_BY_PIGLINS).add(key(chest));
			builder(ConventionalBlockTags.CHESTS).add(key(chest));
		});
		// These would break it no matter how much it withstands.
		builder(BlockTags.WITHER_IMMUNE).add(key(Chests.of(StorageTier.NETHERITE).block()));
		builder(BlockTags.DRAGON_IMMUNE).add(key(Chests.of(StorageTier.NETHERITE).block()));
		ModPlants.VEGETABLES.forEach(vegetable -> {
			builder(BlockTags.CROPS).add(key(vegetable.crop()));
			builder(BlockTags.SWORD_EFFICIENT).add(key(vegetable.wild()));
			// Like flowers and grass, these may not get in the way of a growing tree.
			builder(BlockTags.REPLACEABLE_BY_TREES).add(key(vegetable.wild()));

			if (!vegetable.growsInWater()) {
				builder(BlockTags.MAINTAINS_FARMLAND).add(key(vegetable.crop()));
			}
		});
		// Like cocoa.
		builder(BlockTags.MINEABLE_WITH_AXE).add(key(ModPlants.VANILLA_ORCHID));
		builder(BlockTags.SWORD_EFFICIENT).add(key(ModPlants.VANILLA_ORCHID));
		ModPlants.FRUITS.forEach(fruit -> {
			builder(BlockTags.LEAVES).add(key(fruit.leaves()));
			builder(BlockTags.SAPLINGS).add(key(fruit.sapling()));
			builder(BlockTags.FLOWER_POTS).add(key(fruit.pottedSapling()));
		});
	}

	private static ResourceKey<Block> key(Block block) {
		return BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow();
	}
}
