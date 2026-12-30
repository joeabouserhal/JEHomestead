package com.jeconfections.worldgen;

import java.util.Map;

import com.jeconfections.JEConfections;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;

/** Puts food and seeds into some of vanilla's chests. What is in each is written by ModChestLootProvider, and data packs can change it. */
public final class ModChestLoot {
	public static final ResourceKey<LootTable> VILLAGE_HOUSE = key("village_house");
	public static final ResourceKey<LootTable> VILLAGE_BUTCHER = key("village_butcher");
	public static final ResourceKey<LootTable> VILLAGE_FISHER = key("village_fisher");
	public static final ResourceKey<LootTable> SHIPWRECK = key("shipwreck");
	public static final ResourceKey<LootTable> JUNGLE_TEMPLE = key("jungle_temple");

	/** Vanilla's chests, and what is added to each. */
	public static final Map<ResourceKey<LootTable>, ResourceKey<LootTable>> ADDED = Map.of(
			BuiltInLootTables.VILLAGE_PLAINS_HOUSE, VILLAGE_HOUSE,
			BuiltInLootTables.VILLAGE_SAVANNA_HOUSE, VILLAGE_HOUSE,
			BuiltInLootTables.VILLAGE_TAIGA_HOUSE, VILLAGE_HOUSE,
			BuiltInLootTables.VILLAGE_SNOWY_HOUSE, VILLAGE_HOUSE,
			BuiltInLootTables.VILLAGE_DESERT_HOUSE, VILLAGE_HOUSE,
			BuiltInLootTables.VILLAGE_BUTCHER, VILLAGE_BUTCHER,
			BuiltInLootTables.VILLAGE_FISHER, VILLAGE_FISHER,
			BuiltInLootTables.SHIPWRECK_SUPPLY, SHIPWRECK,
			BuiltInLootTables.JUNGLE_TEMPLE, JUNGLE_TEMPLE);

	private ModChestLoot() {
	}

	public static void initialize() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			// Also chests that a data pack replaces, because the Villager Trade Rebalance experiment does that.
			if (ADDED.containsKey(key)) {
				table.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(
						registries.lookupOrThrow(Registries.LOOT_TABLE).getOrThrow(ADDED.get(key)))));
			}
		});
	}

	private static ResourceKey<LootTable> key(String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, JEConfections.id("chests/" + name));
	}
}
