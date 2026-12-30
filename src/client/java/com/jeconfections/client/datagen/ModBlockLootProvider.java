package com.jeconfections.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.jeconfections.block.Counters;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.plant.Fruit;
import com.jeconfections.plant.FruitLeavesBlock;
import com.jeconfections.plant.ModPlants;
import com.jeconfections.plant.RiceBlock;
import com.jeconfections.plant.Vegetable;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public class ModBlockLootProvider extends FabricBlockLootSubProvider {
	public ModBlockLootProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generate() {
		dropSelf(ModBlocks.PLATE);
		dropSelf(ModBlocks.CUTTING_BOARD);
		// Keeps a name given on an anvil. The contents drop by themselves.
		add(ModBlocks.BLENDER, createNameableBlockEntityTable(ModBlocks.BLENDER));
		Counters.ALL.forEach(counter -> dropSelf(counter.plain()));
		Counters.storageBlocks().forEach(counter -> add(counter, createNameableBlockEntityTable(counter)));
		ModPlants.VEGETABLES.forEach(vegetable -> {
			add(vegetable.crop(), crop(vegetable));
			add(vegetable.wild(), applyExplosionDecay(vegetable.wild(), LootTable.lootTable()
					.withPool(pool(vegetable.wild()).add(oneOrTwo(vegetable.food())))
					.withPool(pool(vegetable.wild()).add(oneOrTwo(vegetable.seeds())))));
		});
		ModPlants.FRUITS.forEach(fruit -> {
			add(fruit.leaves(), leaves(fruit));
			dropSelf(fruit.sapling());
		});
	}

	/** Gives the vegetable and, like vanilla's wheat, more seeds with Fortune. */
	private LootTable.Builder crop(Vegetable vegetable) {
		LootItemCondition.Builder ripe = has(vegetable.crop(), CropBlock.AGE, CropBlock.MAX_AGE);
		return applyExplosionDecay(vegetable.crop(), LootTable.lootTable()
				.withPool(pool(vegetable.crop())
						.add(oneOrTwo(vegetable.food()).when(ripe).otherwise(LootItem.lootTableItem(vegetable.seeds()))))
				.withPool(pool(vegetable.crop())
						.when(ripe)
						.add(LootItem.lootTableItem(vegetable.seeds())
								.apply(ApplyBonusCount.addBonusBinomialDistributionCount(enchantments.getOrThrow(Enchantments.FORTUNE), 0.5714286F, 3)))));
	}

	/** Of a plant that is two blocks tall, only the lower half drops something. */
	private LootPool.Builder pool(Block plant) {
		LootPool.Builder pool = LootPool.lootPool();
		return plant instanceof RiceBlock ? pool.when(MatchBlock.blockMatches(blocks, plant,
				StatePropertiesPredicate.Builder.properties().hasProperty(RiceBlock.HALF, DoubleBlockHalf.LOWER))) : pool;
	}

	/** The same as vanilla's leaves, and ripe fruit falls out no matter how they are broken. */
	private LootTable.Builder leaves(Fruit fruit) {
		return createLeavesDrops(fruit.leaves(), fruit.sapling(), NORMAL_LEAVES_SAPLING_CHANCES)
				.withPool(LootPool.lootPool()
						.when(has(fruit.leaves(), FruitLeavesBlock.AGE, FruitLeavesBlock.RIPE))
						.add(applyExplosionDecay(fruit.leaves(), oneOrTwo(fruit.food()))));
	}

	private LootItemCondition.Builder has(Block block, IntegerProperty age, int value) {
		return MatchBlock.blockMatches(blocks, block, StatePropertiesPredicate.Builder.properties().hasProperty(age, value));
	}

	private static LootItem.Builder<?> oneOrTwo(Item item) {
		return LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 2)));
	}
}
