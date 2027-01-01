package com.jehomestead.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.item.ModItems;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Bowls and jars of food, which are placed without a plate. */
public class PlacedFoodGameTests {
	static final Map<Item, Block> FOODS = new HashMap<>(Map.ofEntries(
			Map.entry(Items.MUSHROOM_STEW, ModBlocks.PLACED_BOWL),
			Map.entry(Items.SUSPICIOUS_STEW, ModBlocks.PLACED_BOWL),
			Map.entry(Items.RABBIT_STEW, ModBlocks.PLACED_BOWL),
			Map.entry(Items.BEETROOT_SOUP, ModBlocks.PLACED_BOWL),
			Map.entry(Items.HONEY_BOTTLE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.PUMPKIN_SOUP, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.GARDEN_SALAD, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.FRESH_SALAD, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.CHICKEN_SALAD, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.CAESAR_SALAD, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.CHICKEN_CAESAR_SALAD, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.HUMMUS, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.MOUTABAL, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.TABBOULEH, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.SALMON_RICE_BOWL, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.FRIED_RICE, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.FISH_STEW, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.ORANGE_CHICKEN, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.RICE_PUDDING, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.FRUIT_SALAD, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.TOMATO_SOUP, ModBlocks.PLACED_BOWL),
			Map.entry(ModItems.SWEET_BERRY_JAM, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.NETHER_WART_JAM, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.PLUM_JAM, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.CHOCOLATE_SAUCE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.ORANGE_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.LIMONADA, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.APPLE_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.PEAR_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.CHERRY_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.PLUM_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.MELON_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.SWEET_BERRY_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.GLOW_BERRY_JUICE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.BANANA_SMOOTHIE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.TROPICAL_SMOOTHIE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.BERRY_SMOOTHIE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.ORCHARD_SMOOTHIE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.MIXED_FRUIT_SMOOTHIE, ModBlocks.PLACED_JAR),
			Map.entry(ModItems.SWIRL_MILKSHAKE, ModBlocks.PLACED_JAR)));

	static {
		ModItems.ICE_CREAMS.forEach(flavor -> FOODS.put(flavor.milkshake(), ModBlocks.PLACED_JAR));
	}

	private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
	private static final BlockPos ABOVE = FLOOR.above();

	@GameTest
	public void bowlsAndJarsCanBePlacedAndPickedUp(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		FOODS.forEach((food, block) -> {
			Player player = sneakingPlayer(helper, new ItemStack(food, 1));
			use(helper, player);
			helper.assertBlockPresent(block, ABOVE);
			helper.assertTrue(player.getMainHandItem().isEmpty(), food + " was not used up");
			player.setShiftKeyDown(false);
			helper.useBlock(ABOVE, player);
			helper.assertBlockPresent(Blocks.AIR, ABOVE);
			helper.assertValueEqual(player.getInventory().countItem(food), 1, "count of returned " + food);
		});
		assertDropped(helper);
		helper.succeed();
	}

	@GameTest
	public void bowlsAndJarsDoNotGoOnPlates(GameTestHelper helper) {
		FOODS.keySet().forEach(food -> helper.assertFalse(PlateBlock.canHold(new ItemStack(food)), food + " should not go on a plate"));
		helper.succeed();
	}

	@GameTest
	public void onlySneakingPlaces(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		Player player = sneakingPlayer(helper, new ItemStack(Items.MUSHROOM_STEW));
		player.setShiftKeyDown(false);
		use(helper, player);
		helper.assertBlockPresent(Blocks.AIR, ABOVE);
		helper.assertTrue(player.getMainHandItem().is(Items.MUSHROOM_STEW), "the stew should still be in hand");
		helper.succeed();
	}

	@GameTest
	public void otherItemsAreNotPlaced(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);

		for (Item item : List.of(Items.BOWL, Items.GLASS_BOTTLE, Items.POTION, Items.MILK_BUCKET, Items.COD_BUCKET, Items.APPLE, ModItems.TOAST)) {
			use(helper, sneakingPlayer(helper, new ItemStack(item)));
			helper.assertBlockPresent(Blocks.AIR, ABOVE);
		}

		helper.succeed();
	}

	@GameTest
	public void suspiciousStewKeepsItsEffects(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		ItemStack stew = new ItemStack(Items.SUSPICIOUS_STEW);
		stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(MobEffects.NIGHT_VISION, 100))));
		Player player = sneakingPlayer(helper, stew.copy());
		use(helper, player);
		player.setShiftKeyDown(false);
		helper.useBlock(ABOVE, player);
		helper.assertTrue(player.getInventory().contains(held -> ItemStack.matches(held, stew)), "the stew came back changed");
		helper.succeed();
	}

	@GameTest
	public void breakingDropsTheFoodOnce(GameTestHelper helper) {
		placeStew(helper);
		helper.getLevel().destroyBlock(helper.absolutePos(ABOVE), true);
		assertDropped(helper, Items.RABBIT_STEW);
		helper.succeed();
	}

	@GameTest
	public void removingTheFloorDropsTheFood(GameTestHelper helper) {
		placeStew(helper);
		helper.setBlock(FLOOR, Blocks.AIR);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.AIR, ABOVE);
			assertDropped(helper, Items.RABBIT_STEW);
		});
	}

	private static void placeStew(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		use(helper, sneakingPlayer(helper, new ItemStack(Items.RABBIT_STEW)));
		helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(ABOVE)) instanceof FoodBlockEntity holder
				&& holder.getFood().is(Items.RABBIT_STEW), "the stew was not placed");
	}

	private static Player sneakingPlayer(GameTestHelper helper, ItemStack held) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		player.setShiftKeyDown(true);
		return player;
	}

	/** Uses the held item on top of the floor, the way the game reports it to mods. */
	private static void use(GameTestHelper helper, Player player) {
		BlockPos floor = helper.absolutePos(FLOOR);
		BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(floor.above()), Direction.UP, floor, false);
		UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	private static void assertDropped(GameTestHelper helper, Item... expected) {
		List<Item> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream()
				.map(entity -> entity.getItem().getItem())
				.toList();
		helper.assertTrue(dropped.equals(List.of(expected)), "unexpected drops: " + dropped);
	}
}
