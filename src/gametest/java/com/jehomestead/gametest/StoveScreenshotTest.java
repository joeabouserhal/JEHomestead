package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.Countertop;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;
import com.jehomestead.client.screen.StoveScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;

/** Photographs stoves in a row of counters, cold and burning, with food in the pans, and uses one with real clicks. */
@SuppressWarnings("UnstableApiUsage")
public class StoveScreenshotTest implements FabricClientGameTest {
	private static final List<String> FOODS = List.of("minecraft:beef", "minecraft:chicken", "jehomestead:raw_bacon", "minecraft:egg");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:spruce_planks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			kitchen(context, world);
			directions(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			menu(context, world);
			workbench(context, world);
		}
	}

	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -4 4 -55 -4 minecraft:white_terracotta");

		for (Countertop top : List.of(Countertop.WOOD, Countertop.POLISHED_ANDESITE)) {
			String state = "[facing=south,top=" + top.getSerializedName() + "]";
			server.runCommand("setblock -2 -59 -3 jehomestead:oak_counter_with_drawers" + state);
			server.runCommand("setblock 0 -59 -3 jehomestead:oak_counter_with_doors" + state);
			server.runCommand("setblock 1 -59 -3 jehomestead:oak_sink" + state);
			stove(world, -1, -3, "south", false);
			FurnitureScreenshotTest.fridge(world, 2, -59, -3, "south", false);
			PlateScreenshotTest.view(context, world, "0.5 -57.9 0.4 180 20", "stove_cold_" + top.getSerializedName());
			stove(world, -1, -3, "south", true);
			PlateScreenshotTest.view(context, world, "0.5 -57.9 0.4 180 20", "stove_burning_" + top.getSerializedName());
		}

		PlateScreenshotTest.view(context, world, "-0.5 -58.3 -1.0 180 48", "stove_pans");
		PlateScreenshotTest.view(context, world, "-0.5 -59.7 -0.9 180 16", "stove_front");
		// Flat foods lie in the pans too, and nothing sticks through what stands on a stove.
		List<String> flat = List.of("minecraft:cactus", "minecraft:kelp", "jehomestead:bread_slice", "jehomestead:corn_seeds");

		for (int burner = 0; burner < 4; burner++) {
			server.runCommand("item replace block -1 -59 -3 container." + burner + " with " + flat.get(burner));
		}

		PlateScreenshotTest.view(context, world, "-0.5 -58.3 -1.0 180 48", "stove_pans_flat");
		server.runCommand("setblock -1 -58 -3 jehomestead:cutting_board[facing=south]");
		PlateScreenshotTest.view(context, world, "-0.5 -58.3 -1.0 180 48", "stove_covered");
		clear(world);
	}

	/** The first food lies at the back left, whichever way the stove faces. */
	private static void directions(ClientGameTestContext context, TestSingleplayerContext world) {
		stove(world, 0, 1, "south", true);
		stove(world, 1, 0, "east", true);
		stove(world, 0, -1, "north", true);
		stove(world, -1, 0, "west", true);
		PlateScreenshotTest.view(context, world, "0.5 -57.0 0.52 180 90", "stove_directions");
		world.getServer().runCommand("time set midnight");
		PlateScreenshotTest.view(context, world, "2.8 -58.2 3.0 137 32", "stove_night");
		world.getServer().runCommand("time set noon");
		clear(world);
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:stove[facing=south]");
		List<String> items = List.of("minecraft:beef 16", "minecraft:chicken 8", "jehomestead:raw_bacon 12", "minecraft:egg 5", "minecraft:coal 6", "jehomestead:stove");

		for (int i = 0; i < items.size(); i++) {
			server.runCommand("item replace entity @p hotbar." + i + " with " + items.get(i));
		}

		server.runCommand("tp @p 0.5 -59 2.0 180 45");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(StoveScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("stove_menu_empty");
		int hotbar = StoveBlockEntity.SLOTS + 27;
		DiningScreenshotTest.quickMove(context, hotbar);
		DiningScreenshotTest.shoot(context, 16 + 8, 60 + 8 + 25, "stove_menu_no_fuel");

		for (int i = 1; i < 5; i++) {
			DiningScreenshotTest.quickMove(context, hotbar + i);
		}

		context.waitTicks(330);
		server.runCommand("item replace block 0 -59 0 container.7 with minecraft:apple");
		context.waitTicks(5);
		KitchenScreenshotTest.point(context, StoveScreen.ARROWS_X + 5, StoveScreen.ARROWS_Y + 4 - 10);
		context.waitTicks(3);
		context.takeScreenshot("stove_menu_cooking");
		DiningScreenshotTest.quickMove(context, StoveBlockEntity.RESULTS);
		boolean taken = context.computeOnClient(minecraft -> minecraft.player.getInventory().countItem(Items.COOKED_BEEF) == 1);
		GuidebookScreenshots.check(taken, "one cooked beef should have been taken");
		context.setScreen(() -> null);
		context.waitTicks(30);
		context.takeScreenshot("stove_in_use");
	}

	private static void workbench(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:iron_ingot 8");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:smoker");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		DiningScreenshotTest.click(context, -15, 4 + 27 + 13);
		DiningScreenshotTest.shoot(context, 5, -20, "stove_workbench_counter");
		DiningScreenshotTest.click(context, 8 + 4 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "stove_workbench");
		context.setScreen(() -> null);
	}

	private static void stove(TestSingleplayerContext world, int x, int z, String facing, boolean burning) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock " + x + " -59 " + z + " jehomestead:stove[facing=" + facing + "]");

		for (int burner = 0; burner < FOODS.size() && burning; burner++) {
			server.runCommand("item replace block " + x + " -59 " + z + " container." + burner + " with " + FOODS.get(burner) + " 16");
		}

		if (burning) {
			server.runCommand("item replace block " + x + " -59 " + z + " container.4 with minecraft:coal 4");
		}
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}
}
