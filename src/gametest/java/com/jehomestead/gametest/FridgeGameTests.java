package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.IntStream;

import com.jehomestead.block.CabinetBlock;
import com.jehomestead.block.CabinetBlockEntity;
import com.jehomestead.block.FridgeBlock;
import com.jehomestead.block.ModBlocks;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class FridgeGameTests {
	private static final BlockPos LOWER = new BlockPos(3, 2, 3);
	private static final BlockPos UPPER = LOWER.above();

	@GameTest
	public void isComplete(GameTestHelper helper) {
		for (Item cold : List.of(Items.SNOW_BLOCK, Items.ICE)) {
			RecipeGameTests.craft(helper, ModBlocks.FRIDGE_ITEM, 1, List.of(), Items.IRON_INGOT, Items.CHEST, Items.IRON_INGOT,
					Items.IRON_INGOT, cold, Items.IRON_INGOT, Items.IRON_INGOT, Items.CHEST, Items.IRON_INGOT);
		}

		helper.assertTrue(ModBlocks.FRIDGE.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "a pickaxe should be the right tool");
		helper.assertValueEqual(ModBlocks.FRIDGE.getName().getString(), "Fridge", "name");
		helper.succeed();
	}

	@GameTest
	public void needsTwoFreeBlocks(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(LOWER.below(), Blocks.STONE);
		helper.setBlock(UPPER, Blocks.STONE);
		ItemStack stack = new ItemStack(ModBlocks.FRIDGE_ITEM);
		use(helper, player, stack, LOWER.below());
		helper.assertBlockPresent(Blocks.AIR, LOWER);
		helper.assertValueEqual(stack.getCount(), 1, "fridges left without space");

		helper.setBlock(UPPER, Blocks.AIR);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Snacks"));
		use(helper, player, stack, LOWER.below());
		helper.assertTrue(stack.isEmpty(), "the fridge should be placed");
		BlockState lower = helper.getBlockState(LOWER);
		helper.assertTrue(lower.is(ModBlocks.FRIDGE) && lower.getValue(FridgeBlock.HALF) == DoubleBlockHalf.LOWER, "lower half is " + lower);
		helper.assertTrue(helper.getBlockState(UPPER) == lower.setValue(FridgeBlock.HALF, DoubleBlockHalf.UPPER), "the upper half doesn't match");
		helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(UPPER)) == null, "only the lower half holds things");
		helper.assertValueEqual(cabinet(helper).getName().getString(), "Snacks", "name");
		player.discard();
		helper.succeed();
	}

	/** Whichever half is broken, there is one fridge, or none in creative mode, and the contents drop once. */
	@GameTest
	public void breaksAsOne(GameTestHelper helper) {
		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
			for (BlockPos half : List.of(LOWER, UPPER)) {
				place(helper);
				ItemStack named = new ItemStack(ModBlocks.FRIDGE_ITEM);
				named.set(DataComponents.CUSTOM_NAME, Component.literal("Snacks"));
				cabinet(helper).applyComponentsFromItemStack(named);
				cabinet(helper).setItem(0, new ItemStack(Items.APPLE, 10));
				cabinet(helper).setItem(53, new ItemStack(Items.BREAD, 5));
				ServerPlayer player = player(helper, mode);
				player.gameMode.destroyBlock(helper.absolutePos(half));
				check(helper, mode == GameType.CREATIVE ? 0 : 1, mode + " " + half);
				player.discard();
			}
		}

		// Without a player, as in an explosion.
		for (BlockPos half : List.of(LOWER, UPPER)) {
			place(helper);
			cabinet(helper).setItem(0, new ItemStack(Items.APPLE, 10));
			cabinet(helper).setItem(53, new ItemStack(Items.BREAD, 5));
			helper.getLevel().destroyBlock(helper.absolutePos(half), true);
			check(helper, 1, "destroyed " + half);
		}

		helper.succeed();
	}

	private static void check(GameTestHelper helper, int fridges, String how) {
		helper.assertTrue(helper.getBlockState(LOWER).isAir() && helper.getBlockState(UPPER).isAir(), "a half is left: " + how);
		List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		helper.assertValueEqual(count(drops, ModBlocks.FRIDGE_ITEM), fridges, "fridges, " + how);
		helper.assertValueEqual(count(drops, Items.APPLE), 10, "apples, " + how);
		helper.assertValueEqual(count(drops, Items.BREAD), 5, "bread, " + how);
		helper.assertTrue(how.startsWith("destroyed") || drops.stream().filter(stack -> stack.is(ModBlocks.FRIDGE_ITEM))
				.allMatch(stack -> stack.getHoverName().getString().equals("Snacks")), "the name was lost: " + how);
		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
	}

	@GameTest
	public void pistonsCannotTearItApart(GameTestHelper helper) {
		place(helper);
		helper.setBlock(UPPER.west(), Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
		helper.setBlock(UPPER.west().above(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(5, () -> {
			helper.assertBlockPresent(ModBlocks.FRIDGE, UPPER);
			helper.assertBlockPresent(ModBlocks.FRIDGE, LOWER);
			helper.succeed();
		});
	}

	/** Into the upper half from above and from the side, and out of the lower half. */
	@GameTest(maxTicks = 120)
	public void hoppersReachBothHalves(GameTestHelper helper) {
		place(helper);
		helper.setBlock(UPPER.above(), Blocks.HOPPER);
		helper.setBlock(UPPER.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.getBlockEntity(UPPER.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 2));
		helper.getBlockEntity(UPPER.west(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 2));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(cabinet(helper).countItem(Items.CARROT), 4, "carrots in the fridge");
			helper.setBlock(LOWER.below(), Blocks.HOPPER);
		});
		helper.runAfterDelay(90, () -> {
			helper.assertTrue(cabinet(helper).isEmpty(), "the lower hopper should empty the fridge");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void comparatorsReadBothHalves(GameTestHelper helper) {
		place(helper);
		helper.setBlock(LOWER.east(), Blocks.STONE);
		helper.setBlock(UPPER.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
		CabinetBlockEntity cabinet = cabinet(helper);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(!helper.getBlockState(UPPER.east()).getValue(ComparatorBlock.POWERED), "an empty fridge gives no signal");
			IntStream.range(0, 54).forEach(slot -> cabinet.setItem(slot, new ItemStack(Items.APPLE, 64)));
		});
		helper.runAfterDelay(15, () -> {
			for (BlockPos half : List.of(LOWER, UPPER)) {
				helper.assertValueEqual(helper.getBlockState(half).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(half), Direction.EAST), 15, "signal of full fridge");
			}

			helper.assertTrue(helper.getBlockState(UPPER.east()).getValue(ComparatorBlock.POWERED), "the comparator beside the upper half should notice");
			helper.succeed();
		});
	}

	/** Both halves open, whichever is clicked, and close again. */
	@GameTest
	public void opensFromEitherHalf(GameTestHelper helper) {
		place(helper);
		ServerPlayer player = player(helper, GameType.SURVIVAL);

		for (BlockPos half : List.of(LOWER, UPPER)) {
			use(helper, player, ItemStack.EMPTY, half);
			helper.assertTrue(player.containerMenu instanceof StorageMenu menu && menu.getContainer() == cabinet(helper), "it should show the fridge");
			helper.assertTrue(isOpen(helper, LOWER) && isOpen(helper, UPPER), "both halves should be open");
			cabinet(helper).setItem(half == LOWER ? 0 : 53, new ItemStack(Items.APPLE));
			player.closeContainer();
			helper.assertTrue(!isOpen(helper, LOWER) && !isOpen(helper, UPPER), "both halves should be closed");
		}

		helper.assertValueEqual(cabinet(helper).countItem(Items.APPLE), 2, "apples after opening and closing");
		player.discard();
		helper.succeed();
	}

	static void place(GameTestHelper helper) {
		helper.setBlock(LOWER, ModBlocks.FRIDGE);
		helper.setBlock(UPPER, ModBlocks.FRIDGE.defaultBlockState().setValue(FridgeBlock.HALF, DoubleBlockHalf.UPPER));
	}

	private static CabinetBlockEntity cabinet(GameTestHelper helper) {
		return helper.getBlockEntity(LOWER, CabinetBlockEntity.class);
	}

	private static ServerPlayer player(GameTestHelper helper, GameType mode) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(mode);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(LOWER.north(2))));
		return player;
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false));
	}

	private static boolean isOpen(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).getValue(CabinetBlock.OPEN);
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
