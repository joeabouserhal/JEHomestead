package com.jehomestead.client.datagen;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import com.jehomestead.item.ModItems;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.worldgen.ModChestLoot;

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
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** What {@link ModChestLoot} adds to vanilla's chests: one stack, in a bit more than half of them. */
public class ModChestLootProvider extends SimpleFabricLootTableSubProvider {
	private static final float CHANCE = 0.6F;

	public ModChestLootProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries, LootContextParamSets.CHEST);
	}

	@Override
	public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> tables) {
		LootPool.Builder house = pool()
				.add(stack(ModItems.CHEESE, 3, 1, 3))
				.add(stack(ModItems.SWEET_BERRY_JAM, 3, 1, 2))
				.add(stack(ModItems.APPLE_PIE, 3, 1, 1))
				.add(stack(ModItems.BANANA_BREAD, 3, 1, 1));
		ModPlants.VEGETABLES.forEach(vegetable -> house
				.add(stack(vegetable.food(), 2, 1, 4))
				.add(stack(vegetable.seeds(), 2, 1, 3)));
		add(tables, ModChestLoot.VILLAGE_HOUSE, house);

		add(tables, ModChestLoot.VILLAGE_BUTCHER, pool()
				.add(stack(ModItems.RAW_BACON, 3, 3, 6))
				.add(stack(ModItems.RAW_BEEF_PATTY, 3, 2, 4))
				.add(stack(ModItems.RAW_MUTTON_CHOP, 3, 2, 4))
				.add(stack(ModItems.RAW_CHICKEN_STRIP, 3, 3, 6))
				.add(stack(ModItems.KNIFE, 2, 1, 1)));

		add(tables, ModChestLoot.VILLAGE_FISHER, pool()
				.add(stack(ModItems.RAW_COD_FILLET, 3, 2, 4))
				.add(stack(ModItems.RAW_SALMON_SLICE, 3, 2, 4))
				.add(stack(ModItems.RICE, 3, 2, 5))
				.add(stack(seeds(ModItems.RICE), 2, 2, 4))
				.add(stack(ModItems.SALMON_ROLL, 2, 1, 3)));

		add(tables, ModChestLoot.SHIPWRECK, pool()
				.add(stack(ModItems.ORANGE, 4, 2, 5))
				.add(stack(ModItems.RICE, 4, 3, 8))
				.add(stack(ModItems.ONION, 3, 2, 5))
				.add(stack(ModItems.CORN, 3, 2, 5))
				.add(stack(ModItems.PLUM_JAM, 2, 1, 3))
				.add(stack(seeds(ModItems.RICE), 2, 2, 4))
				.add(stack(sapling(ModItems.ORANGE), 1, 1, 1)));

		add(tables, ModChestLoot.JUNGLE_TEMPLE, pool()
				.add(stack(ModItems.BANANA, 4, 2, 5))
				.add(stack(ModItems.CHOCOLATE_BAR, 3, 1, 3))
				.add(stack(ModPlants.VANILLA_BEANS, 3, 2, 4))
				.add(stack(seeds(ModItems.CORN), 3, 2, 4))
				.add(stack(seeds(ModItems.BELL_PEPPER), 3, 2, 4))
				.add(stack(sapling(ModItems.BANANA), 2, 1, 2)));
	}

	private static void add(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> tables, ResourceKey<LootTable> key, LootPool.Builder pool) {
		tables.accept(key, LootTable.lootTable().withPool(pool));
	}

	private static LootPool.Builder pool() {
		return LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(CHANCE));
	}

	private static LootItem.Builder<?> stack(Item item, int weight, int least, int most) {
		LootItem.Builder<?> entry = LootItem.lootTableItem(item).setWeight(weight);
		return most == 1 ? entry : entry.apply(SetItemCountFunction.setCount(ContextIntProviders.between(least, most)));
	}

	private static Item seeds(Item food) {
		return ModPlants.VEGETABLES.stream().filter(vegetable -> vegetable.food() == food).map(Vegetable::seeds).findFirst().orElseThrow();
	}

	private static Item sapling(Item food) {
		return ModPlants.FRUITS.stream().filter(fruit -> fruit.food() == food).map(Fruit::sapling).findFirst().orElseThrow().asItem();
	}

	@Override
	public String getName() {
		return "JEHomestead chest loot";
	}
}
