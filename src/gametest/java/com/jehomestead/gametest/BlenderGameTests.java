package com.jehomestead.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.jehomestead.block.BlenderBlock;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.BlenderMenu;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BlendingInput;
import com.jehomestead.recipe.BlendingRecipe;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

public class BlenderGameTests {
	private static final BlockPos BLENDER = new BlockPos(3, 3, 3);
	private static final int BOTTLE = BlenderBlockEntity.BOTTLE;
	private static final int RESULT = BlenderBlockEntity.RESULT;
	private static final int TIME = BlenderBlockEntity.BLENDING_TIME;

	private static final Map<Item, List<Item>> DRINKS = new HashMap<>(Map.ofEntries(
			Map.entry(ModItems.ORANGE_JUICE, List.of(ModItems.ORANGE, ModItems.ORANGE, ModItems.ORANGE)),
			Map.entry(ModItems.LIMONADA, List.of(ModItems.LEMON, ModItems.LEMON, ModItems.LEMON)),
			Map.entry(ModItems.APPLE_JUICE, List.of(Items.APPLE, Items.APPLE, Items.APPLE)),
			Map.entry(ModItems.PEAR_JUICE, List.of(ModItems.PEAR, ModItems.PEAR, ModItems.PEAR)),
			Map.entry(ModItems.CHERRY_JUICE, List.of(ModItems.CHERRIES, ModItems.CHERRIES, ModItems.CHERRIES)),
			Map.entry(ModItems.PLUM_JUICE, List.of(ModItems.PLUM, ModItems.PLUM, ModItems.PLUM)),
			Map.entry(ModItems.MELON_JUICE, List.of(Items.MELON_SLICE, Items.MELON_SLICE, Items.MELON_SLICE)),
			Map.entry(ModItems.SWEET_BERRY_JUICE, List.of(Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.SWEET_BERRIES)),
			Map.entry(ModItems.GLOW_BERRY_JUICE, List.of(Items.GLOW_BERRIES, Items.GLOW_BERRIES, Items.GLOW_BERRIES)),
			Map.entry(ModItems.BANANA_SMOOTHIE, List.of(ModItems.BANANA, ModItems.BANANA, ModItems.BANANA)),
			Map.entry(ModItems.TROPICAL_SMOOTHIE, List.of(ModItems.ORANGE, ModItems.BANANA, Items.MELON_SLICE)),
			Map.entry(ModItems.BERRY_SMOOTHIE, List.of(Items.SWEET_BERRIES, Items.GLOW_BERRIES, ModItems.CHERRIES)),
			Map.entry(ModItems.ORCHARD_SMOOTHIE, List.of(Items.APPLE, ModItems.PEAR, ModItems.PLUM)),
			Map.entry(ModItems.MIXED_FRUIT_SMOOTHIE, List.of(ModItems.ORANGE, Items.APPLE, ModItems.ORANGE)),
			Map.entry(ModItems.SWIRL_MILKSHAKE, List.of(RecipeGameTests.scoop("vanilla"), RecipeGameTests.scoop("cherry"), ModItems.BANANA))));

	static {
		ModItems.ICE_CREAMS.forEach(flavor -> DRINKS.put(flavor.milkshake(), List.of(flavor.scoop(), flavor.scoop(), flavor.scoop())));
	}

