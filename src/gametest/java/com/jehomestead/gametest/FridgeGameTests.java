package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.IntStream;

import com.jehomestead.block.CabinetBlock;
import com.jehomestead.block.CabinetBlockEntity;
import com.jehomestead.block.TallCabinetBlock;
import com.jehomestead.block.Counters;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Fridges and pantries: everything that is two blocks high and keeps things. */
public class FridgeGameTests {
	private static final Block PANTRY = Counters.ALL.getFirst().pantry();
	private static final List<Block> BOTH = List.of(ModBlocks.FRIDGE, PANTRY);
	private static final BlockPos LOWER = new BlockPos(3, 2, 3);
	private static final BlockPos UPPER = LOWER.above();

	@GameTest
	public void isComplete(GameTestHelper helper) {
		helper.assertTrue(ModBlocks.FRIDGE.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "a pickaxe should be the right tool");
		helper.assertValueEqual(ModBlocks.FRIDGE.getName().getString(), "Fridge", "name");

		for (Counters.Counter counter : Counters.ALL) {
			helper.assertTrue(counter.pantry().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE) && counter.pantry().defaultBlockState().is(BlockTags.GUARDED_BY_PIGLINS), counter.pantry() + " has no tags");
			helper.assertTrue(counter.pantry().getName().getString().endsWith(" Pantry"), "name of " + counter.pantry());
		}

