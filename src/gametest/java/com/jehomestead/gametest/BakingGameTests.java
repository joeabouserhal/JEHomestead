package com.jehomestead.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BakersOvenBlock;
import com.jehomestead.block.BakersOvenBlockEntity;
import com.jehomestead.block.BakersOvenMenu;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.RecipeMenu;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BatchRecipe;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.RecipeCraftedTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

public class BakingGameTests {
	static final BlockPos OVEN = new BlockPos(3, 3, 3);
	private static final int FUEL = BakersOvenBlockEntity.FUEL;
	private static final int RESULTS = BakersOvenBlockEntity.RESULTS;
	private static final int TIME = 200;

	private record Baked(Item result, int count, List<ItemStack> ingredients, List<Item> empties) {
	}

	private static List<Baked> recipes() {
		return List.of(
				new Baked(Items.BREAD, 1, List.of(flour(2)), List.of()),
				new Baked(ModItems.BURGER_BUN, 2, List.of(flour(2), some(ModItems.BUTTER, 1)), List.of()),
				new Baked(ModItems.BANANA_BREAD, 1, List.of(flour(2), some(ModItems.BANANA, 2), some(Items.BLUE_EGG, 1), some(Items.SUGAR, 1)), List.of()),
				new Baked(ModItems.PIZZA, 1, List.of(flour(3), some(ModItems.TOMATO_SLICES, 1), some(ModItems.CHEESE, 1)), List.of()),
				new Baked(Items.COOKIE, 10, List.of(flour(2), some(Items.COCOA_BEANS, 1)), List.of()),
				new Baked(ModItems.HONEY_BUN, 2, List.of(flour(2), some(Items.HONEY_BOTTLE, 1)), List.of(Items.GLASS_BOTTLE)),
				new Baked(ModItems.GLOW_BERRY_MUFFIN, 2, List.of(flour(2), some(Items.BROWN_EGG, 1), some(Items.GLOW_BERRIES, 2)), List.of()),
				new Baked(ModItems.BAGUETTE, 2, List.of(flour(3)), List.of()),
				new Baked(ModItems.PRETZEL, 2, List.of(flour(2), some(ModItems.BUTTER, 1)), List.of()),
				new Baked(ModItems.CHEESE_ROLL, 2, List.of(flour(2), some(ModItems.CHEESE, 1)), List.of()),
				new Baked(ModItems.PITA_BREAD, 2, List.of(flour(2)), List.of()),
				new Baked(ModItems.KAAK, 2, List.of(flour(2), some(Items.WHEAT_SEEDS, 1)), List.of()),
				new Baked(ModItems.MANOUSHE_JEBNEH, 1, List.of(flour(2), some(ModItems.CHEESE, 1)), List.of()),
				new Baked(ModItems.LAHM_BI_AJIN, 2, List.of(flour(2), some(ModItems.BEEF_PATTY, 1), some(ModItems.TOMATO_SLICES, 1), some(ModItems.ONION_SLICES, 1)), List.of()),
				new Baked(ModItems.SAMBOUSEK, 2, List.of(some(ModItems.PIE_CRUST, 1), some(ModItems.BEEF_PATTY, 1), some(ModItems.ONION_SLICES, 1)), List.of()),
				new Baked(ModItems.RAKAKAT, 2, List.of(some(ModItems.PIE_CRUST, 1), some(ModItems.CHEESE, 1)), List.of()),
				new Baked(ModItems.JAM_COOKIE, 8, List.of(flour(2), some(ModItems.BUTTER, 1), some(ModItems.PLUM_JAM, 1)), List.of(Items.GLASS_BOTTLE)),
				new Baked(ModItems.OREO, 8, List.of(flour(2), some(Items.COCOA_BEANS, 2), some(Items.SUGAR, 1), some(ModItems.VANILLA_EXTRACT, 1)), List.of(Items.GLASS_BOTTLE)),
				new Baked(ModItems.CROISSANT, 3, List.of(flour(3), some(ModItems.BUTTER, 1)), List.of()),
				new Baked(ModItems.DOUGHNUT, 3, List.of(flour(2), some(Items.SUGAR, 1), some(Items.EGG, 1)), List.of()),
				new Baked(ModItems.CHOCOLATE_DOUGHNUT, 3, List.of(flour(2), some(Items.SUGAR, 1), some(Items.EGG, 1), some(Items.COCOA_BEANS, 1)), List.of()),
				new Baked(ModItems.CHERRY_CUPCAKE, 2, List.of(flour(2), some(Items.SUGAR, 1), some(Items.EGG, 1), some(ModItems.CHERRIES, 2)), List.of()),
				new Baked(ModItems.BROWNIE, 3, List.of(flour(1), some(Items.COCOA_BEANS, 2), some(ModItems.BUTTER, 1), some(Items.SUGAR, 1)), List.of()),
				new Baked(ModItems.ECLAIR, 3, List.of(flour(2), some(Items.EGG, 1), some(Items.MILK_BUCKET, 1), some(Items.COCOA_BEANS, 1)), List.of(Items.BUCKET)),
				new Baked(ModItems.BAKLAWA, 4, List.of(some(ModItems.PIE_CRUST, 1), some(ModItems.BUTTER, 1), some(Items.HONEY_BOTTLE, 1), some(Items.PUMPKIN_SEEDS, 2)), List.of(Items.GLASS_BOTTLE)),
				new Baked(ModItems.MAAMOUL, 3, List.of(flour(2), some(ModItems.BUTTER, 1), some(ModItems.PLUM, 1)), List.of()),
				new Baked(ModItems.AWAMAT, 3, List.of(flour(2), some(Items.SUGAR, 1), some(Items.HONEY_BOTTLE, 1)), List.of(Items.GLASS_BOTTLE)),
				new Baked(ModItems.KNAFEH, 1, List.of(flour(2), some(ModItems.CHEESE, 2), some(ModItems.BUTTER, 1), some(Items.SUGAR, 1), some(Items.HONEY_BOTTLE, 1)), List.of(Items.GLASS_BOTTLE)),
				new Baked(Items.CAKE, 1, List.of(flour(3), some(Items.SUGAR, 2), some(Items.EGG, 1), some(Items.MILK_BUCKET, 1)), List.of(Items.BUCKET)),
				new Baked(ModItems.CHOCOLATE_CAKE, 1, List.of(flour(3), some(Items.SUGAR, 2), some(Items.EGG, 1), some(Items.MILK_BUCKET, 1), some(Items.COCOA_BEANS, 2)), List.of(Items.BUCKET)),
				new Baked(ModItems.CARROT_CAKE, 1, List.of(flour(3), some(Items.SUGAR, 2), some(Items.EGG, 1), some(Items.MILK_BUCKET, 1), some(Items.CARROT, 2)), List.of(Items.BUCKET)),
				new Baked(ModItems.ORANGE_CAKE, 1, List.of(flour(3), some(Items.SUGAR, 2), some(Items.EGG, 1), some(Items.MILK_BUCKET, 1), some(ModItems.ORANGE, 2)), List.of(Items.BUCKET)),
				new Baked(ModItems.BERRY_CHEESECAKE, 1, List.of(flour(2), some(ModItems.CHEESE, 2), some(Items.SUGAR, 1), some(Items.EGG, 1), some(Items.SWEET_BERRIES, 3)), List.of()),
				new Baked(ModItems.CORNBREAD, 1, List.of(flour(2), some(ModItems.CORN, 2), some(Items.EGG, 1)), List.of()),
				new Baked(ModItems.PLUM_PIE, 1, List.of(some(ModItems.PIE_CRUST, 1), some(ModItems.PLUM, 3), some(Items.SUGAR, 1)), List.of()),
				new Baked(ModItems.BANANA_CREAM_PIE, 1, List.of(some(ModItems.PIE_CRUST, 1), some(ModItems.BANANA, 2), some(Items.MILK_BUCKET, 1), some(Items.SUGAR, 1)), List.of(Items.BUCKET)),
				new Baked(ModItems.APPLE_PIE, 1, List.of(some(ModItems.PIE_CRUST, 1), some(Items.APPLE, 2), some(Items.SUGAR, 1)), List.of()),
				new Baked(ModItems.CHERRY_PIE, 1, List.of(some(ModItems.PIE_CRUST, 1), some(ModItems.CHERRIES, 3), some(Items.SUGAR, 1)), List.of()),
				new Baked(Items.PUMPKIN_PIE, 1, List.of(some(ModItems.PIE_CRUST, 1), some(Items.PUMPKIN, 1), some(Items.SUGAR, 1), some(Items.EGG, 1)), List.of()),
				new Baked(ModItems.RABBIT_POT_PIE, 1, List.of(some(ModItems.PIE_CRUST, 1), some(Items.COOKED_RABBIT, 1), some(Items.CARROT, 1), some(Items.RED_MUSHROOM, 1)), List.of()),
				new Baked(ModItems.CHORUS_TART, 1, List.of(some(ModItems.PIE_CRUST, 1), some(Items.POPPED_CHORUS_FRUIT, 2), some(Items.SUGAR, 1)), List.of()));
	}

