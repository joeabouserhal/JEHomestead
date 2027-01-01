package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.FurnitureWorkbenchMenu;
import com.jehomestead.block.Tableware;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Photographs plates, trays and the cutting board, empty and with food, and their tab on the workbench. */
@SuppressWarnings("UnstableApiUsage")
public class TablewareScreenshotTest implements FabricClientGameTest {
	private static final List<String> FOODS = List.of("jehomestead:salmon_roll", "jehomestead:salmon_nigiri", "jehomestead:garden_roll", "minecraft:cooked_beef",
			"jehomestead:fried_egg", "minecraft:cookie", "jehomestead:egg_on_toast", "minecraft:cooked_salmon");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("fill -6 -60 -6 6 -60 5 minecraft:dark_oak_planks");
			menu(context, world);
			GuidebookScreenshots.furniture(context, world);
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);

			grid(server, Tableware.RIMMED, 6);
			PlateScreenshotTest.view(context, world, "0.0 -56.6 2.4 180 57", "tableware_rimmed");
			grid(server, Tableware.GLAZED, 6);
			PlateScreenshotTest.view(context, world, "0.0 -56.6 2.4 180 57", "tableware_glazed");
			grid(server, Tableware.WOODEN.stream().map(Tableware.Wooden::plate).toList(), 5);
			PlateScreenshotTest.view(context, world, "-0.5 -56.9 2.0 180 57", "tableware_wooden");
			grid(server, Tableware.WOODEN.stream().map(Tableware.Wooden::tray).toList(), 5);
			PlateScreenshotTest.view(context, world, "-0.5 -56.9 2.0 180 57", "tableware_trays");

			clear(server);
			List<String> close = List.of("plate", "red_rimmed_plate", "cyan_plate", "square_deepslate_plate", "square_terracotta_plate", "oak_plate");

			for (int i = 0; i < close.size(); i++) {
				put(server, i % 3 - 1, i / 3, close.get(i), "", null);
			}

			PlateScreenshotTest.view(context, world, "0.5 -58.6 3.0 180 45", "tableware_close");

			for (int i = 0; i < close.size(); i++) {
				put(server, i % 3 - 1, i / 3, close.get(i), "", FOODS.get(i));
			}

			PlateScreenshotTest.view(context, world, "0.5 -58.6 3.0 180 45", "tableware_close_food");

			// A long tray, a single one, one seen from its end, and the cutting board.
			clear(server);
			put(server, -1, 0, "spruce_tray", "[facing=north,right=true]", FOODS.get(0));
			put(server, 0, 0, "spruce_tray", "[facing=north,left=true,right=true]", FOODS.get(1));
			put(server, 1, 0, "spruce_tray", "[facing=north,left=true]", FOODS.get(2));
			put(server, -1, 1, "bamboo_tray", "[facing=north]", FOODS.get(7));
			put(server, 1, 1, "cherry_tray", "[facing=east]", null);
			PlateScreenshotTest.view(context, world, "0.5 -58.6 3.2 180 42", "trays_joined");
			PlateScreenshotTest.view(context, world, "2.6 -59.9 2.8 145 12", "trays_side");

			clear(server);
			put(server, 0, 0, "cutting_board", "[facing=north]", null);
			put(server, 1, 0, "cutting_board", "[facing=north]", "minecraft:beef");
			put(server, -1, 0, "cutting_board", "[facing=east]", null);
			PlateScreenshotTest.view(context, world, "0.5 -59.0 1.9 180 52", "cutting_boards");

			table(context, world);
		}
	}

	/** A laid table with a counter behind it. */
	private static void table(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		clear(server);

		for (int x = -2; x <= 2; x++) {
			for (int z = 0; z <= 1; z++) {
				server.runCommand("setblock " + x + " -59 " + z + " jehomestead:oak_table[north=" + (z == 1) + ",south=" + (z == 0) + ",west=" + (x > -2) + ",east=" + (x < 2) + "]");
			}
		}

		List<String> set = List.of("blue_rimmed_plate", "blue_rimmed_plate", "square_deepslate_plate", "green_plate", "birch_plate");

		for (int i = 0; i < set.size(); i++) {
			server.runCommand("setblock " + (i - 2) + " -58 1 jehomestead:" + set.get(i) + food(FOODS.get(i + 3)));
		}

		for (int i = 0; i < 3; i++) {
			server.runCommand("setblock " + (i - 1) + " -58 0 jehomestead:dark_oak_tray[left=" + (i > 0) + ",right=" + (i < 2) + "]" + food(FOODS.get(i)));
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.6 4.0 180 38", "tableware_table");
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("gamemode survival @p");
		server.runCommand("tp @p 0.5 -59 1.9 180 45");
		List<String> items = List.of("minecraft:brick 9", "minecraft:red_dye", "minecraft:bone_meal", "minecraft:oak_planks 4", "jehomestead:red_rimmed_plate", "jehomestead:yellow_plate",
				"jehomestead:square_deepslate_plate", "jehomestead:oak_tray", "jehomestead:cutting_board");

		for (int slot = 0; slot < items.size(); slot++) {
			server.runCommand("item replace entity @p hotbar." + slot + " with " + items.get(slot));
		}

		context.waitTicks(20);
		context.takeScreenshot("tableware_hotbar");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		DiningScreenshotTest.shoot(context, 5, -20, "tableware_menu_furniture");
		// The second tab, then red, then every other piece.
		DiningScreenshotTest.click(context, -15, 4 + 4 * 27 + 13);
		DiningScreenshotTest.shoot(context, 5, -20, "tableware_menu_plate");
		DiningScreenshotTest.click(context, 8 + 5 * 16 + 8, FurnitureWorkbenchScreen.STYLES_Y + 18 + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "tableware_menu_red");
		DiningScreenshotTest.quickMove(context, FurnitureWorkbenchMenu.RESULT);

		for (int piece = 1; piece < 5; piece++) {
			DiningScreenshotTest.click(context, 8 + piece * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
			DiningScreenshotTest.shoot(context, 5, -20, "tableware_menu_" + piece);
		}

		DiningScreenshotTest.shoot(context, -15, 4 + 13, "tableware_menu_tab");
		context.setScreen(() -> null);
		context.waitTicks(5);
		server.runOnServer(minecraft -> {
			int plates = minecraft.getPlayerList().getPlayers().getFirst().getInventory().countItem(Tableware.RIMMED.get(13).asItem());
			GuidebookScreenshots.check(plates == 3, "Expected two more plates with a red rim, got " + plates);
		});
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 minecraft:air");
	}

	private static void grid(TestServerContext server, List<Block> blocks, int columns) {
		clear(server);

		for (int i = 0; i < blocks.size(); i++) {
			put(server, i % columns - 3, i / columns - 2, BuiltInRegistries.BLOCK.getKey(blocks.get(i)).getPath(), "", null);
		}
	}

	private static void put(TestServerContext server, int x, int z, String block, String state, String food) {
		server.runCommand("setblock " + x + " -59 " + z + " jehomestead:" + block + state + (food == null ? "" : food(food)));
	}

	private static String food(String food) {
		return "{food:{id:\"" + food + "\",count:1}}";
	}

	private static void clear(TestServerContext server) {
		server.runCommand("fill -6 -58 -6 6 -57 5 minecraft:air");
		server.runCommand("fill -6 -59 -6 6 -59 5 minecraft:air");
	}
}