		helper.succeed();
	}

	@GameTest
	public void needsTwoFreeBlocks(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);

		for (Block block : BOTH) {
			helper.setBlock(LOWER.below(), Blocks.STONE);
			helper.setBlock(UPPER, Blocks.STONE);
			ItemStack stack = new ItemStack(block);
			use(helper, player, stack, LOWER.below());
			helper.assertBlockPresent(Blocks.AIR, LOWER);
			helper.assertValueEqual(stack.getCount(), 1, "fridges left without space");

			helper.setBlock(UPPER, Blocks.AIR);
			stack.set(DataComponents.CUSTOM_NAME, Component.literal("Snacks"));
			use(helper, player, stack, LOWER.below());
			helper.assertTrue(stack.isEmpty(), "the fridge should be placed");
			BlockState lower = helper.getBlockState(LOWER);
			helper.assertTrue(lower.is(block) && lower.getValue(TallCabinetBlock.HALF) == DoubleBlockHalf.LOWER, "lower half is " + lower);
			helper.assertTrue(helper.getBlockState(UPPER) == lower.setValue(TallCabinetBlock.HALF, DoubleBlockHalf.UPPER), "the upper half doesn't match");
			helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(UPPER)) == null, "only the lower half holds things");
			helper.assertValueEqual(cabinet(helper).getName().getString(), "Snacks", "name");
			helper.getLevel().removeBlock(helper.absolutePos(LOWER), false);
			helper.setBlock(UPPER, Blocks.AIR);
		}

		player.discard();
		helper.succeed();
	}

	/** Whichever half is broken, there is one fridge, or none in creative mode, and the contents drop once. */
	@GameTest
	public void breaksAsOne(GameTestHelper helper) {
		for (Block block : BOTH) {
			for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
				for (BlockPos half : List.of(LOWER, UPPER)) {
					place(helper, block);
					ItemStack named = new ItemStack(block);
					named.set(DataComponents.CUSTOM_NAME, Component.literal("Snacks"));
					cabinet(helper).applyComponentsFromItemStack(named);
					cabinet(helper).setItem(0, new ItemStack(Items.APPLE, 10));
					cabinet(helper).setItem(53, new ItemStack(Items.BREAD, 5));
					ServerPlayer player = player(helper, mode);
					player.gameMode.destroyBlock(helper.absolutePos(half));
					check(helper, block, mode == GameType.CREATIVE ? 0 : 1, mode + " " + half);
					player.discard();
				}
			}

			// Without a player, as in an explosion.
			for (BlockPos half : List.of(LOWER, UPPER)) {
				place(helper, block);
				cabinet(helper).setItem(0, new ItemStack(Items.APPLE, 10));
				cabinet(helper).setItem(53, new ItemStack(Items.BREAD, 5));
				helper.getLevel().destroyBlock(helper.absolutePos(half), true);
				check(helper, block, 1, "destroyed " + half);
			}
		}

		helper.succeed();
	}

	private static void check(GameTestHelper helper, Block block, int blocks, String how) {
		helper.assertTrue(helper.getBlockState(LOWER).isAir() && helper.getBlockState(UPPER).isAir(), "a half is left: " + how);
		List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		helper.assertValueEqual(count(drops, block.asItem()), blocks, block + ", " + how);
		helper.assertValueEqual(count(drops, Items.APPLE), 10, "apples, " + how);
		helper.assertValueEqual(count(drops, Items.BREAD), 5, "bread, " + how);
		helper.assertTrue(how.startsWith("destroyed") || drops.stream().filter(stack -> stack.is(block.asItem()))
				.allMatch(stack -> stack.getHoverName().getString().equals("Snacks")), "the name was lost: " + how);
		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
	}

	@GameTest
	public void fridgePistonsCannotTearItApart(GameTestHelper helper) {
		pistonsCannotTearItApart(helper, ModBlocks.FRIDGE);
	}

	@GameTest
	public void pantryPistonsCannotTearItApart(GameTestHelper helper) {
		pistonsCannotTearItApart(helper, PANTRY);
	}

	private static void pistonsCannotTearItApart(GameTestHelper helper, Block block) {
		place(helper, block);
		helper.setBlock(UPPER.west(), Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
		helper.setBlock(UPPER.west().above(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(5, () -> {
			helper.assertBlockPresent(block, UPPER);
			helper.assertBlockPresent(block, LOWER);
			helper.succeed();
		});
	}

	/** Into the upper half from above and from the side, and out of the lower half. */
	@GameTest(maxTicks = 120)
	public void fridgeHoppersReachBothHalves(GameTestHelper helper) {
		hoppersReachBothHalves(helper, ModBlocks.FRIDGE);
	}

	@GameTest(maxTicks = 120)
	public void pantryHoppersReachBothHalves(GameTestHelper helper) {
		hoppersReachBothHalves(helper, PANTRY);
	}

	private static void hoppersReachBothHalves(GameTestHelper helper, Block block) {
		place(helper, block);
		helper.setBlock(UPPER.above(), Blocks.HOPPER);
		helper.setBlock(UPPER.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.getBlockEntity(UPPER.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 2));
		helper.getBlockEntity(UPPER.west(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 2));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(cabinet(helper).countItem(Items.CARROT), 4, "carrots in there");
			helper.setBlock(LOWER.below(), Blocks.HOPPER);
		});
		helper.runAfterDelay(90, () -> {
			helper.assertTrue(cabinet(helper).isEmpty(), "the lower hopper should empty it");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void fridgeComparatorsReadBothHalves(GameTestHelper helper) {
		comparatorsReadBothHalves(helper, ModBlocks.FRIDGE);
	}

	@GameTest(maxTicks = 40)
	public void pantryComparatorsReadBothHalves(GameTestHelper helper) {
		comparatorsReadBothHalves(helper, PANTRY);
	}

	private static void comparatorsReadBothHalves(GameTestHelper helper, Block block) {
		place(helper, block);
		helper.setBlock(LOWER.east(), Blocks.STONE);
		helper.setBlock(UPPER.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
		CabinetBlockEntity cabinet = cabinet(helper);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(!helper.getBlockState(UPPER.east()).getValue(ComparatorBlock.POWERED), "when empty, it gives no signal");
			IntStream.range(0, 54).forEach(slot -> cabinet.setItem(slot, new ItemStack(Items.APPLE, 64)));
		});
		helper.runAfterDelay(15, () -> {
			for (BlockPos half : List.of(LOWER, UPPER)) {
				helper.assertValueEqual(helper.getBlockState(half).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(half), Direction.EAST), 15, "signal of a full one");
			}

			helper.assertTrue(helper.getBlockState(UPPER.east()).getValue(ComparatorBlock.POWERED), "the comparator beside the upper half should notice");
			helper.succeed();
		});
	}

	/** Both halves open, whichever is clicked, and close again. */
	@GameTest
	public void fridgeOpensFromEitherHalf(GameTestHelper helper) {
		opensFromEitherHalf(helper, ModBlocks.FRIDGE);
	}

	@GameTest
	public void pantryOpensFromEitherHalf(GameTestHelper helper) {
		opensFromEitherHalf(helper, PANTRY);
	}

	private static void opensFromEitherHalf(GameTestHelper helper, Block block) {
		place(helper, block);
		ServerPlayer player = player(helper, GameType.SURVIVAL);

		for (BlockPos half : List.of(LOWER, UPPER)) {
			use(helper, player, ItemStack.EMPTY, half);
			helper.assertTrue(player.containerMenu instanceof StorageMenu menu && menu.getContainer() == cabinet(helper), "it should show what was clicked");
			helper.assertTrue(isOpen(helper, LOWER) && isOpen(helper, UPPER), "both halves should be open");
			cabinet(helper).setItem(half == LOWER ? 0 : 53, new ItemStack(Items.APPLE));
			player.closeContainer();
			helper.assertTrue(!isOpen(helper, LOWER) && !isOpen(helper, UPPER), "both halves should be closed");
		}

		helper.assertValueEqual(cabinet(helper).countItem(Items.APPLE), 2, "apples after opening and closing");
		player.discard();
		helper.succeed();
	}

	private static void place(GameTestHelper helper, Block block) {
		helper.setBlock(LOWER, block);
		helper.setBlock(UPPER, block.defaultBlockState().setValue(TallCabinetBlock.HALF, DoubleBlockHalf.UPPER));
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
