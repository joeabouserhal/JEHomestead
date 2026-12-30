package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.IntStream;

import com.jehomestead.block.FreezerBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageLayout;
import com.jehomestead.block.StorageMenu;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class FreezerGameTests {
	private static final BlockPos ONE = new BlockPos(3, 2, 3);
	private static final BlockPos TWO = ONE.east();

	@GameTest
	public void isComplete(GameTestHelper helper) {
		for (Item cold : List.of(Items.SNOW_BLOCK, Items.ICE)) {
			RecipeGameTests.craft(helper, ModBlocks.FREEZER_ITEM, 1, List.of(), Items.IRON_INGOT, cold, Items.IRON_INGOT,
					Items.IRON_INGOT, Items.CHEST, Items.IRON_INGOT);
		}

		helper.assertTrue(ModBlocks.FREEZER.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "a pickaxe should be the right tool");
		helper.assertValueEqual(ModBlocks.FREEZER.getName().getString(), "Chest Freezer", "name");
		helper.succeed();
	}

	/** Whichever way the player looks. */
	@GameTest
	public void joinsLikeAChest(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			BlockPos other = ONE.relative(facing.getClockWise());
			player.setYRot(facing.getOpposite().toYRot());
			helper.setBlock(ONE.below(), Blocks.STONE);
			helper.setBlock(other.below(), Blocks.STONE);
			place(helper, player, ONE, false);
			helper.assertValueEqual(helper.getBlockState(ONE).getValue(ChestBlock.FACING), facing, "direction");
			place(helper, player, other, false);
			helper.assertTrue(type(helper, ONE) == ChestType.LEFT && type(helper, other) == ChestType.RIGHT, "they should join when facing " + facing);

			helper.setBlock(other, Blocks.AIR);
			helper.assertValueEqual(type(helper, ONE), ChestType.SINGLE, "type of the one that is left");
			place(helper, player, other, true);
			helper.assertValueEqual(type(helper, other), ChestType.SINGLE, "type when placed while sneaking");

			helper.setBlock(other, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
			helper.assertValueEqual(type(helper, ONE), ChestType.SINGLE, "type beside a chest");
			helper.setBlock(other, Blocks.AIR);
			helper.setBlock(ONE, Blocks.AIR);
		}

		player.discard();
		helper.succeed();
	}

	/** One and two freezers: the right screen, name and slots, shift-clicks, and lids that move together. */
	@GameTest(maxTicks = 60)
	public void opensAloneAndJoined(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(ONE, ModBlocks.FREEZER);
		check(helper, player, StorageLayout.FREEZER, "Chest Freezer");
		join(helper);
		check(helper, player, StorageLayout.LARGE_FREEZER, "Large Chest Freezer");

		helper.setBlock(TWO.above(), Blocks.STONE);
		use(helper, player, ItemStack.EMPTY, ONE);
		helper.assertTrue(player.containerMenu == player.inventoryMenu, "a solid block above one half should keep both shut");
		helper.setBlock(TWO.above(), Blocks.AIR);

		use(helper, player, ItemStack.EMPTY, TWO);
		helper.assertTrue(isOpen(helper, ONE) && isOpen(helper, TWO), "both lids should be open");
		player.setPos(player.getX() + 100, player.getY(), player.getZ());
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(!isOpen(helper, ONE) && !isOpen(helper, TWO), "the lids should close when the player is gone");
			player.discard();
			helper.succeed();
		});
	}

	private static void check(GameTestHelper helper, ServerPlayer player, StorageLayout layout, String title) {
		player.getInventory().setItem(0, new ItemStack(Items.APPLE, 7));
		use(helper, player, player.getInventory().getItem(0), ONE);
		helper.assertTrue(player.containerMenu instanceof StorageMenu, title + " should open");
		StorageMenu menu = (StorageMenu) player.containerMenu;
		int size = layout.slots();
		helper.assertTrue(menu.getLayout() == layout && menu.getBlock() == ModBlocks.FREEZER, "wrong screen for " + title);
		helper.assertValueEqual(menu.slots.size(), size + 36, "slots of " + title);

		for (Slot slot : menu.slots) {
			helper.assertTrue(slot.x >= 0 && slot.x + 16 <= layout.width() && slot.y + 16 <= layout.height(), "slot " + slot.index + " is outside");
			helper.assertTrue(slot.index < size == slot.y < layout.inventoryTop(), "slot " + slot.index + " is in the wrong part");
		}

		menu.quickMoveStack(player, size + 27);
		helper.assertValueEqual(menu.getContainer().countItem(Items.APPLE), 7, "apples moved into " + title);
		menu.quickMoveStack(player, 0);
		helper.assertTrue(menu.getContainer().isEmpty() && player.getInventory().countItem(Items.APPLE) == 7, "the apples should be back");
		player.closeContainer();
		player.getInventory().clearContent();
		helper.assertTrue(!isOpen(helper, ONE), title + " should close");
		var provider = helper.getBlockState(ONE).getMenuProvider(helper.getLevel(), helper.absolutePos(ONE));
		helper.assertValueEqual(provider.getDisplayName().getString(), title, "title");
	}

	/** Breaking one of two leaves the other with its own contents. */
	@GameTest
	public void breaksInHalves(GameTestHelper helper) {
		join(helper);
		ItemStack named = new ItemStack(ModBlocks.FREEZER_ITEM);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Fish"));
		freezer(helper, ONE).applyComponentsFromItemStack(named);
		freezer(helper, ONE).setItem(0, new ItemStack(Items.APPLE, 10));
		freezer(helper, TWO).setItem(26, new ItemStack(Items.BREAD, 5));
		helper.getLevel().destroyBlock(helper.absolutePos(ONE), true);
		List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		helper.assertValueEqual(count(drops, Items.APPLE), 10, "apples dropped");
		helper.assertValueEqual(count(drops, Items.BREAD), 0, "bread dropped");
		helper.assertTrue(count(drops, ModBlocks.FREEZER_ITEM) == 1 && drops.stream().anyMatch(stack -> stack.getHoverName().getString().equals("Fish")),
				"one freezer should drop, with its name: " + drops);
		helper.assertValueEqual(type(helper, TWO), ChestType.SINGLE, "type of the one that is left");
		helper.assertValueEqual(freezer(helper, TWO).countItem(Items.BREAD), 5, "bread left");
		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
		helper.succeed();
	}

	/** Through one half, hoppers and comparators reach both. */
	@GameTest(maxTicks = 100)
	public void hoppersAndComparatorsReachBothHalves(GameTestHelper helper) {
		join(helper);
		helper.setBlock(ONE.above(), Blocks.HOPPER);
		helper.getBlockEntity(ONE.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 3));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(freezer(helper, ONE).countItem(Items.CARROT) + freezer(helper, TWO).countItem(Items.CARROT), 3, "carrots inside");
			helper.setBlock(ONE.above(), Blocks.AIR);

			for (BlockPos half : List.of(ONE, TWO)) {
				IntStream.range(0, 27).forEach(slot -> freezer(helper, half).setItem(slot, new ItemStack(Items.APPLE, 64)));
			}

			for (BlockPos half : List.of(ONE, TWO)) {
				helper.assertValueEqual(helper.getBlockState(half).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(half), Direction.NORTH), 15, "signal when full");
			}

			freezer(helper, ONE).clearContent();
			freezer(helper, TWO).clearContent();
			freezer(helper, ONE).setItem(0, new ItemStack(Items.EGG));
			freezer(helper, TWO).setItem(0, new ItemStack(Items.EGG));
			helper.setBlock(TWO.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		});
		helper.runAfterDelay(80, () -> {
			helper.assertTrue(freezer(helper, ONE).isEmpty() && freezer(helper, TWO).isEmpty(), "one hopper should empty both halves");
			helper.succeed();
		});
	}

	private static void join(GameTestHelper helper) {
		// Facing north, the left half has the other one to the east.
		helper.setBlock(ONE, ModBlocks.FREEZER.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(TWO, ModBlocks.FREEZER.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
		helper.setBlock(ONE, ModBlocks.FREEZER.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
	}

	private static FreezerBlockEntity freezer(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, FreezerBlockEntity.class);
	}

	private static ChestType type(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).getValue(ChestBlock.TYPE);
	}

	private static boolean isOpen(GameTestHelper helper, BlockPos pos) {
		return ChestBlockEntity.getOpenCount(helper.getLevel(), helper.absolutePos(pos)) > 0;
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(ONE.north(2))));
		return player;
	}

	private static void place(GameTestHelper helper, ServerPlayer player, BlockPos pos, boolean sneaking) {
		player.setShiftKeyDown(sneaking);
		use(helper, player, new ItemStack(ModBlocks.FREEZER_ITEM), pos.below());
		player.setShiftKeyDown(false);
		helper.assertBlockPresent(ModBlocks.FREEZER, pos);
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false));
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
