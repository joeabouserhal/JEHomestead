package com.jehomestead.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.jehomestead.JEHomestead;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.worldgen.ModChestLoot;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Trades of real villagers, and what vanilla's chests hold. */
public class VillageGameTests {
	private static final int VILLAGERS = 250;
	private static final int CHESTS = 1000;

	@GameTest
	public void farmersTradeVegetablesSeedsAndSaplings(GameTestHelper helper) {
		assertTrades(helper, VillagerProfession.FARMER, 1, Set.of(ModItems.TOMATO, ModItems.ONION), Set.of());
		assertTrades(helper, VillagerProfession.FARMER, 2, Set.of(ModItems.CORN),
				ModPlants.VEGETABLES.stream().map(vegetable -> vegetable.seeds()).collect(Collectors.toSet()));
		assertTrades(helper, VillagerProfession.FARMER, 3, Set.of(ModItems.BELL_PEPPER, ModItems.RICE), Set.of());
		assertTrades(helper, VillagerProfession.FARMER, 4, Set.of(),
				ModPlants.FRUITS.stream().map(fruit -> fruit.sapling().asItem()).collect(Collectors.toSet()));
		assertTrades(helper, VillagerProfession.FARMER, 5, Set.of(), Set.of());
		helper.succeed();
	}

	@GameTest
	public void butchersTradeCutsAndDishes(GameTestHelper helper) {
		assertTrades(helper, VillagerProfession.BUTCHER, 1, Set.of(ModItems.RAW_BACON), Set.of());
		assertTrades(helper, VillagerProfession.BUTCHER, 2, Set.of(), Set.of(ModItems.BACON));
		assertTrades(helper, VillagerProfession.BUTCHER, 3, Set.of(ModItems.RAW_BEEF_PATTY), Set.of());
		assertTrades(helper, VillagerProfession.BUTCHER, 4, Set.of(ModItems.RAW_MUTTON_CHOP), Set.of(ModItems.HAMBURGER));
		assertTrades(helper, VillagerProfession.BUTCHER, 5, Set.of(), Set.of(ModItems.FULL_BREAKFAST));
		helper.succeed();
	}

	/** Every seed and sapling at vanilla's prices, and still mostly vanilla's own trades. */
	@GameTest
	public void wanderingTradersSellSeedsAndSaplings(GameTestHelper helper) {
		Set<Item> seeds = ModPlants.VEGETABLES.stream().map(vegetable -> vegetable.seeds()).collect(Collectors.toSet());
		seeds.add(ModPlants.VANILLA_BEANS);
		Set<Item> expected = ModPlants.FRUITS.stream().map(fruit -> fruit.sapling().asItem()).collect(Collectors.toSet());
		expected.addAll(seeds);
		Set<Item> found = new HashSet<>();
		int traders = 400;
		int withOurs = 0;

		for (int i = 0; i < traders; i++) {
			List<MerchantOffer> offers = new WanderingTrader(EntityTypes.WANDERING_TRADER, helper.getLevel()).getOffers();
			List<MerchantOffer> ours = offers.stream().filter(offer -> isOurs(offer.getResult().getItem())).toList();
			helper.assertTrue(offers.size() == 9, "a trader has " + offers.size() + " trades");
			withOurs += ours.isEmpty() ? 0 : 1;

			for (MerchantOffer offer : ours) {
				Item item = offer.getResult().getItem();
				found.add(item);
				helper.assertTrue(offer.getBaseCostA().is(Items.EMERALD) && offer.getBaseCostA().getCount() == (seeds.contains(item) ? 1 : 5), "price of " + item);
			}
		}

		helper.assertValueEqual(found, expected, "sold by wandering traders");
		helper.assertTrue(withOurs > traders * 0.4 && withOurs < traders * 0.7, withOurs + " of " + traders + " traders sell plants of this mod");
		helper.succeed();
	}

	/** They like the pieces as much as the whole fish. */
	@GameTest
	public void catsEatRawFishPieces(GameTestHelper helper) {
		Cat cat = helper.spawnWithNoFreeWill(EntityTypes.CAT, BlockPos.ZERO.above());
		Ocelot ocelot = helper.spawnWithNoFreeWill(EntityTypes.OCELOT, BlockPos.ZERO.above());

		for (Item item : List.of(Items.COD, ModItems.RAW_COD_FILLET, ModItems.RAW_SALMON_SLICE)) {
			helper.assertTrue(cat.isFood(new ItemStack(item)) && ocelot.isFood(new ItemStack(item)), "cats and ocelots should eat " + item);
		}

		helper.assertTrue(!cat.isFood(new ItemStack(ModItems.COD_FILLET)), "cats don't eat cooked fish");
		helper.succeed();
	}

