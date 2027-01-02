package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.Dining;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.FurnitureWorkbenchMenu;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.Trim;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class FurnitureWorkbenchGameTests {
	private static final BlockPos BENCH = new BlockPos(2, 2, 2);
	private static final int RESULT = FurnitureWorkbenchMenu.RESULT;
	private static final int PIECES = FurnitureWorkbenchMenu.PIECE_BUTTONS;
	private static final int STYLES = FurnitureWorkbenchMenu.STYLE_BUTTONS;
	private static final int STONES = 13;

	/** Every piece in every wood, with exactly what it costs. */
	@GameTest
	public void makesEverything(GameTestHelper helper) {
		RecipeGameTests.craft(helper, ModBlocks.FURNITURE_WORKBENCH_ITEM, 1, List.of(),
				Items.IRON_INGOT, Items.STICK, Items.AIR, Items.OAK_PLANKS, Items.CHERRY_PLANKS, Items.AIR, Items.OAK_PLANKS, Items.OAK_PLANKS);
		ServerPlayer player = player(helper);
		Inventory inventory = player.getInventory();
		FurnitureWorkbenchMenu menu = menu(helper, player);
		int made = 0;

		for (int piece = 0; piece < Furniture.PIECES.size(); piece++) {
			boolean inEveryWood = Furniture.PIECES.get(piece).wooden();
			List<Furniture.Make> wooden = Furniture.PIECES.get(piece).makes();
			List<Furniture.Make> makes = Stream.concat(wooden.stream(), Furniture.PIECES.get(piece).stoneTops().stream()).toList();
			menu.clickMenuButton(player, PIECES + piece);

			for (int choice = 0; choice < makes.size(); choice++) {
				boolean stone = choice >= wooden.size();
				menu.clickMenuButton(player, stone ? (choice - wooden.size()) / STONES : inEveryWood ? choice : 0);
				menu.clickMenuButton(player, STYLES + (stone ? (choice - wooden.size()) % STONES + 1 : inEveryWood ? 0 : choice));
				Furniture.Make make = makes.get(choice);
				helper.assertTrue(stone == (make.top() != Countertop.WOOD) && Countertop.of(make.result()) == make.top(), "top of " + make);
				helper.assertValueEqual(Trim.of(make.result(), PendantLampBlock.TRIM), make.trim(), "trim of " + make);
				helper.assertTrue(menu.getMake() == make, "the chosen piece should be " + make);

				// The last of all choices, so ice instead of a snow block.
				for (int slot = 0; slot < make.costs().size(); slot++) {
					Furniture.Cost cost = make.costs().get(slot);
					menu.broadcastChanges();
					helper.assertTrue(result(menu).isEmpty(), make + " should not be free");
					inventory.setItem(slot * 10, new ItemStack(cost.items().getLast(), cost.count()));
				}

				menu.broadcastChanges();
				helper.assertTrue(result(menu).is(make.item().asItem()) && result(menu).getCount() == make.count(), make + " gives " + result(menu));
				menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
				helper.assertTrue(ItemStack.matches(menu.getCarried(), make.result()), "holds " + menu.getCarried());
				menu.setCarried(ItemStack.EMPTY);
				helper.assertTrue(inventory.isEmpty() && result(menu).isEmpty(), make + " should use everything up");
				made++;
			}
		}

		helper.assertValueEqual(made, 12 * 13 + 8 + 4 * 13 * 13 + 16 + 2 * 5 + 2 * 14 + 16 + 15 + 4 + 2 * 13 + 1, "pieces in all woods, counters with all stones, and all tableware");
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void takesFromTheInventory(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Inventory inventory = player.getInventory();
		Item birch = Items.BIRCH_PLANKS;
		inventory.setItem(3, new ItemStack(birch, 5));
		inventory.setItem(20, new ItemStack(birch, 12));
		FurnitureWorkbenchMenu menu = menu(helper, player);
		helper.assertTrue(menu.stillValid(player), "the menu should stay open");
		helper.assertValueEqual(menu.getWood(), 2, "starts with the wood in the inventory");
		helper.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 13) && !menu.clickMenuButton(player, PIECES + Furniture.PIECES.size())
				&& !menu.clickMenuButton(player, STYLES + 1), "buttons that don't exist");

		// 17 planks from two stacks make 5 tables, and 2 are left.
		menu.broadcastChanges();
		menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
		helper.assertValueEqual(inventory.countItem(Dining.ALL.get(2).table().asItem()), 5, "tables from one shift-click");
		helper.assertValueEqual(inventory.countItem(birch), 2, "planks left");
		helper.assertTrue(result(menu).isEmpty(), "too few planks are left for a table");
		menu.clickMenuButton(player, button("chair"));
		helper.assertTrue(result(menu).is(Dining.ALL.get(2).chair().asItem()), "a chair from the last planks, not " + result(menu));
		// Gone in the meantime, for example thrown away.
		inventory.clearContent();
		menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
		helper.assertTrue(menu.getCarried().isEmpty(), "nothing without planks, not " + menu.getCarried());

		// Four counters with room for only two: the others are thrown out and not lost.
		Item counter = Counters.ALL.getFirst().plain().asItem();
		menu.clickMenuButton(player, 0);
		menu.clickMenuButton(player, button("counter"));

		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
		}

		inventory.setItem(0, new ItemStack(Items.OAK_PLANKS, 64));
		inventory.setItem(1, new ItemStack(Items.STRIPPED_OAK_LOG, 3));
		inventory.setItem(2, new ItemStack(counter, 62));
		menu.broadcastChanges();
		menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
		helper.assertValueEqual(inventory.countItem(counter), 64, "counters that fit");
		helper.assertValueEqual(inventory.countItem(Items.OAK_PLANKS), 60, "planks left");
		helper.assertItemEntityCountIs(counter, BENCH, 4, 2);

		helper.setBlock(BENCH, Blocks.AIR);
		helper.assertTrue(!menu.stillValid(player), "the menu should close with the block gone");
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void isFreeInCreativeMode(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setGameMode(GameType.CREATIVE);
		Inventory inventory = player.getInventory();
		FurnitureWorkbenchMenu menu = menu(helper, player);
		menu.clickMenuButton(player, button("counter_with_drawers"));
		menu.clickMenuButton(player, STYLES + Countertop.GRANITE.ordinal());
		menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
		Item drawers = Counters.ALL.getFirst().drawers().asItem();
		helper.assertValueEqual(inventory.countItem(drawers), 1, "drawers from one shift-click, and not a full inventory");
		inventory.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
		menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
		helper.assertTrue(Countertop.of(menu.getCarried()) == Countertop.GRANITE && inventory.countItem(Items.OAK_PLANKS) == 4, "nothing should be used up");
		menu.setCarried(ItemStack.EMPTY);
		player.discard();
		helper.succeed();
	}

	private static int button(String piece) {
		return PIECES + Furniture.PIECES.indexOf(Furniture.PIECES.stream().filter(other -> other.name().equals(piece)).findFirst().orElseThrow());
	}

	private static ServerPlayer player(GameTestHelper helper) {
		helper.setBlock(BENCH, ModBlocks.FURNITURE_WORKBENCH);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(BENCH.above())));
		return player;
	}

	private static FurnitureWorkbenchMenu menu(GameTestHelper helper, ServerPlayer player) {
		return (FurnitureWorkbenchMenu) helper.getBlockState(BENCH).getMenuProvider(helper.getLevel(), helper.absolutePos(BENCH))
				.createMenu(1, player.getInventory(), player);
	}

	private static ItemStack result(FurnitureWorkbenchMenu menu) {
		return menu.slots.get(RESULT).getItem();
	}
}
