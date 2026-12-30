package com.jeconfections.gametest;

import java.util.List;
import java.util.Map;

import com.jeconfections.block.CuttingBoardBlock;
import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.item.ModItems;
import com.jeconfections.recipe.CuttingRecipe;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public class CuttingBoardGameTests {
	private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
	private static final BlockPos BOARD = FLOOR.above();

	private record Pieces(Item item, int count) {
	}

	private static final Map<Item, Pieces> CUTS = Map.ofEntries(
			Map.entry(Items.PORKCHOP, new Pieces(ModItems.RAW_BACON, 3)),
			Map.entry(Items.COOKED_PORKCHOP, new Pieces(ModItems.BACON, 3)),
			Map.entry(Items.BEEF, new Pieces(ModItems.RAW_BEEF_PATTY, 2)),
			Map.entry(Items.COOKED_BEEF, new Pieces(ModItems.BEEF_PATTY, 2)),
			Map.entry(Items.CHICKEN, new Pieces(ModItems.RAW_CHICKEN_STRIP, 3)),
			Map.entry(Items.COOKED_CHICKEN, new Pieces(ModItems.CHICKEN_STRIP, 3)),
			Map.entry(Items.MUTTON, new Pieces(ModItems.RAW_MUTTON_CHOP, 2)),
			Map.entry(Items.COOKED_MUTTON, new Pieces(ModItems.MUTTON_CHOP, 2)),
			Map.entry(Items.RABBIT, new Pieces(ModItems.RAW_RABBIT_LEG, 2)),
			Map.entry(Items.COOKED_RABBIT, new Pieces(ModItems.RABBIT_LEG, 2)),
			Map.entry(Items.COD, new Pieces(ModItems.RAW_COD_FILLET, 2)),
			Map.entry(Items.COOKED_COD, new Pieces(ModItems.COD_FILLET, 2)),
			Map.entry(Items.SALMON, new Pieces(ModItems.RAW_SALMON_SLICE, 2)),
			Map.entry(Items.COOKED_SALMON, new Pieces(ModItems.SALMON_SLICE, 2)),
			Map.entry(ModItems.TOMATO, new Pieces(ModItems.TOMATO_SLICES, 2)),
			Map.entry(ModItems.ONION, new Pieces(ModItems.ONION_SLICES, 2)),
			Map.entry(ModItems.CUCUMBER, new Pieces(ModItems.CUCUMBER_SLICES, 2)),
			Map.entry(Items.CARROT, new Pieces(ModItems.CARROT_STICKS, 3)),
			Map.entry(Items.POTATO, new Pieces(ModItems.RAW_FRIES, 1)));

	@GameTest
	public void cutsEverything(GameTestHelper helper) {
		FoodBlockEntity board = placeBoard(helper);

		CUTS.forEach((whole, pieces) -> {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(whole));
			helper.useBlock(BOARD, player);
			helper.assertTrue(board.getFood().is(whole) && player.getMainHandItem().isEmpty(), whole + " was not put on the board");

			ItemStack knife = new ItemStack(ModItems.KNIFE);
			player.setItemInHand(InteractionHand.MAIN_HAND, knife);
			helper.useBlock(BOARD, player);
			helper.assertTrue(board.getFood().isEmpty(), whole + " is still on the board");
			helper.assertValueEqual(knife.getDamageValue(), 1, "wear of the knife");
			assertDropped(helper, pieces.item(), pieces.count());
		});

		helper.succeed();
	}

	@GameTest
	public void takesOnePieceOfMeatAndGivesItBack(GameTestHelper helper) {
		FoodBlockEntity board = placeBoard(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 5));
		helper.useBlock(BOARD, player);
		helper.useBlock(BOARD, player);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 4, "beef left in hand");
		helper.assertValueEqual(board.getFood().getCount(), 1, "beef on the board");

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(BOARD, player);
		helper.assertTrue(board.getFood().isEmpty(), "the beef was not taken back");
		helper.assertValueEqual(player.getInventory().countItem(Items.BEEF), 1, "beef taken back");
		helper.succeed();
	}

	@GameTest
	public void cutsWithTheKnifeInTheOtherHand(GameTestHelper helper) {
		FoodBlockEntity board = placeBoard(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PORKCHOP, 2));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.KNIFE));
		helper.useBlock(BOARD, player);
		helper.useBlock(BOARD, player);
		helper.assertTrue(board.getFood().isEmpty(), "the porkchop was not cut");
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "porkchops left");
		helper.assertValueEqual(player.getOffhandItem().getDamageValue(), 1, "wear of the knife");
		assertDropped(helper, ModItems.RAW_BACON, 3);
		helper.succeed();
	}

	@GameTest
	public void rejectsWhatCannotBeCut(GameTestHelper helper) {
		FoodBlockEntity board = placeBoard(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (Item item : List.of(Items.STICK, Items.BREAD, Items.PUFFERFISH, ModItems.LETTUCE, ModItems.RAW_BACON, ModItems.BEEF_PATTY,
				ModItems.COD_FILLET, ModItems.CARROT_STICKS, ModItems.KNIFE)) {
			helper.assertTrue(CuttingRecipe.find(helper.getLevel(), new ItemStack(item)).isEmpty(), item + " should not be cuttable");
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
			helper.useBlock(BOARD, player);
			helper.assertTrue(board.getFood().isEmpty(), item + " should not go on the board");
		}

		helper.succeed();
	}

	@GameTest
	public void onlyKnivesCut(GameTestHelper helper) {
		FoodBlockEntity board = placeBoard(helper);
		board.setFood(new ItemStack(Items.BEEF));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (Item item : List.of(Items.IRON_SWORD, Items.SHEARS, Items.STICK)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
			helper.useBlock(BOARD, player);
			helper.assertTrue(board.getFood().is(Items.BEEF), item + " should not cut");
		}

		helper.succeed();
	}

	@GameTest
	public void wornKnifeMakesItsLastCutAndBreaks(GameTestHelper helper) {
		FoodBlockEntity board = placeBoard(helper);
		board.setFood(new ItemStack(Items.BEEF));
		ItemStack knife = new ItemStack(ModItems.KNIFE);
		knife.setDamageValue(knife.getMaxDamage() - 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, knife);
		helper.useBlock(BOARD, player);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the knife should have broken");
		assertDropped(helper, ModItems.RAW_BEEF_PATTY, 2);
		helper.succeed();
	}

	@GameTest
	public void knifeIsAToolLikeVanillas(GameTestHelper helper) {
		ItemStack knife = new ItemStack(ModItems.KNIFE);
		helper.assertTrue(knife.is(CuttingBoardBlock.KNIVES), "the knife should be in its own tag");
		helper.assertValueEqual(knife.getMaxDamage(), 250, "uses of the knife");
		helper.assertTrue(knife.isValidRepairItem(new ItemStack(Items.IRON_INGOT)), "iron should repair the knife");
		var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
		helper.assertTrue(unbreaking.value().canEnchant(knife), "the knife should take Unbreaking");
		helper.succeed();
	}

	@GameTest
	public void breakingDropsBoardAndMeat(GameTestHelper helper) {
		placeBoard(helper).setFood(new ItemStack(Items.MUTTON));
		helper.getLevel().destroyBlock(helper.absolutePos(BOARD), true);
		List<Item> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream()
				.map(entity -> entity.getItem().getItem())
				.toList();
		helper.assertTrue(dropped.size() == 2 && dropped.containsAll(List.of(ModBlocks.CUTTING_BOARD_ITEM, Items.MUTTON)), "unexpected drops: " + dropped);
		helper.succeed();
	}

	private static FoodBlockEntity placeBoard(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		helper.setBlock(BOARD, ModBlocks.CUTTING_BOARD);
		return (FoodBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BOARD));
	}

	/** Checks the only items lying around, then removes them. */
	private static void assertDropped(GameTestHelper helper, Item item, int count) {
		List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
		helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(item) && dropped.getFirst().getItem().getCount() == count,
				"expected " + count + " " + BuiltInRegistries.ITEM.getKey(item) + ", got " + dropped.stream().map(ItemEntity::getItem).toList());
		dropped.forEach(ItemEntity::discard);
	}
}
