package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.IntStream;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.RangeHoodBlock;
import com.jehomestead.block.StoveBlock;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.block.StoveMenu;
import com.jehomestead.item.ModItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class StoveGameTests {
	private static final BlockPos STOVE = new BlockPos(3, 3, 3);
	private static final int FUEL = StoveBlockEntity.FUEL;
	private static final int RESULTS = StoveBlockEntity.RESULTS;
	/** As long as in vanilla's smoker. */
	private static final int TIME = 200;
	private static final List<Item> RAW = List.of(Items.BEEF, Items.CHICKEN, ModItems.RAW_BACON, Items.CACTUS);
	private static final List<Item> COOKED = List.of(Items.COOKED_BEEF, Items.COOKED_CHICKEN, ModItems.BACON, ModItems.GRILLED_CACTUS);

	/** Lets the game itself run the stove, next to vanilla's smoker. */
	@GameTest(maxTicks = 260)
	public void cooksFourFoodsAsFastAsASmokerCooksOne(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		BlockPos smokerPos = STOVE.east(2);
		helper.setBlock(smokerPos, Blocks.SMOKER);
		var smoker = helper.getBlockEntity(smokerPos, SmokerBlockEntity.class);
		smoker.setItem(0, new ItemStack(Items.BEEF));
		smoker.setItem(1, new ItemStack(Items.COAL));
		fill(stove, 1);
		stove.setItem(FUEL, new ItemStack(Items.COAL));

		helper.runAfterDelay(TIME / 2, () -> {
			helper.assertTrue(isLit(helper), "the stove should burn");
			helper.assertTrue(stove.getItem(RESULTS).isEmpty(), "the food is done too early");
			helper.assertTrue(stove.getFood(0).is(Items.BEEF), "raw beef should be in the pan");
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(smoker.getItem(2).is(Items.COOKED_BEEF), "waiting for the smoker");
			IntStream.range(0, 4).forEach(burner -> assertStack(helper, stove, RESULTS + burner, COOKED.get(burner), 1));
			helper.assertTrue(stove.getFood(0).is(Items.COOKED_BEEF), "the finished beef should stay in the pan");
		});
	}

	/** Up to three blocks above, unless something solid is in between. */
	@GameTest
	public void hoodsTakeInTheSmoke(GameTestHelper helper) {
		BlockPos fire = helper.absolutePos(STOVE);
		helper.assertTrue(!RangeHoodBlock.isAbove(helper.getLevel(), fire), "there is no hood yet");

		for (int up = 1; up <= RangeHoodBlock.REACH + 1; up++) {
			helper.setBlock(STOVE.above(up), ModBlocks.RANGE_HOOD);
			helper.assertTrue(RangeHoodBlock.isAbove(helper.getLevel(), fire) == up <= RangeHoodBlock.REACH, "hood " + up + " blocks above");
			helper.setBlock(STOVE.above(up), Blocks.AIR);
		}

		helper.setBlock(STOVE.above(3), ModBlocks.RANGE_HOOD);
		helper.setBlock(STOVE.above(1), Blocks.GLASS_PANE);
		helper.assertTrue(RangeHoodBlock.isAbove(helper.getLevel(), fire), "smoke goes around small things");
		helper.setBlock(STOVE.above(2), Blocks.STONE);
		helper.assertTrue(!RangeHoodBlock.isAbove(helper.getLevel(), fire), "no smoke goes through stone");
		helper.succeed();
	}

	@GameTest
	public void hoodsHaveALight(GameTestHelper helper) {
		helper.setBlock(STOVE, ModBlocks.RANGE_HOOD);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (boolean lit : new boolean[] {true, false, true}) {
			BlockState state = helper.getBlockState(STOVE);
			helper.assertTrue(state.getValue(RangeHoodBlock.LIT) == lit && state.getLightEmission() == (lit ? 14 : 0), "light of " + state);
			helper.useBlock(STOVE, player);
		}

		helper.assertTrue(ModBlocks.RANGE_HOOD.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "a pickaxe should be the right tool");
		helper.assertValueEqual(ModBlocks.RANGE_HOOD.getName().getString(), "Range Hood", "name");
		helper.destroyBlock(STOVE);
		helper.succeed();
	}

	/** Coal cooks eight foods in a smoker, and eight on every burner here. */
	@GameTest
	public void onePieceOfFuelHeatsAllBurners(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		fill(stove, 20);
		stove.setItem(FUEL, new ItemStack(Items.COAL));
		run(helper, stove, TIME * 8);

		for (int burner = 0; burner < 4; burner++) {
			assertStack(helper, stove, RESULTS + burner, COOKED.get(burner), 8);
			assertStack(helper, stove, burner, RAW.get(burner), 12);
		}

		run(helper, stove, TIME * 2);
		assertStack(helper, stove, RESULTS, Items.COOKED_BEEF, 8);
		helper.assertTrue(!isLit(helper), "the fire should be out");
		helper.succeed();
	}

	@GameTest
	public void burnersWorkOnTheirOwn(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		stove.setItem(FUEL, new ItemStack(Items.COAL, 4));
		run(helper, stove, 5);
		assertStack(helper, stove, FUEL, Items.COAL, 4);

		// One full, one with something else in the way, one that starts later, and one without food.
		stove.setItem(0, new ItemStack(Items.BEEF, 2));
		stove.setItem(RESULTS, new ItemStack(Items.COOKED_BEEF, 63));
		stove.setItem(1, new ItemStack(Items.CHICKEN));
		stove.setItem(RESULTS + 1, new ItemStack(Items.APPLE));
		run(helper, stove, TIME / 2);
		stove.setItem(2, new ItemStack(Items.COD));
		run(helper, stove, TIME / 2);
		assertStack(helper, stove, RESULTS, Items.COOKED_BEEF, 64);
		helper.assertTrue(stove.getItem(RESULTS + 2).isEmpty(), "the cod is done too early");
		run(helper, stove, TIME / 2);
		assertStack(helper, stove, RESULTS + 2, Items.COOKED_COD, 1);
		run(helper, stove, TIME);
		assertStack(helper, stove, 0, Items.BEEF, 1);
		assertStack(helper, stove, 1, Items.CHICKEN, 1);
		assertStack(helper, stove, RESULTS + 1, Items.APPLE, 1);
		assertStack(helper, stove, FUEL, Items.COAL, 3);

		// Another food starts over.
		stove.setItem(3, new ItemStack(Items.MUTTON));
		run(helper, stove, TIME - 1);
		stove.setItem(3, new ItemStack(Items.PORKCHOP));
		run(helper, stove, TIME - 1);
		helper.assertTrue(stove.getItem(RESULTS + 3).isEmpty(), "the porkchop kept the time of the mutton");
		run(helper, stove, 1);
		assertStack(helper, stove, RESULTS + 3, Items.COOKED_PORKCHOP, 1);
		helper.succeed();
	}

	/** The menu knows how long each burner takes, and what it waits for. */
	@GameTest
	public void menuSaysWhatIsGoingOn(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		StoveMenu menu = (StoveMenu) stove.createMenu(1, player.getInventory(), player);
		stove.setItem(0, new ItemStack(Items.BEEF, 3));
		stove.setItem(1, new ItemStack(Items.CHICKEN));
		stove.setItem(RESULTS + 1, new ItemStack(Items.APPLE));
		run(helper, stove, 2);
		helper.assertTrue(menu.needsFuel() && !menu.isFull(0) && menu.isFull(1) && menu.getTicksLeft(0) == 0, "the beef should wait for fuel and the chicken for room");
		stove.setItem(FUEL, new ItemStack(Items.COAL));
		run(helper, stove, TIME + 10);
		helper.assertTrue(!menu.needsFuel(), "there is fuel");
		helper.assertValueEqual(menu.getTicksLeft(0), TIME * 2 - 10, "time left for the beef");
		helper.assertValueEqual(menu.getTicksLeft(1), 0, "time left for the chicken");
		helper.assertValueEqual(menu.getTicksLeft(2), 0, "time left for nothing");
		helper.succeed();
	}

	@GameTest
	public void lavaLeavesItsBucket(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		stove.setItem(FUEL, new ItemStack(Items.LAVA_BUCKET));
		stove.setItem(0, new ItemStack(Items.BEEF));
		helper.assertTrue(!stove.canTakeItemThroughFace(FUEL, stove.getItem(FUEL), Direction.DOWN), "hoppers should leave the lava");
		run(helper, stove, 1);
		assertStack(helper, stove, FUEL, Items.BUCKET, 1);
		helper.assertTrue(stove.canTakeItemThroughFace(FUEL, stove.getItem(FUEL), Direction.DOWN), "hoppers should take the bucket");
		helper.succeed();
	}

	/** Food from above on all burners, fuel from the side, finished food out below. */
	@GameTest(maxTicks = 500)
	public void worksWithHoppers(GameTestHelper helper) {
		helper.setBlock(STOVE.below(), Blocks.HOPPER);
		StoveBlockEntity stove = place(helper);
		helper.setBlock(STOVE.above(), Blocks.HOPPER);
		helper.setBlock(STOVE.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		HopperBlockEntity above = helper.getBlockEntity(STOVE.above(), HopperBlockEntity.class);
		HopperBlockEntity beside = helper.getBlockEntity(STOVE.west(), HopperBlockEntity.class);
		HopperBlockEntity below = helper.getBlockEntity(STOVE.below(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.BEEF, 4));
		above.setItem(1, new ItemStack(Items.STICK));
		beside.setItem(0, new ItemStack(Items.COAL));

		helper.runAfterDelay(60, () -> IntStream.range(0, 4).forEach(burner -> assertStack(helper, stove, burner, Items.BEEF, 1)));
		helper.succeedWhen(() -> {
			assertCount(helper, below.getItem(0), Items.COOKED_BEEF, 4);
			helper.assertTrue(below.getItem(1).isEmpty(), "only cooked food should come out below");
			assertCount(helper, above.getItem(1), Items.STICK, 1);
			helper.assertTrue(stove.isEmpty(), "something is left on the stove");
		});
	}

	@GameTest
	public void shiftClickPutsEveryFoodOnItsOwnBurner(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		List<Item> items = List.of(Items.BEEF, Items.CHICKEN, Items.BEEF, Items.COD, Items.COAL, Items.DIRT);
		IntStream.range(0, items.size()).forEach(i -> player.getInventory().setItem(9 + i, new ItemStack(items.get(i), 10)));
		StoveMenu menu = new StoveMenu(1, player.getInventory(), stove, new SimpleContainerData(10));
		IntStream.range(0, items.size()).forEach(i -> menu.quickMoveStack(player, StoveBlockEntity.SLOTS + i));
		assertStack(helper, stove, 0, Items.BEEF, 20);
		assertStack(helper, stove, 1, Items.CHICKEN, 10);
		assertStack(helper, stove, 2, Items.COD, 10);
		helper.assertTrue(stove.getItem(3).isEmpty(), "the last burner should be free");
		assertStack(helper, stove, FUEL, Items.COAL, 10);
		assertCount(helper, player.getInventory().getItem(0), Items.DIRT, 10);
		helper.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.IRON_ORE)) && !menu.getSlot(RESULTS).mayPlace(new ItemStack(Items.COOKED_BEEF))
				&& !menu.getSlot(FUEL).mayPlace(new ItemStack(Items.BEEF)), "a slot takes the wrong items");
		menu.quickMoveStack(player, 0);
		helper.assertValueEqual(player.getInventory().countItem(Items.BEEF), 20, "beef taken back");
		helper.assertTrue(stove.getItem(0).isEmpty(), "the beef was copied");
		helper.succeed();
	}

	/** Also what comes out: the food of all burners gives experience once, when it falls out. */
	@GameTest
	public void breakingDropsEverythingOnce(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		fill(stove, 12);
		stove.setItem(FUEL, new ItemStack(Items.COAL, 3));
		run(helper, stove, TIME * 8);
		helper.getLevel().destroyBlock(helper.absolutePos(STOVE), true);
		List<ItemStack> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().map(ItemEntity::getItem).toList();

		for (int burner = 0; burner < 4; burner++) {
			assertDropped(helper, dropped, RAW.get(burner), 4);
			assertDropped(helper, dropped, COOKED.get(burner), 8);
		}

		assertDropped(helper, dropped, Items.COAL, 2);
		assertDropped(helper, dropped, ModBlocks.STOVE_ITEM, 1);
		helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, helper.getBounds()).isEmpty(), "no experience");
		helper.succeed();
	}

	@GameTest
	public void everythingIsSaved(GameTestHelper helper) {
		StoveBlockEntity stove = place(helper);
		fill(stove, 5);
		stove.setItem(FUEL, new ItemStack(Items.COAL, 2));
		run(helper, stove, TIME + 70);
		var registries = helper.getLevel().registryAccess();
		StoveBlockEntity loaded = (StoveBlockEntity) BlockEntity.loadStatic(helper.absolutePos(STOVE), helper.getBlockState(STOVE),
				stove.saveWithFullMetadata(registries), registries);
		helper.getLevel().setBlockEntity(loaded);

		for (int slot = 0; slot < StoveBlockEntity.SLOTS; slot++) {
			helper.assertTrue(ItemStack.matches(loaded.getItem(slot), stove.getItem(slot)), "slot " + slot + " changed");
		}

		run(helper, loaded, TIME - 71);
		assertStack(helper, loaded, RESULTS, Items.COOKED_BEEF, 1);
		run(helper, loaded, 1);
		IntStream.range(0, 4).forEach(burner -> assertStack(helper, loaded, RESULTS + burner, COOKED.get(burner), 2));
		assertStack(helper, loaded, FUEL, Items.COAL, 1);
		helper.succeed();
	}

	private static StoveBlockEntity place(GameTestHelper helper) {
		helper.setBlock(STOVE, ModBlocks.STOVE);
		return helper.getBlockEntity(STOVE, StoveBlockEntity.class);
	}

	private static void fill(StoveBlockEntity stove, int count) {
		IntStream.range(0, 4).forEach(burner -> stove.setItem(burner, new ItemStack(RAW.get(burner), count)));
	}

	/** Runs the stove many times at once, so that a test doesn't have to wait. */
	private static void run(GameTestHelper helper, StoveBlockEntity stove, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			StoveBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(STOVE), helper.getBlockState(STOVE), stove);
		}
	}

	private static boolean isLit(GameTestHelper helper) {
		return helper.getBlockState(STOVE).getValue(StoveBlock.LIT);
	}

	private static void assertStack(GameTestHelper helper, StoveBlockEntity stove, int slot, Item item, int count) {
		ItemStack stack = stove.getItem(slot);
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "expected " + count + " " + item + " in slot " + slot + ", got " + stack);
	}

	private static void assertCount(GameTestHelper helper, ItemStack stack, Item item, int count) {
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "expected " + count + " " + item + ", got " + stack);
	}

	private static void assertDropped(GameTestHelper helper, List<ItemStack> dropped, Item item, int count) {
		helper.assertValueEqual(dropped.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum(), count, "dropped " + item);
	}
}
