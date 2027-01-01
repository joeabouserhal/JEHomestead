package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.jehomestead.block.CabinetBlockEntity;
import com.jehomestead.block.CounterBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.block.CabinetBlock;
import com.jehomestead.block.SinkBlock;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CounterGameTests {
	private static final BlockPos COUNTER = new BlockPos(3, 3, 3);
	private static final List<Block> STORAGE = List.of(Counters.ALL.getFirst().drawers(), Counters.ALL.getFirst().doors(), Counters.ALL.getFirst().wallCabinet(), Counters.ALL.getFirst().pantry());

	@GameTest
	public void everyWoodIsComplete(GameTestHelper helper) {
		helper.assertValueEqual(Counters.ALL.size(), 13, "number of woods");

		for (Counters.Counter counter : Counters.ALL) {
			Stream.concat(counter.blocks(), Stream.of(counter.wallCabinet(), counter.pantry(), counter.drinksRack())).forEach(block -> {
				BlockState state = block.defaultBlockState();
				helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_AXE), block + " should be broken with an axe");
				helper.assertValueEqual(state.ignitedByLava(), counter.planks().defaultBlockState().ignitedByLava(), block + " burns");
				List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(COUNTER), null, null, ItemStack.EMPTY);
				helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " drops " + drops);
				helper.assertTrue(!block.getName().getString().startsWith("block."), block + " has no name");
			});
		}

		helper.succeed();
	}

	/** Bends in all directions, whichever way the corner piece faces, with every kind of counter. */
	@GameTest
	public void topsRunAroundBends(GameTestHelper helper) {
		Counters.Counter oak = Counters.ALL.getFirst();
		List<Block> kinds = List.of(oak.plain(), oak.drawers(), oak.doors(), oak.sink());

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			for (Direction side : List.of(facing.getClockWise(), facing.getCounterClockWise())) {
				boolean right = side == facing.getClockWise();
				StairsShape outer = right ? StairsShape.OUTER_RIGHT : StairsShape.OUTER_LEFT;
				StairsShape inner = right ? StairsShape.INNER_RIGHT : StairsShape.INNER_LEFT;
				BlockPos behind = COUNTER.relative(facing.getOpposite());
				BlockPos before = COUNTER.relative(facing);
				BlockPos beside = COUNTER.relative(side);

				for (int kind = 0; kind < 4; kind++) {
					BlockState row = kinds.get((kind + 1) % 4).defaultBlockState().setValue(CounterBlock.FACING, facing);
					BlockState turned = kinds.get((kind + 2) % 4).defaultBlockState().setValue(CounterBlock.FACING, side);
					helper.setBlock(COUNTER, kinds.get(kind).defaultBlockState().setValue(CounterBlock.FACING, facing));
					checkShape(helper, StairsShape.STRAIGHT, "alone");
					helper.setBlock(behind, turned);
					checkShape(helper, outer, "in an outward bend");
					helper.assertTrue(helper.getBlockState(COUNTER).mirror(Mirror.FRONT_BACK).getValue(CounterBlock.SHAPE) == (right ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT),
							"mirroring should swap the sides");
					helper.setBlock(beside, row);
					checkShape(helper, StairsShape.STRAIGHT, "when the row goes on");
					helper.setBlock(behind, Blocks.AIR);
					helper.setBlock(before, turned);
					checkShape(helper, inner, "in an inward bend");
					helper.setBlock(beside, Blocks.AIR);
					checkShape(helper, StairsShape.STRAIGHT, "without the row");
					helper.setBlock(before, Blocks.AIR);
					helper.setBlock(behind, ModBlocks.FRIDGE.defaultBlockState().setValue(CounterBlock.FACING, side));
					checkShape(helper, StairsShape.STRAIGHT, "in front of a fridge");
					helper.setBlock(behind, Blocks.AIR);
				}
			}
		}

		helper.succeed();
	}

	private static void checkShape(GameTestHelper helper, StairsShape shape, String when) {
		helper.assertValueEqual(helper.getBlockState(COUNTER).getValue(CounterBlock.SHAPE), shape, "shape " + when);
	}

	/** A stone top stays when the counter is placed, opened, picked and broken, and counters with wooden tops still stack with new ones. */
	@GameTest
	public void keepsItsTop(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos pos = helper.absolutePos(COUNTER);
		helper.setBlock(COUNTER.below(), Blocks.STONE);

		for (Block block : Counters.ALL.get(3).blocks().toList()) {
			for (Countertop top : Countertop.values()) {
				ItemStack stack = top.on(new ItemStack(block));
				((BlockItem) stack.getItem()).place(new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack.copy(),
						new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
				helper.assertTrue(helper.getBlockState(COUNTER).is(block) && helper.getBlockState(COUNTER).getValue(Countertop.PROPERTY) == top, "placed " + top);

				if (helper.getLevel().getBlockEntity(pos) instanceof CabinetBlockEntity cabinet) {
					player.openMenu(cabinet);
					helper.assertTrue(isOpen(helper) && ((StorageMenu) player.containerMenu).getState().getValue(Countertop.PROPERTY) == top, "opened " + top);
					player.closeContainer();
				}

				helper.setBlock(COUNTER.north(), block.defaultBlockState());
				BlockState state = helper.getBlockState(COUNTER);
				helper.assertTrue(state.getValue(Countertop.PROPERTY) == top, "next to another counter " + top);
				helper.assertTrue(ItemStack.matches(state.getCloneItemStack(helper.getLevel(), pos, false), stack), "picked " + top);
				List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, helper.getLevel().getBlockEntity(pos), null, ItemStack.EMPTY);
				helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst(), stack), top + " drops " + drops);
				helper.assertTrue(block instanceof SinkBlock || state.isFaceSturdy(helper.getLevel(), pos, Direction.UP), "the top should be solid");
				helper.setBlock(COUNTER.north(), Blocks.AIR);
				helper.setBlock(COUNTER, Blocks.AIR);
			}
		}

		player.discard();
		helper.succeed();
	}

	@GameTest
	public void thingsStandOnTop(GameTestHelper helper) {
		Counters.ALL.getFirst().blocks().filter(block -> !(block instanceof SinkBlock)).forEach(block -> {
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				helper.setBlock(COUNTER, block.defaultBlockState().setValue(CounterBlock.FACING, direction));
				helper.setBlock(COUNTER.above(), ModBlocks.PLATE.defaultBlockState().setValue(PlateBlock.FACING, direction));
				helper.assertTrue(helper.getBlockState(COUNTER).isFaceSturdy(helper.getLevel(), helper.absolutePos(COUNTER), Direction.UP), "the top should be solid");
				helper.assertTrue(helper.getBlockState(COUNTER.above()).canSurvive(helper.getLevel(), helper.absolutePos(COUNTER.above())), "a plate should stand on " + block);
			}
		});
		helper.succeed();
	}

	@GameTest
	public void dropsItsContentsOnceAndKeepsItsName(GameTestHelper helper) {
		for (Block block : STORAGE) {
			CabinetBlockEntity cabinet = place(helper, block);
			ItemStack named = new ItemStack(block);
			named.set(DataComponents.CUSTOM_NAME, Component.literal("Spices"));
			cabinet.applyComponentsFromItemStack(named);
			cabinet.setItem(0, new ItemStack(Items.APPLE, 10));
			cabinet.setItem(26, new ItemStack(Items.BREAD, 5));
			helper.getLevel().destroyBlock(helper.absolutePos(COUNTER), true);
			List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
			helper.assertValueEqual(count(drops, Items.APPLE), 10, "apples from " + block);
			helper.assertValueEqual(count(drops, Items.BREAD), 5, "bread from " + block);
			helper.assertValueEqual(count(drops, block.asItem()), 1, "counters from " + block);
			helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(block.asItem()) && stack.getHoverName().getString().equals("Spices")), "the name was lost");
			helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void hoppersFillAndEmptyIt(GameTestHelper helper) {
		CabinetBlockEntity cabinet = place(helper, STORAGE.getFirst());
		helper.setBlock(COUNTER.above(), Blocks.HOPPER);
		helper.getBlockEntity(COUNTER.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 3));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(cabinet.countItem(Items.CARROT), 3, "carrots in the drawers");
			helper.setBlock(COUNTER.above(), Blocks.AIR);
			helper.setBlock(COUNTER.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		});
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(cabinet.countItem(Items.CARROT), 0, "carrots left in the drawers");
			helper.succeed();
		});
	}

	@GameTest
	public void comparatorsReadIt(GameTestHelper helper) {
		CabinetBlockEntity cabinet = place(helper, STORAGE.getLast());
		helper.assertValueEqual(signal(helper), 0, "signal of empty cupboard");
		IntStream.range(0, cabinet.getContainerSize()).forEach(slot -> cabinet.setItem(slot, new ItemStack(Items.APPLE, 64)));
		helper.assertValueEqual(signal(helper), 15, "signal of full cupboard");
		helper.succeed();
	}

	/** Also when two players look inside, and when one of them walks away without closing it. */
	@GameTest(maxTicks = 60)
	public void staysOpenWhileSomeoneLooks(GameTestHelper helper) {
		CabinetBlockEntity cabinet = place(helper, STORAGE.getFirst());
		ServerPlayer first = player(helper);
		ServerPlayer second = player(helper);
		helper.assertTrue(!isOpen(helper), "it should start closed");
		first.openMenu(cabinet);
		second.openMenu(cabinet);
		helper.assertTrue(first.containerMenu instanceof StorageMenu && isOpen(helper), "it should open");
		first.closeContainer();
		helper.assertTrue(isOpen(helper), "it should stay open for the second player");
		second.setPos(second.getX() + 100, second.getY(), second.getZ());
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(!isOpen(helper), "it should close when the player is gone");
			first.discard();
			second.discard();
			helper.succeed();
		});
	}

	/** Shift-clicks put things in and take them out, and every slot belongs to the right place. */
	@GameTest
	public void theMenuMovesItems(GameTestHelper helper) {
		for (Block block : Stream.concat(STORAGE.stream(), Stream.of(ModBlocks.FRIDGE)).toList()) {
			CabinetBlockEntity cabinet = place(helper, block);
			int size = cabinet.getContainerSize();
			ServerPlayer player = player(helper);
			player.getInventory().setItem(0, new ItemStack(Items.APPLE, 7));
			player.openMenu(cabinet);
			StorageMenu menu = (StorageMenu) player.containerMenu;
			helper.assertValueEqual(menu.slots.size(), size + 36, "slots");

			for (Slot slot : menu.slots) {
				boolean inside = slot.index < size;
				helper.assertTrue(slot.container == (inside ? cabinet : player.getInventory()), "slot " + slot.index + " belongs to the wrong container");
				helper.assertTrue(slot.x >= 0 && slot.x + 16 <= menu.getGrid().width() && slot.y + 16 <= menu.getGrid().height(menu.getGrid().rows()), "slot " + slot.index + " is outside");
				helper.assertTrue(inside == slot.y < menu.getGrid().inventoryTop(menu.getGrid().rows()), "slot " + slot.index + " is in the wrong part");
			}

			menu.quickMoveStack(player, size + 27);
			helper.assertValueEqual(cabinet.getItem(0).getCount(), 7, "apples moved in");
			menu.quickMoveStack(player, 0);
			helper.assertTrue(cabinet.isEmpty() && player.getInventory().countItem(Items.APPLE) == 7, "the apples should be back");
			player.closeContainer();
			player.discard();
		}

		helper.succeed();
	}

	private static CabinetBlockEntity place(GameTestHelper helper, Block block) {
		helper.setBlock(COUNTER, block);
		return helper.getBlockEntity(COUNTER, CabinetBlockEntity.class);
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atCenterOf(helper.absolutePos(COUNTER.above())));
		return player;
	}

	private static boolean isOpen(GameTestHelper helper) {
		return helper.getBlockState(COUNTER).getValue(CabinetBlock.OPEN);
	}

	private static int signal(GameTestHelper helper) {
		return helper.getBlockState(COUNTER).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(COUNTER), Direction.NORTH);
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