	private static ItemStack flour(int count) {
		return some(ModItems.FLOUR, count);
	}

	static ItemStack some(Item item, int count) {
		return new ItemStack(item, count);
	}

	/** Exactly the ingredients are taken, and buckets and bottles come back. Without any one of them nothing happens. */
	@GameTest
	public void everyRecipeBakes(GameTestHelper helper) {
		helper.assertValueEqual(BatchRecipe.all(helper.getLevel(), BatchRecipe.Kind.BAKING).size(), recipes().size(), "baking recipes");

		for (Baked baked : recipes()) {
			BakersOvenBlockEntity oven = place(helper);
			oven.setItem(FUEL, some(Items.COAL, 1));
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			BakersOvenMenu menu = open(oven, player);
			choose(helper, menu, player, baked.result());

			for (ItemStack missing : baked.ingredients()) {
				give(player, baked);
				player.getInventory().clearOrCountMatchingItems(stack -> stack.is(missing.getItem()), false, 1, player.inventoryMenu.getCraftSlots());
				Map<Item, Integer> before = count(player);
				helper.assertTrue(!menu.canBake() && !menu.clickMenuButton(player, BakersOvenMenu.BAKE), baked.result() + " without enough " + missing);
				helper.assertValueEqual(count(player), before, "inventory after a refused " + baked.result());
				player.getInventory().clearContent();
			}

			give(player, baked);
			player.getInventory().setItem(30, some(Items.DIRT, 5));
			helper.assertTrue(menu.canBake() && menu.clickMenuButton(player, BakersOvenMenu.BAKE), baked.result() + " should go in");
			helper.assertValueEqual(count(player), Map.of(Items.DIRT, 5), "left after baking " + baked.result());
			run(helper, oven, TIME - 1);
			menu.broadcastChanges();
			helper.assertTrue(oven.getItem(RESULTS).isEmpty() && oven.getGood().is(baked.result()), baked.result() + " is done too early");
			run(helper, oven, 1);
			menu.broadcastChanges();
			assertStack(helper, oven, RESULTS, baked.result(), baked.count());
			helper.assertTrue(oven.getGood().isEmpty() && menu.getBatches() == 0, "the oven should be empty");
			Map<Item, Integer> expected = new HashMap<>(Map.of(Items.DIRT, 5));
			baked.empties().forEach(empty -> expected.put(empty, 1));
			helper.assertValueEqual(count(player), expected, "what comes back from " + baked.result());
			helper.setBlock(OVEN, Blocks.AIR);
		}

		helper.succeed();
	}