	/** Lets the game itself run the blender. */
	@GameTest(maxTicks = 260)
	public void blendsOneDrinkAfterAnother(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		fill(blender, ModItems.ORANGE, 2);
		blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE, 3));

		helper.runAfterDelay(TIME / 2, () -> {
			helper.assertTrue(isLit(helper), "the blender should be running");
			helper.assertTrue(blender.getItem(RESULT).isEmpty(), "the juice is ready too early");
		});
		helper.runAfterDelay(TIME * 3 / 2, () -> {
			assertStack(helper, blender, RESULT, ModItems.ORANGE_JUICE, 1);
			helper.assertTrue(isLit(helper), "the blender should go on with the second juice");
		});
		helper.runAfterDelay(TIME * 5 / 2, () -> {
			assertStack(helper, blender, RESULT, ModItems.ORANGE_JUICE, 2);
			assertStack(helper, blender, BOTTLE, Items.GLASS_BOTTLE, 1);
			helper.assertTrue(blender.getFruit().stream().allMatch(ItemStack::isEmpty), "fruit is left over");
			helper.assertTrue(!isLit(helper), "the blender should have stopped");
			helper.succeed();
		});
	}

	@GameTest
	public void waitsForAllFruitAndABottle(GameTestHelper helper) {
		for (int missing = 0; missing < RESULT; missing++) {
			BlenderBlockEntity blender = place(helper);
			fill(blender, ModItems.ORANGE, 1);
			blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE));
			blender.setItem(missing, ItemStack.EMPTY);
			run(helper, blender, TIME * 2);
			helper.assertTrue(blender.getItem(RESULT).isEmpty() && blender.getProgress() == 0 && !isLit(helper), "blended without slot " + missing);
			helper.setBlock(BLENDER, Blocks.AIR);
		}

		helper.succeed();
	}

	@GameTest
	public void changingTheFruitStartsOver(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		fill(blender, ModItems.ORANGE, 5);
		blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE, 5));
		run(helper, blender, 60);
		blender.removeItem(1, 2);
		run(helper, blender, 1);
		helper.assertValueEqual(blender.getProgress(), 61, "progress after taking some of the oranges");

		blender.setItem(1, new ItemStack(ModItems.PEAR));
		run(helper, blender, 1);
		helper.assertTrue(blender.getProgress() <= 1, "putting in a pear should start over");
		blender.setItem(1, new ItemStack(ModItems.ORANGE));
		run(helper, blender, TIME - 1);
		helper.assertTrue(blender.getItem(RESULT).isEmpty(), "the old progress was kept");
		run(helper, blender, 1);
		assertStack(helper, blender, RESULT, ModItems.ORANGE_JUICE, 1);
		helper.succeed();
	}

	@GameTest
	public void stopsWhenThereIsNoRoom(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		int most = new ItemStack(ModItems.ORANGE_JUICE).getMaxStackSize();
		fill(blender, ModItems.ORANGE, 5);
		blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE, 5));
		blender.setItem(RESULT, new ItemStack(ModItems.ORANGE_JUICE, most - 1));
		run(helper, blender, TIME * 3);
		assertStack(helper, blender, RESULT, ModItems.ORANGE_JUICE, most);
		assertStack(helper, blender, BOTTLE, Items.GLASS_BOTTLE, 4);

		blender.setItem(RESULT, new ItemStack(Items.APPLE));
		run(helper, blender, TIME * 2);
		assertStack(helper, blender, RESULT, Items.APPLE, 1);
		assertStack(helper, blender, 0, ModItems.ORANGE, 4);
		helper.succeed();
	}

	@GameTest
	public void fruitWorksInAnyOrder(GameTestHelper helper) {
		BlendingRecipe recipe = new BlendingRecipe(
				List.of(Ingredient.of(Items.APPLE, ModItems.PEAR), Ingredient.of(Items.APPLE), Ingredient.of(ModItems.PLUM)),
				new ItemStackTemplate(ModItems.ORANGE_JUICE), false);
		List<List<Item>> right = List.of(
				List.of(Items.APPLE, ModItems.PEAR, ModItems.PLUM), List.of(Items.APPLE, ModItems.PLUM, ModItems.PEAR),
				List.of(ModItems.PEAR, Items.APPLE, ModItems.PLUM), List.of(ModItems.PEAR, ModItems.PLUM, Items.APPLE),
				List.of(ModItems.PLUM, Items.APPLE, ModItems.PEAR), List.of(ModItems.PLUM, ModItems.PEAR, Items.APPLE),
				List.of(Items.APPLE, Items.APPLE, ModItems.PLUM));
		List<List<Item>> wrong = List.of(
				List.of(ModItems.PEAR, ModItems.PEAR, ModItems.PLUM), List.of(Items.APPLE, ModItems.PLUM, ModItems.PLUM),
				List.of(Items.APPLE, ModItems.PEAR, Items.AIR), List.of(Items.APPLE, ModItems.PEAR));

		right.forEach(fruit -> helper.assertTrue(recipe.matches(input(fruit), helper.getLevel()), fruit + " should fit"));
		wrong.forEach(fruit -> helper.assertTrue(!recipe.matches(input(fruit), helper.getLevel()), fruit + " should not fit"));
		helper.succeed();
	}

	/** Blends every drink, with the fruit in another order than in its recipe. */
	@GameTest
	public void blendsEveryDrink(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		DRINKS.forEach((drink, fruit) -> {
			for (int slot = 0; slot < BlenderBlockEntity.FRUITS; slot++) {
				blender.setItem(slot, new ItemStack(fruit.get((slot + 2) % 3)));
			}

			blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE));
			run(helper, blender, TIME);
			assertStack(helper, blender, RESULT, drink, 1);
			blender.setItem(RESULT, ItemStack.EMPTY);
			helper.assertTrue(blender.isEmpty(), "something is left after making " + drink);
		});
		helper.succeed();
	}

	/** Tries every mix of all fruits and three flavors. Those that aren't in a recipe of their own give the swirl milkshake if there is ice cream in them, and otherwise the mixed smoothie. */
	@GameTest
	public void everyMixMakesADrink(GameTestHelper helper) {
		List<Item> scoops = List.of(RecipeGameTests.scoop("vanilla"), RecipeGameTests.scoop("chocolate"), RecipeGameTests.scoop("chorus"));
		List<Item> fruits = List.of(scoops.get(0), scoops.get(1), scoops.get(2), Items.APPLE, ModItems.PEAR, ModItems.CHERRIES, ModItems.PLUM, ModItems.ORANGE, ModItems.LEMON, ModItems.BANANA,
				Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES);

		for (Item first : fruits) {
			for (Item second : fruits) {
				for (Item third : fruits) {
					List<Item> mix = List.of(first, second, third);
					Item expected = DRINKS.entrySet().stream()
							.filter(entry -> sorted(entry.getValue()).equals(sorted(mix)))
							.map(Map.Entry::getKey)
							.findFirst().orElse(mix.stream().anyMatch(scoops::contains) ? ModItems.SWIRL_MILKSHAKE : ModItems.MIXED_FRUIT_SMOOTHIE);
					ItemStack drink = BlendingRecipe.find(helper.getLevel(), input(mix))
							.orElseThrow(() -> helper.assertionException("no drink from " + mix))
							.assemble(input(mix));
					helper.assertTrue(drink.is(expected) && drink.getCount() == 1, mix + " gave " + drink);
				}
			}
		}

		helper.succeed();
	}

	private static List<String> sorted(List<Item> fruit) {
		return fruit.stream().map(Item::getDescriptionId).sorted().toList();
	}

	/** Oranges from above, bottles from the side, juice out below. */
	@GameTest(maxTicks = 500)
	public void worksWithHoppers(GameTestHelper helper) {
		helper.setBlock(BLENDER.below(), Blocks.HOPPER);
		BlenderBlockEntity blender = place(helper);
		helper.setBlock(BLENDER.above(), Blocks.HOPPER);
		helper.setBlock(BLENDER.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		HopperBlockEntity above = helper.getBlockEntity(BLENDER.above(), HopperBlockEntity.class);
		HopperBlockEntity beside = helper.getBlockEntity(BLENDER.west(), HopperBlockEntity.class);
		HopperBlockEntity below = helper.getBlockEntity(BLENDER.below(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(ModItems.ORANGE, 6));
		above.setItem(1, new ItemStack(Items.GLASS_BOTTLE));
		beside.setItem(0, new ItemStack(Items.GLASS_BOTTLE, 2));
		beside.setItem(1, new ItemStack(ModItems.ORANGE));

		helper.succeedWhen(() -> {
			helper.assertTrue(below.getItem(0).is(ModItems.ORANGE_JUICE) && below.getItem(0).getCount() == 2, "waiting for two juices");
			helper.assertTrue(below.getItem(1).isEmpty(), "only juice should come out below");
			helper.assertTrue(blender.isEmpty(), "something is left in the blender");
			helper.assertTrue(above.getItem(1).is(Items.GLASS_BOTTLE), "bottles should not go in from above");
			helper.assertTrue(beside.getItem(1).is(ModItems.ORANGE), "fruit should not go in from the side");
		});
	}

	@GameTest
	public void shiftClickUsesTheRightSlots(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, new ItemStack(ModItems.ORANGE, 10));
		player.getInventory().setItem(10, new ItemStack(Items.GLASS_BOTTLE, 7));
		player.getInventory().setItem(11, new ItemStack(Items.STICK, 3));
		BlenderMenu menu = new BlenderMenu(1, player.getInventory(), blender, new SimpleContainerData(1));

		for (int slot = 0; slot < 3; slot++) {
			menu.quickMoveStack(player, BlenderBlockEntity.SLOTS + slot);
		}

		assertStack(helper, blender, 0, ModItems.ORANGE, 4);
		assertStack(helper, blender, 1, ModItems.ORANGE, 3);
		assertStack(helper, blender, 2, ModItems.ORANGE, 3);
		assertStack(helper, blender, BOTTLE, Items.GLASS_BOTTLE, 7);
		helper.assertTrue(blender.getItem(RESULT).isEmpty(), "nothing should go in the result slot");
		helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 3, "sticks in the hotbar");
		helper.assertValueEqual(player.getInventory().countItem(ModItems.ORANGE), 0, "oranges left with the player");

		for (Item item : List.of(Items.STICK, Items.GLASS_BOTTLE, ModItems.ORANGE_JUICE)) {
			helper.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(item)), item + " is not fruit");
		}

		helper.assertTrue(!menu.getSlot(BOTTLE).mayPlace(new ItemStack(ModItems.ORANGE)), "oranges should not go in the bottle slot");
		helper.assertTrue(!menu.getSlot(RESULT).mayPlace(new ItemStack(ModItems.ORANGE_JUICE)), "nothing should go in the result slot by hand");

		blender.setItem(RESULT, new ItemStack(ModItems.ORANGE_JUICE, 2));
		menu.quickMoveStack(player, RESULT);
		menu.quickMoveStack(player, 0);
		helper.assertValueEqual(player.getInventory().countItem(ModItems.ORANGE_JUICE), 2, "juices taken");
		helper.assertValueEqual(player.getInventory().countItem(ModItems.ORANGE), 4, "oranges taken back");
		helper.assertTrue(blender.getItem(RESULT).isEmpty() && blender.getItem(0).isEmpty(), "items were copied");
		helper.succeed();
	}

	@GameTest
	public void breakingDropsEverything(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		fill(blender, ModItems.ORANGE, 2);
		blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE, 3));
		blender.setItem(RESULT, new ItemStack(ModItems.ORANGE_JUICE, 4));
		helper.getLevel().destroyBlock(helper.absolutePos(BLENDER), true);
		List<ItemStack> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().map(ItemEntity::getItem).toList();
		assertDropped(helper, dropped, ModItems.ORANGE, 6);
		assertDropped(helper, dropped, Items.GLASS_BOTTLE, 3);
		assertDropped(helper, dropped, ModItems.ORANGE_JUICE, 4);
		assertDropped(helper, dropped, ModBlocks.BLENDER_ITEM, 1);
		helper.succeed();
	}

	@GameTest
	public void progressIsSaved(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		fill(blender, ModItems.ORANGE, 1);
		blender.setItem(BOTTLE, new ItemStack(Items.GLASS_BOTTLE));
		run(helper, blender, 70);
		var registries = helper.getLevel().registryAccess();
		BlenderBlockEntity loaded = (BlenderBlockEntity) BlockEntity.loadStatic(helper.absolutePos(BLENDER), helper.getBlockState(BLENDER),
				blender.saveWithFullMetadata(registries), registries);
		helper.getLevel().setBlockEntity(loaded);
		run(helper, loaded, TIME - 71);
		helper.assertTrue(loaded.getItem(RESULT).isEmpty(), "the juice is ready too early");
		run(helper, loaded, 1);
		assertStack(helper, loaded, RESULT, ModItems.ORANGE_JUICE, 1);
		helper.succeed();
	}

	@GameTest
	public void comparatorsSeeHowFullItIs(GameTestHelper helper) {
		BlenderBlockEntity blender = place(helper);
		helper.assertValueEqual(signal(helper), 0, "signal of an empty blender");
		blender.setItem(RESULT, new ItemStack(ModItems.ORANGE_JUICE, 16));
		helper.assertValueEqual(signal(helper), 3, "signal with one of five slots full");
		helper.succeed();
	}

	private static int signal(GameTestHelper helper) {
		return helper.getBlockState(BLENDER).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(BLENDER), Direction.NORTH);
	}

	private static BlenderBlockEntity place(GameTestHelper helper) {
		helper.setBlock(BLENDER, ModBlocks.BLENDER);
		return helper.getBlockEntity(BLENDER, BlenderBlockEntity.class);
	}

	private static void fill(BlenderBlockEntity blender, Item fruit, int count) {
		for (int slot = 0; slot < BlenderBlockEntity.FRUITS; slot++) {
			blender.setItem(slot, new ItemStack(fruit, count));
		}
	}

	/** Runs the blender many times at once, so that a test doesn't have to wait. */
	private static void run(GameTestHelper helper, BlenderBlockEntity blender, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			BlenderBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BLENDER), helper.getBlockState(BLENDER), blender);
		}
	}

	private static boolean isLit(GameTestHelper helper) {
		return helper.getBlockState(BLENDER).getValue(BlenderBlock.LIT);
	}

	private static BlendingInput input(List<Item> fruit) {
		return new BlendingInput(fruit.stream().map(ItemStack::new).toList());
	}

	private static void assertStack(GameTestHelper helper, BlenderBlockEntity blender, int slot, Item item, int count) {
		ItemStack stack = blender.getItem(slot);
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "expected " + count + " " + item + " in slot " + slot + ", got " + stack);
	}

	private static void assertDropped(GameTestHelper helper, List<ItemStack> dropped, Item item, int count) {
		helper.assertValueEqual(dropped.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum(), count, "dropped " + item);
	}
}
