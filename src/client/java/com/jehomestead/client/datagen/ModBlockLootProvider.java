package com.jehomestead.client.datagen;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.jehomestead.block.Chests;
import com.jehomestead.block.ChurchCandleBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.Cushion;
import com.jehomestead.block.Dining;
import com.jehomestead.block.TallCabinetBlock;
import com.jehomestead.block.Icons;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.SeatBlock;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.Trim;
import com.jehomestead.block.Windows;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.FruitLeavesBlock;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.RiceBlock;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public class ModBlockLootProvider extends FabricBlockLootSubProvider {
	public ModBlockLootProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generate() {
		Tableware.blocks().forEach(this::dropSelf);
		dropSelf(ModBlocks.CUTTING_BOARD);
		dropSelf(ModBlocks.GLASS_CUTTER);
		dropSelf(ModBlocks.CAKE_STAND);
		add(ModBlocks.CHURCH_CANDLE, LootTable.lootTable().withPool(LootPool.lootPool().add(churchCandles())));
		dropSelf(ModBlocks.BREAD_BASKET);
		Counters.displayCases().forEach(this::dropSelf);
		Counters.drinksRacks().forEach(this::dropSelf);
		dropSelf(ModBlocks.UTENSIL_RAIL);
		dropSelf(ModBlocks.RANGE_HOOD);
		dropSelf(ModBlocks.FURNITURE_WORKBENCH);
		// Keeps a name given on an anvil. The contents drop by themselves.
		add(ModBlocks.BLENDER, createNameableBlockEntityTable(ModBlocks.BLENDER));
		add(ModBlocks.STOVE, createNameableBlockEntityTable(ModBlocks.STOVE));
		add(ModBlocks.BAKERS_OVEN, createNameableBlockEntityTable(ModBlocks.BAKERS_OVEN));
		dropSelf(ModBlocks.COOKING_STATION);
		Dining.ALL.forEach(set -> {
			dropSelf(set.table());
			add(set.chair(), seat(set.chair()));
			add(set.stool(), seat(set.stool()));
		});
		Counters.ALL.stream().flatMap(counter -> Stream.of(counter.plain(), counter.sink())).forEach(counter -> add(counter, createSingleItemTable(counter).apply(top(counter))));
		Counters.wallCabinets().forEach(cabinet -> add(cabinet, storage(cabinet)));
		Counters.storageBlocks().forEach(counter -> add(counter, storage(counter).apply(top(counter))));
		Windows.ALL.forEach(window -> add(window.block(), createSingleItemTable(window.block()).apply(trim(window.block(), Trim.PROPERTY))));
		add(ModBlocks.PENDANT_LAMP, createSingleItemTable(ModBlocks.PENDANT_LAMP).apply(trim(ModBlocks.PENDANT_LAMP, PendantLampBlock.TRIM)));
		Curtains.blocks().forEach(this::dropSelf);
		Icons.blocks().forEach(this::dropSelf);
		add(ModBlocks.FREEZER, storage(ModBlocks.FREEZER));
		Chests.blocks().forEach(chest -> add(chest, createNameableBlockEntityTable(chest)));
		add(ModBlocks.FRIDGE, tallStorage(ModBlocks.FRIDGE));
		Counters.pantries().forEach(pantry -> add(pantry, tallStorage(pantry)));
		ModPlants.VEGETABLES.forEach(vegetable -> {
			add(vegetable.crop(), crop(vegetable));
			add(vegetable.wild(), applyExplosionDecay(vegetable.wild(), LootTable.lootTable()
					.withPool(pool(vegetable.wild()).add(oneOrTwo(vegetable.food())))
					.withPool(pool(vegetable.wild()).add(oneOrTwo(vegetable.seeds())))));
		});
		// Like cocoa.
		add(ModPlants.VANILLA_ORCHID, LootTable.lootTable().withPool(LootPool.lootPool().add(applyExplosionDecay(ModPlants.VANILLA_ORCHID, LootItem.lootTableItem(ModPlants.VANILLA_BEANS)
				.apply(SetItemCountFunction.setCount(ContextIntProviders.between(2, 3)).when(MatchBlock.blockMatches(blocks, ModPlants.VANILLA_ORCHID,
						StatePropertiesPredicate.Builder.properties().hasProperty(CocoaBlock.AGE, CocoaBlock.MAX_AGE))))))));
		ModPlants.FRUITS.forEach(fruit -> {
			add(fruit.leaves(), leaves(fruit));
			dropSelf(fruit.sapling());
			dropPottedContents(fruit.pottedSapling());
		});
	}

	/** As many as stand there. */
	private LootItem.Builder<?> churchCandles() {
		LootItem.Builder<?> candle = LootItem.lootTableItem(ModBlocks.CHURCH_CANDLE);

		for (int count = 2; count <= ChurchCandleBlock.PLACES.size(); count++) {
			candle.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(count)).when(MatchBlock.blockMatches(blocks, ModBlocks.CHURCH_CANDLE,
					StatePropertiesPredicate.Builder.properties().hasProperty(ChurchCandleBlock.CANDLES, count))));
		}

		return applyExplosionDecay(ModBlocks.CHURCH_CANDLE, candle);
	}

	/** Keeps its name and its upgrade. The contents drop by themselves. */
	private LootTable.Builder storage(Block block) {
		return createSingleItemTable(block).apply(nameAndTier());
	}

	/** Only the lower half drops it. */
	private LootTable.Builder tallStorage(Block block) {
		return LootTable.lootTable().withPool(applyExplosionCondition(block, LootPool.lootPool().add(LootItem.lootTableItem(block)
				.when(MatchBlock.blockMatches(blocks, block, StatePropertiesPredicate.Builder.properties().hasProperty(TallCabinetBlock.HALF, DoubleBlockHalf.LOWER)))
				.apply(nameAndTier()))));
	}

	private static LootItemConditionalFunction.Builder<?> nameAndTier() {
		return CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY).include(DataComponents.CUSTOM_NAME).include(ModBlocks.STORAGE_TIER);
	}

	/** Keeps a stone top. Counters with a wooden top stay the same as new ones, so that they stack. */
	private LootItemConditionalFunction.Builder<?> top(Block counter) {
		return CopyBlockState.copyState(counter).copy(Countertop.PROPERTY).when(MatchBlock.blockMatches(blocks, counter,
				StatePropertiesPredicate.Builder.properties().hasProperty(Countertop.PROPERTY, Countertop.WOOD)).invert());
	}

	/** Keeps the trim. Black ones stay the same as new ones, so that they stack. */
	private LootItemConditionalFunction.Builder<?> trim(Block block, EnumProperty<Trim> property) {
		return CopyBlockState.copyState(block).copy(property).when(MatchBlock.blockMatches(blocks, block,
				StatePropertiesPredicate.Builder.properties().hasProperty(property, Trim.BLACK)).invert());
	}

	/** Drops the wool of its cushion too. */
	private LootTable.Builder seat(Block seat) {
		LootPool.Builder wool = LootPool.lootPool();

		for (Cushion cushion : Cushion.values()) {
			if (cushion != Cushion.NONE) {
				wool.add(LootItem.lootTableItem(cushion.wool()).when(MatchBlock.blockMatches(blocks, seat,
						StatePropertiesPredicate.Builder.properties().hasProperty(SeatBlock.CUSHION, cushion))));
			}
		}

		return createSingleItemTable(seat).withPool(applyExplosionCondition(seat, wool));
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
