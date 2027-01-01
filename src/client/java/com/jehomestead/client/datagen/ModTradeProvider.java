package com.jehomestead.client.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.jehomestead.JEHomestead;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.VillagerTradeTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.functions.SetItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * What farmers, butchers and wandering traders trade. A villager picks two trades for each level, so there are
 * never more of these than vanilla's own at the first three levels. A wandering trader picks five of about 90.
 */
public class ModTradeProvider extends FabricDynamicRegistryProvider {
	private static final float REPUTATION_DISCOUNT = 0.05F;
	private static final List<Trade> TRADES = new ArrayList<>();

	private record Trade(ResourceKey<VillagerTrade> key, TagKey<VillagerTrade> level, VillagerTrade.Builder trade) {
	}

	static {
		// Vegetables are worth as much as vanilla's wheat. Butchers want a little less meat if it is already cut.
		buys("farmer/1/tomato", VillagerTradeTags.FARMER_LEVEL_1, ModItems.TOMATO, 20, 2);
		buys("farmer/1/onion", VillagerTradeTags.FARMER_LEVEL_1, ModItems.ONION, 20, 2);
		buys("farmer/2/corn", VillagerTradeTags.FARMER_LEVEL_2, ModItems.CORN, 20, 10);
		oneOf(sells("farmer/2/emerald_seeds", VillagerTradeTags.FARMER_LEVEL_2, 1, ModPlants.VEGETABLES.getFirst().seeds(), 3, 5),
				ModPlants.VEGETABLES.stream().map(Vegetable::seeds).toList());
		buys("farmer/3/bell_pepper", VillagerTradeTags.FARMER_LEVEL_3, ModItems.BELL_PEPPER, 20, 20);
		buys("farmer/3/rice", VillagerTradeTags.FARMER_LEVEL_3, ModItems.RICE, 20, 20);
		oneOf(sells("farmer/4/emerald_sapling", VillagerTradeTags.FARMER_LEVEL_4, 3, ModPlants.FRUITS.getFirst().sapling().asItem(), 1, 15),
				ModPlants.FRUITS.stream().map(fruit -> fruit.sapling().asItem()).toList());

		buys("butcher/1/raw_bacon", VillagerTradeTags.BUTCHER_LEVEL_1, ModItems.RAW_BACON, 18, 2);
		sells("butcher/2/emerald_bacon", VillagerTradeTags.BUTCHER_LEVEL_2, 1, ModItems.BACON, 12, 5);
		buys("butcher/3/raw_beef_patty", VillagerTradeTags.BUTCHER_LEVEL_3, ModItems.RAW_BEEF_PATTY, 18, 20);
		buys("butcher/4/raw_mutton_chop", VillagerTradeTags.BUTCHER_LEVEL_4, ModItems.RAW_MUTTON_CHOP, 12, 30);
		sells("butcher/4/emerald_hamburger", VillagerTradeTags.BUTCHER_LEVEL_4, 1, ModItems.HAMBURGER, 3, 15);
		sells("butcher/5/emerald_full_breakfast", VillagerTradeTags.BUTCHER_LEVEL_5, 1, ModItems.FULL_BREAKFAST, 2, 30);

		// The same prices as for vanilla's seeds and saplings.
		ModPlants.VEGETABLES.forEach(vegetable -> wandering(vegetable.seeds(), 1, 12));
		wandering(ModPlants.VANILLA_BEANS, 1, 12);
		ModPlants.FRUITS.forEach(fruit -> wandering(fruit.sapling().asItem(), 5, 8));
	}

	public ModTradeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	public static void build(RegistrySetBuilder registries) {
		registries.add(Registries.VILLAGER_TRADE, context -> TRADES.forEach(trade -> context.register(trade.key, trade.trade.build())));
	}

	@Override
	protected void configure(HolderLookup.Provider registries, Entries entries) {
		entries.addAll(registries.lookupOrThrow(Registries.VILLAGER_TRADE));
	}

	private static void buys(String name, TagKey<VillagerTrade> level, Item item, int count, int xp) {
		add(name + "_emerald", level, VillagerTrade.builder(new TradeCost(item, count), new ItemStackTemplate(Items.EMERALD), 16, xp, REPUTATION_DISCOUNT));
	}

	private static VillagerTrade.Builder sells(String name, TagKey<VillagerTrade> level, int emeralds, Item item, int count, int xp) {
		return add(name, level, VillagerTrade.builder(new TradeCost(Items.EMERALD, emeralds), new ItemStackTemplate(item, count), 12, xp, REPUTATION_DISCOUNT));
	}

	private static void wandering(Item item, int emeralds, int maxUses) {
		add("wandering_trader/emerald_" + item.builtInRegistryHolder().key().identifier().getPath(), VillagerTradeTags.WANDERING_TRADER_COMMON,
				VillagerTrade.builder(new TradeCost(Items.EMERALD, emeralds), new ItemStackTemplate(item), maxUses, 1, REPUTATION_DISCOUNT));
	}

	private static VillagerTrade.Builder add(String name, TagKey<VillagerTrade> level, VillagerTrade.Builder trade) {
		TRADES.add(new Trade(ResourceKey.create(Registries.VILLAGER_TRADE, JEHomestead.id(name)), level, trade));
		return trade;
	}

	/** Each villager sells one of these, all equally likely. The second replaces the first half of the time, the third a third of the time, and so on. */
	private static void oneOf(VillagerTrade.Builder trade, List<Item> items) {
		for (int i = 1; i < items.size(); i++) {
			Holder<Item> item = items.get(i).builtInRegistryHolder();
			float chance = 1F / (i + 1);
			trade.addModifier(() -> new SetItemFunction(Optional.of(Holder.direct(LootItemRandomChanceCondition.randomChance(chance).build())), item));
		}
	}

	@Override
	public String getName() {
		return "JEHomestead villager trades";
	}

	/** Adds each trade to the villagers of its level. */
	public static class Tags extends FabricTagsProvider<VillagerTrade> {
		public Tags(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, Registries.VILLAGER_TRADE, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			TRADES.forEach(trade -> builder(trade.level).add(trade.key));
		}
	}
}