	@GameTest
	public void bakesManyBatchesAndGivesThemBack(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		IntStream.range(0, 3).forEach(stack -> player.getInventory().add(flour(64)));
		player.getInventory().add(some(Items.COCOA_BEANS, 5));
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.BREAD);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		helper.assertValueEqual(menu.getBatches(), 64, "batches");
		helper.assertValueEqual(count(player), Map.of(ModItems.FLOUR, 64, Items.COCOA_BEANS, 5), "left after a stack of bread");
		helper.assertTrue(!menu.clickMenuButton(player, BakersOvenMenu.BAKE), "another batch went in");

		// Nothing has started without fire, so all of it comes back.
		run(helper, oven, 20);
		menu.clickMenuButton(player, BakersOvenMenu.GIVE_BACK);
		helper.assertValueEqual(count(player), Map.of(ModItems.FLOUR, 192, Items.COCOA_BEANS, 5), "given back");
		helper.assertTrue(oven.getGood().isEmpty() && !menu.clickMenuButton(player, BakersOvenMenu.GIVE_BACK), "the oven should be empty");

		// As many as there are ingredients for, and nothing else in between.
		choose(helper, menu, player, Items.COOKIE);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		helper.assertValueEqual(menu.getBatches(), 5, "batches of cookies");
		choose(helper, menu, player, Items.BREAD);
		menu.broadcastChanges();
		helper.assertTrue(!menu.canBake() && !menu.clickMenuButton(player, BakersOvenMenu.BAKE), "bread went in with the cookies");
		helper.assertTrue(menu.getBaking().is(Items.COOKIE), "the window should show cookies");