	/** Every chest keeps vanilla's loot, and a bit more than half of them get one stack more. */
	@GameTest
	public void chestsHoldFoodAndSeeds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO)))
				.create(LootContextParamSets.CHEST);
		RandomSource random = RandomSource.create(1);

		for (Map.Entry<ResourceKey<LootTable>, ResourceKey<LootTable>> entry : ModChestLoot.ADDED.entrySet()) {
			LootTable chest = level.getServer().reloadableRegistries().getLootTable(entry.getKey());
			Set<Item> expected = new HashSet<>();
			LootTable added = level.getServer().reloadableRegistries().getLootTable(entry.getValue());

			for (int i = 0; i < CHESTS; i++) {
				added.getRandomItems(params, random).forEach(stack -> expected.add(stack.getItem()));
			}

			helper.assertTrue(expected.size() >= 5 && expected.stream().allMatch(VillageGameTests::isOurs), entry.getValue().identifier() + " holds " + expected);
			Set<Item> found = new HashSet<>();
			int withFood = 0;

			for (int i = 0; i < CHESTS; i++) {
				List<ItemStack> stacks = chest.getRandomItems(params, random);
				List<ItemStack> ours = stacks.stream().filter(stack -> isOurs(stack.getItem())).toList();
				helper.assertTrue(ours.size() <= 1, entry.getKey().identifier() + " held " + ours);
				helper.assertTrue(stacks.size() > ours.size(), entry.getKey().identifier() + " lost vanilla's loot");
				ours.forEach(stack -> found.add(stack.getItem()));
				withFood += ours.size();
			}

			helper.assertValueEqual(found, expected, "food in " + entry.getKey().identifier());
			helper.assertTrue(withFood > CHESTS * 0.53 && withFood < CHESTS * 0.67, withFood + " of " + CHESTS + " in " + entry.getKey().identifier());
		}

		helper.succeed();
	}

	/** Asks many new villagers and compares everything of this mod that they buy and sell. */
	private static void assertTrades(GameTestHelper helper, ResourceKey<VillagerProfession> profession, int level, Set<Item> bought, Set<Item> sold) {
		String who = profession.identifier().getPath() + " level " + level;
		Set<Item> buys = new HashSet<>();
		Set<Item> sells = new HashSet<>();
		int vanilla = 0;

		for (int i = 0; i < VILLAGERS; i++) {
			List<MerchantOffer> offers = offers(helper.getLevel(), profession, level);
			helper.assertTrue(offers.size() == 2, who + " has " + offers.size() + " trades");

			for (MerchantOffer offer : offers) {
				Item cost = offer.getBaseCostA().getItem();
				Item result = offer.getResult().getItem();

				if (isOurs(cost)) {
					buys.add(cost);
					helper.assertTrue(result == Items.EMERALD && offer.getResult().getCount() == 1, who + " gives " + offer.getResult() + " for " + cost);
				} else if (isOurs(result)) {
					sells.add(result);
					helper.assertTrue(cost == Items.EMERALD, who + " wants " + cost + " for " + result);
				} else {
					vanilla++;
				}
			}
		}

		helper.assertValueEqual(buys, bought, "bought by a " + who);
		helper.assertValueEqual(sells, sold, "sold by a " + who);
		// Vanilla's trades must stay easy to find.
		helper.assertTrue(vanilla >= VILLAGERS * 0.55, "only " + vanilla + " vanilla trades from " + VILLAGERS + " of " + who);
	}

	/** The trades that a new villager gets at this level. */
	static List<MerchantOffer> offers(ServerLevel level, ResourceKey<VillagerProfession> profession, int villagerLevel) {
		Villager villager = new Villager(EntityTypes.VILLAGER, level);
		villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), profession).withLevel(villagerLevel));
		return new ArrayList<>(villager.getOffers());
	}

	static boolean isOurs(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(JEHomestead.MOD_ID);
	}
}
