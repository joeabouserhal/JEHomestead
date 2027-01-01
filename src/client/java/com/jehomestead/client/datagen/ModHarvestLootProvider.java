package com.jehomestead.client.datagen;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.VanillaOrchidBlock;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableSubProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** What is picked from ripe fruit leaves, as from vanilla's berry bushes. */
public class ModHarvestLootProvider extends SimpleFabricLootTableSubProvider {
	public ModHarvestLootProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries, LootContextParamSets.BLOCK_INTERACT);
	}

	@Override
	public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> tables) {
		ModPlants.FRUITS.forEach(fruit -> tables.accept(fruit.harvest(), oneOrTwo(fruit.food())));
		tables.accept(VanillaOrchidBlock.HARVEST, oneOrTwo(ModPlants.VANILLA_BEANS));
	}

	private static LootTable.Builder oneOrTwo(Item item) {
		return LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 2)))));
	}

	@Override
	public String getName() {
		return "JEHomestead harvests";
	}
}