		// What has started stays.
		oven.setItem(FUEL, some(Items.COAL, 2));
		run(helper, oven, TIME + 50);
		menu.clickMenuButton(player, BakersOvenMenu.GIVE_BACK);
		helper.assertValueEqual(menu.getBatches(), 1, "batches after giving back");
		helper.assertValueEqual(count(player), Map.of(ModItems.FLOUR, 188, Items.COCOA_BEANS, 3), "left after two batches of cookies");
		helper.assertTrue(!menu.clickMenuButton(player, BakersOvenMenu.GIVE_BACK), "a started batch came back");
		run(helper, oven, TIME - 50);
		assertStack(helper, oven, RESULTS, Items.COOKIE, 20);
		helper.succeed();
	}

	/** One piece of coal bakes eight batches. A full worktop stops the oven without wasting fuel. */
	@GameTest
	public void waitsForRoomOnTheWorktop(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = creative(helper);
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.CAKE);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		oven.setItem(FUEL, some(Items.COAL, 3));
		run(helper, oven, TIME * 9);
		IntStream.range(0, 4).forEach(place -> assertStack(helper, oven, RESULTS + place, Items.CAKE, 1));
		assertStack(helper, oven, FUEL, Items.COAL, 2);
		helper.assertValueEqual(menu.getBatches(), 4, "waiting batches");
		helper.assertTrue(!isLit(helper), "the fire should be out");

		oven.setItem(RESULTS + 2, ItemStack.EMPTY);
		run(helper, oven, TIME);
		assertStack(helper, oven, RESULTS + 2, Items.CAKE, 1);
		helper.assertValueEqual(menu.getBatches(), 3, "waiting batches");
		helper.succeed();
	}

	/** They wait until someone opens the menu, and fall to the ground if there is no room for them. */
	@GameTest
	public void bucketsAreNeverLost(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(OVEN.above())));
		oven.setItem(FUEL, some(Items.COAL, 1));
		give(player, find(Items.CAKE));
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.CAKE);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE);
		run(helper, oven, TIME);
		helper.assertTrue(player.getInventory().isEmpty(), "nobody has the menu open");
		Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
		open(oven, spectator).broadcastChanges();
		helper.assertTrue(spectator.getInventory().isEmpty(), "spectators only look");
		IntStream.range(0, 36).forEach(slot -> player.getInventory().setItem(slot, some(Items.DIRT, 64)));
		open(oven, player).broadcastChanges();
		assertDropped(helper, Items.BUCKET, 1);

		// Broken before anyone comes back.
		player.getInventory().clearContent();
		give(player, find(Items.CAKE));
		menu.clickMenuButton(player, BakersOvenMenu.BAKE);
		run(helper, oven, TIME);
		helper.getLevel().destroyBlock(helper.absolutePos(OVEN), true);
		assertDropped(helper, Items.BUCKET, 2);
		assertDropped(helper, Items.CAKE, 2);
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void breakingDropsEverythingOnce(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().add(flour(10));
		player.getInventory().add(some(Items.HONEY_BOTTLE, 5));
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, ModItems.HONEY_BUN);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		helper.assertTrue(player.getInventory().isEmpty(), "five batches should use everything up");
		oven.setItem(FUEL, some(Items.COAL, 3));
		run(helper, oven, TIME * 2 + 60);
		helper.getLevel().destroyBlock(helper.absolutePos(OVEN), true);
		assertDropped(helper, ModItems.HONEY_BUN, 4);
		assertDropped(helper, ModItems.FLOUR, 6);
		assertDropped(helper, Items.HONEY_BOTTLE, 3);
		assertDropped(helper, Items.GLASS_BOTTLE, 2);
		assertDropped(helper, Items.COAL, 2);
		assertDropped(helper, ModBlocks.BAKERS_OVEN_ITEM, 1);
		helper.succeed();
	}

	@GameTest
	public void everythingIsSaved(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().add(flour(8));
		player.getInventory().add(some(Items.HONEY_BOTTLE, 4));
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, ModItems.HONEY_BUN);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		oven.setItem(FUEL, some(Items.COAL, 2));
		run(helper, oven, TIME + 70);
		var registries = helper.getLevel().registryAccess();
		BakersOvenBlockEntity loaded = (BakersOvenBlockEntity) BlockEntity.loadStatic(helper.absolutePos(OVEN), helper.getBlockState(OVEN),
				oven.saveWithFullMetadata(registries), registries);
		helper.getLevel().setBlockEntity(loaded);
		helper.assertTrue(loaded.getGood().is(ModItems.HONEY_BUN), "the window should still show honey buns");
		run(helper, loaded, TIME - 71);
		assertStack(helper, loaded, RESULTS, ModItems.HONEY_BUN, 2);
		run(helper, loaded, 1);
		assertStack(helper, loaded, RESULTS, ModItems.HONEY_BUN, 4);
		assertStack(helper, loaded, FUEL, Items.COAL, 1);

		// The bottles of both batches, and the ingredients of the others.
		BakersOvenMenu later = open(loaded, player);
		later.broadcastChanges();
		later.clickMenuButton(player, BakersOvenMenu.GIVE_BACK);
		helper.assertValueEqual(count(player), Map.of(Items.GLASS_BOTTLE, 2, ModItems.FLOUR, 4, Items.HONEY_BOTTLE, 2), "after loading");
		helper.succeed();
	}

	@GameTest
	public void playersShareAnOven(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player one = helper.makeMockPlayer(GameType.SURVIVAL);
		Player two = helper.makeMockPlayer(GameType.SURVIVAL);
		one.getInventory().add(flour(4));
		two.getInventory().add(flour(4));
		two.getInventory().add(some(Items.COCOA_BEANS, 4));
		BakersOvenMenu first = open(oven, one);
		BakersOvenMenu second = open(oven, two);
		choose(helper, first, one, Items.BREAD);
		choose(helper, second, two, Items.COOKIE);
		first.clickMenuButton(one, BakersOvenMenu.BAKE);
		helper.assertTrue(!second.clickMenuButton(two, BakersOvenMenu.BAKE), "cookies went in with the bread");
		second.broadcastChanges();
		helper.assertTrue(second.getBaking().is(Items.BREAD), "both should see the bread");
		choose(helper, second, two, Items.BREAD);
		second.clickMenuButton(two, BakersOvenMenu.BAKE);
		helper.assertValueEqual(first.getBatches(), 2, "batches");
		helper.assertValueEqual(count(one), Map.of(ModItems.FLOUR, 2), "the first player's");
		helper.assertValueEqual(count(two), Map.of(ModItems.FLOUR, 2, Items.COCOA_BEANS, 4), "the second player's");
		helper.succeed();
	}

	/** The menu knows how long it takes, and what everything waits for. */
	@GameTest
	public void menuSaysWhatIsGoingOn(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = creative(helper);
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.CAKE);
		helper.assertTrue(!menu.needsFuel() && !menu.isFull() && !menu.isBusy() && menu.getTicksLeft() == 0, "an empty oven waits for nothing");
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		menu.broadcastChanges();
		run(helper, oven, 5);
		helper.assertTrue(menu.needsFuel() && menu.getTicksLeft() == 0, "the cakes should wait for fuel");
		oven.setItem(FUEL, some(Items.COAL, 1));
		run(helper, oven, 10);
		helper.assertTrue(!menu.needsFuel() && !menu.isFull(), "the cakes should bake");
		helper.assertValueEqual(menu.getTicksLeft(), TIME * 8 - 10, "time left");
		choose(helper, menu, player, Items.BREAD);
		helper.assertTrue(menu.isBusy() && !menu.canBake(), "bread has to wait for the cakes");
		run(helper, oven, TIME * 4);
		helper.assertTrue(menu.isFull() && menu.getTicksLeft() == 0, "four cakes should fill the worktop");
		run(helper, oven, TIME * 8);
		helper.assertTrue(menu.isFull() && !menu.needsFuel(), "room comes before fuel");
		oven.setItem(RESULTS, ItemStack.EMPTY);
		run(helper, oven, 1);
		helper.assertTrue(!menu.isFull() && menu.needsFuel(), "then it needs fuel");
		helper.succeed();
	}

	/** Free, but nothing that was never paid comes back. */
	@GameTest
	public void creativeIsFree(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = creative(helper);
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.CAKE);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		helper.assertValueEqual(menu.getBatches(), 8, "batches");
		oven.setItem(FUEL, some(Items.COAL, 1));
		run(helper, oven, TIME);
		menu.broadcastChanges();
		menu.clickMenuButton(player, BakersOvenMenu.GIVE_BACK);
		helper.assertTrue(player.getInventory().isEmpty() && menu.getBatches() == 0, "nothing should come back");
		assertStack(helper, oven, RESULTS, Items.CAKE, 1);
		helper.succeed();
	}

	/** Fuel from the side, finished goods out below. The game itself runs this one. */
	@GameTest(maxTicks = 500)
	public void worksWithHoppers(GameTestHelper helper) {
		helper.setBlock(OVEN.below(), Blocks.HOPPER);
		BakersOvenBlockEntity oven = place(helper);
		helper.setBlock(OVEN.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.getBlockEntity(OVEN.west(), HopperBlockEntity.class).setItem(0, some(Items.COAL, 1));
		HopperBlockEntity below = helper.getBlockEntity(OVEN.below(), HopperBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().add(flour(4));
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.BREAD);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		helper.runAfterDelay(60, () -> helper.assertTrue(isLit(helper), "the oven should burn"));
		helper.succeedWhen(() -> {
			helper.assertTrue(below.getItem(0).is(Items.BREAD) && below.getItem(0).getCount() == 2, "waiting for the bread");
			helper.assertTrue(oven.isEmpty(), "something is left in the oven");
		});
	}

	/** Eight breads are worth 2.8 points, which are rounded by chance. */
	@GameTest
	public void takingGoodsGivesExperienceOnce(GameTestHelper helper) {
		BakersOvenBlockEntity oven = place(helper);
		Player player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(OVEN.above())));
		player.getInventory().clearContent();
		player.getInventory().add(flour(16));
		BakersOvenMenu menu = open(oven, player);
		choose(helper, menu, player, Items.BREAD);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
		oven.setItem(FUEL, some(Items.COAL, 1));
		run(helper, oven, TIME * 8);
		menu.quickMoveStack(player, RESULTS);
		int points = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, helper.getBounds().inflate(3)).stream().mapToInt(ExperienceOrb::getValue).sum();
		helper.assertTrue(points == 2 || points == 3, "eight breads gave " + points + " points");
		helper.assertValueEqual(player.getInventory().countItem(Items.BREAD), 8, "bread");
		helper.assertTrue(oven.isEmpty() && oven.getRecipesToAwardAndPopExperience(helper.getLevel(), player.position()).isEmpty(), "the experience should be used up");
		player.discard();
		helper.succeed();
	}

	/** The goals count what is taken out of the oven, and know every recipe. */
	@GameTest
	public void bakingReachesGoals(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		Set<ResourceKey<Recipe<?>>> recipes = BatchRecipe.all(helper.getLevel(), BatchRecipe.Kind.BAKING).stream().map(RecipeHolder::id).collect(Collectors.toSet());
		AdvancementHolder bake = goal(player, "bake");
		RecipeCraftedTrigger.TriggerInstance baked = (RecipeCraftedTrigger.TriggerInstance) bake.value().criteria().get("baked").triggerInstance();
		helper.assertValueEqual(baked.recipes().stream().map(recipe -> recipe.unwrapKey().orElseThrow()).collect(Collectors.toSet()), recipes, "recipes that count");

		BakersOvenBlockEntity oven = place(helper);
		oven.setItem(FUEL, some(Items.COAL, 1));
		BakersOvenMenu menu = open(oven, player);
		Baked cake = find(ModItems.CARROT_CAKE);
		choose(helper, menu, player, cake.result());
		give(player, cake);
		menu.clickMenuButton(player, BakersOvenMenu.BAKE);
		run(helper, oven, TIME);
		helper.assertTrue(!player.getAdvancements().getOrStartProgress(bake).isDone(), "nothing was taken out yet");
		menu.clicked(RESULTS, 0, ContainerInput.QUICK_MOVE, player);
		helper.assertTrue(player.getInventory().countItem(cake.result()) == 1 && player.getAdvancements().getOrStartProgress(bake).isDone(), "the goal should be reached");
		helper.assertTrue(player.getAdvancements().getOrStartProgress(goal(player, "all_cakes")).getCriterion("carrot_cake").isDone(), "the carrot cake should count");
		player.discard();
		helper.succeed();
	}

	private static AdvancementHolder goal(ServerPlayer player, String name) {
		return player.level().getServer().getAdvancements().get(JEHomestead.id(name));
	}

	static Player creative(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
		return player;
	}

	private static BakersOvenBlockEntity place(GameTestHelper helper) {
		helper.setBlock(OVEN, ModBlocks.BAKERS_OVEN);
		return helper.getBlockEntity(OVEN, BakersOvenBlockEntity.class);
	}

	static BakersOvenMenu open(BakersOvenBlockEntity oven, Player player) {
		return (BakersOvenMenu) oven.createMenu(1, player.getInventory(), player);
	}

	private static Baked find(Item result) {
		return recipes().stream().filter(baked -> baked.result() == result).findFirst().orElseThrow();
	}

	private static void give(Player player, Baked baked) {
		baked.ingredients().forEach(stack -> player.getInventory().add(stack.copy()));
	}

	static void choose(GameTestHelper helper, RecipeMenu menu, Player player, Item result) {
		int recipe = IntStream.range(0, menu.getRecipes().size()).filter(index -> menu.getRecipes().get(index).value().result().create().is(result)).findFirst().orElseThrow();
		helper.assertTrue(menu.clickMenuButton(player, recipe) && menu.getChosen() == recipe, "can't choose " + result);
	}

	static Map<Item, Integer> count(Player player) {
		Map<Item, Integer> items = new HashMap<>();
		Inventory inventory = player.getInventory();
		IntStream.range(0, inventory.getContainerSize()).mapToObj(inventory::getItem).filter(stack -> !stack.isEmpty())
				.forEach(stack -> items.merge(stack.getItem(), stack.getCount(), Integer::sum));
		return items;
	}

	/** Runs the oven many times at once, so that a test doesn't have to wait. */
	static void run(GameTestHelper helper, BakersOvenBlockEntity oven, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			BakersOvenBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(OVEN), helper.getBlockState(OVEN), oven);
		}
	}

	private static boolean isLit(GameTestHelper helper) {
		return helper.getBlockState(OVEN).getValue(BakersOvenBlock.LIT);
	}

	static void assertStack(GameTestHelper helper, BakersOvenBlockEntity oven, int slot, Item item, int count) {
		ItemStack stack = oven.getItem(slot);
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "slot " + slot + " has " + stack + " instead of " + count + " " + item);
	}

	static void assertDropped(GameTestHelper helper, Item item, int count) {
		int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).stream()
				.map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
		helper.assertValueEqual(dropped, count, "dropped " + item);
	}
}
