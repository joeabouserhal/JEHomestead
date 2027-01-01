package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.CabinetBlockEntity;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;
import com.jehomestead.client.screen.StorageScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;

/** Photographs sinks with every top and in bends, wall cabinets in corners, a kitchen with both, and their tab on the workbench. */
@SuppressWarnings("UnstableApiUsage")
public class SinkScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:spruce_planks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			sinks(context, world);
			cabinets(context, world);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			water(context, world);
			menus(context, world);
		}
	}

	private static void sinks(ClientGameTestContext context, TestSingleplayerContext world) {
		for (Countertop top : Countertop.values()) {
			int i = top.ordinal();
			sink(world, i % 7 - 3, i / 7 * -2, Counters.ALL.get(i % 13).wood().name() + "_sink", "south", top);
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.4 3.4 180 42", "sink_tops");
		clear(world);

		// In a row, facing each way, and in both kinds of bends, with and without a border.
		for (int row = 0; row < 3; row++) {
			Countertop top = List.of(Countertop.WOOD, Countertop.POLISHED_ANDESITE, Countertop.BRICKS).get(row);
			int x = row * 5 - 7;
			sink(world, x, 0, "oak_counter", "south", top);
			sink(world, x + 1, 0, "oak_sink", "south", top);
			sink(world, x + 2, 0, "oak_counter_with_doors", "south", top);
			sink(world, x, -4, "oak_sink", "south", top);
			sink(world, x + 1, -4, "oak_counter", "south", top);
			sink(world, x, -3, "oak_counter", "east", top);
			sink(world, x + 3, -4, "oak_sink", "north", top);
			sink(world, x + 3, -3, "oak_counter", "east", top);
			sink(world, x + 2, -4, "oak_counter", "north", top);
		}

		for (int row = 0; row < 3; row++) {
			int x = row * 5 - 7;
			PlateScreenshotTest.view(context, world, (x + 1.5) + " -57.6 2.6 180 38", "sink_row_" + row);
			PlateScreenshotTest.view(context, world, (x + 2.0) + " -56.6 -1.2 180 50", "sink_bends_" + row);
		}

		clear(world);
	}

	/** All woods, then a corner of a room and a corner of a pillar, closed and open. */
	private static void cabinets(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -2 4 -56 -2 minecraft:white_terracotta");

		for (int i = 0; i < 13; i++) {
			set(world, i % 7 - 3, -57 - i / 7, -1, Counters.ALL.get(i).wood().name() + "_wall_cabinet", "south", i % 3 == 2);
		}

		PlateScreenshotTest.view(context, world, "0.5 -58.6 3.0 180 3", "cabinet_woods");
		clear(world);

		for (boolean open : new boolean[] {false, true}) {
			String suffix = open ? "_open" : "";
			server.runCommand("fill -4 -59 -4 3 -56 -4 minecraft:white_terracotta");
			server.runCommand("fill -4 -59 -4 -4 -56 2 minecraft:white_terracotta");
			server.runCommand("fill 3 -59 -4 3 -56 2 minecraft:white_terracotta");

			for (int i = 0; i < 6; i++) {
				set(world, -3 + i, -58, -3, "oak_wall_cabinet", "south", open);
			}

			for (int z = -2; z < 0; z++) {
				set(world, -3, -58, z, "oak_wall_cabinet", "east", open);
				set(world, 2, -58, z, "oak_wall_cabinet", "west", open);
			}

			PlateScreenshotTest.view(context, world, "0.6 -58.4 0.6 132 14", "cabinet_corner" + suffix);
			PlateScreenshotTest.view(context, world, "-0.6 -58.4 0.6 -132 14", "cabinet_corner_right" + suffix);
			PlateScreenshotTest.view(context, world, "-0.4 -55.9 -0.2 140 42", "cabinet_corner_above" + suffix);
			PlateScreenshotTest.view(context, world, "-0.8 -60.3 -0.4 140 -38", "cabinet_corner_below" + suffix);
			clear(world);
			server.runCommand("fill -1 -59 -1 1 -56 1 minecraft:white_terracotta");

			for (int i = -2; i <= 2; i++) {
				set(world, i, -58, 2, "spruce_wall_cabinet", "south", open);
				set(world, i, -58, -2, "spruce_wall_cabinet", "north", open);
			}

			for (int z = -1; z <= 1; z++) {
				set(world, 2, -58, z, "spruce_wall_cabinet", "east", open);
				set(world, -2, -58, z, "spruce_wall_cabinet", "west", open);
			}

			PlateScreenshotTest.view(context, world, "4.6 -58.0 4.6 135 22", "cabinet_pillar" + suffix);
			clear(world);
		}
	}

	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -4 4 -55 -4 minecraft:white_terracotta");
		server.runCommand("fill -4 -59 -4 -4 -55 2 minecraft:white_terracotta");
		List<String> row = List.of("counter", "counter_with_drawers", "sink", "counter_with_doors", "counter_with_drawers");

		for (int i = 0; i < 5; i++) {
			sink(world, -3 + i, -3, "spruce_" + row.get(i), "south", Countertop.POLISHED_DIORITE);

			if (i != 2) {
				set(world, -3 + i, -57, -3, "spruce_wall_cabinet", "south", false);
			}
		}

		server.runCommand("setblock -1 -57 -4 jehomestead:lattice_window[east=true,west=true]");
		sink(world, -3, -2, "spruce_counter_with_doors", "east", Countertop.POLISHED_DIORITE);
		sink(world, -3, -1, "spruce_counter_with_drawers", "east", Countertop.POLISHED_DIORITE);
		set(world, -3, -57, -2, "spruce_wall_cabinet", "east", false);
		set(world, -3, -57, -1, "spruce_wall_cabinet", "east", false);
		FurnitureScreenshotTest.fridge(world, 2, -59, -3, "south", false);
		server.runCommand("setblock 0 -58 -3 jehomestead:blender[facing=south]");
		server.runCommand("setblock 1 -58 -3 jehomestead:blue_rimmed_plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		server.runCommand("setblock -3 -58 -1 jehomestead:cutting_board[facing=east]");
		PlateScreenshotTest.view(context, world, "1.9 -57.7 1.6 146 17", "sink_kitchen");
		PlateScreenshotTest.view(context, world, "-0.2 -57.6 -0.9 160 38", "sink_kitchen_close");
		clear(world);
	}

	/** Real clicks with a bucket. */
	private static void water(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		sink(world, 0, 0, "oak_sink", "south", Countertop.WOOD);
		server.runCommand("tp @p 0.5 -59 2.0 180 50");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:bucket");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(2);
		context.takeScreenshot("sink_splash");
		context.waitTicks(6);
		GuidebookScreenshots.check(context.computeOnClient(minecraft -> minecraft.player.getMainHandItem().is(Items.WATER_BUCKET)), "the bucket should be full");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
		GuidebookScreenshots.check(context.computeOnClient(minecraft -> minecraft.player.getMainHandItem().is(Items.BUCKET)), "the bucket should be empty");
	}

	private static void menus(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		List<String> items = List.of("minecraft:oak_planks 24", "minecraft:chest 3", "minecraft:oak_trapdoor 2", "minecraft:iron_ingot 5", "minecraft:granite 2",
				"jehomestead:oak_sink", "jehomestead:warped_sink[block_state={top:\"polished_andesite\"}]", "jehomestead:cherry_sink[block_state={top:\"bricks\"}]", "jehomestead:birch_wall_cabinet");

		for (int i = 0; i < items.size(); i++) {
			server.runCommand("item replace entity @p hotbar." + i + " with " + items.get(i));
		}

		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		DiningScreenshotTest.shoot(context, 5, -20, "sink_menu_dining");
		DiningScreenshotTest.click(context, -15, 4 + 27 + 13);
		DiningScreenshotTest.click(context, 8 + 3 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "sink_menu_sink");
		DiningScreenshotTest.click(context, -15, 4 + 2 * 27 + 13);
		DiningScreenshotTest.shoot(context, 5, -20, "sink_menu_cabinet");
		DiningScreenshotTest.click(context, -15, 4 + 27 + 13);
		DiningScreenshotTest.click(context, 8 + 6 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "sink_menu_freezer");
		context.setScreen(() -> null);
		context.waitTicks(5);

		for (String wood : List.of("oak", "cherry", "dark_oak")) {
			set(world, 0, -59, 0, wood + "_wall_cabinet", "south", false);
			server.runCommand("item replace block 0 -59 0 container.12 with minecraft:bread 5");
			server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst()
					.openMenu((CabinetBlockEntity) minecraft.overworld().getBlockEntity(new BlockPos(0, -59, 0))));
			context.waitForScreen(StorageScreen.class);
			context.waitTicks(3);
			context.takeScreenshot("cabinet_screen_" + wood);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(2);
		}

		FurnitureScreenshotTest.creativeMenus(context, world);
	}

	private static void sink(TestSingleplayerContext world, int x, int z, String block, String facing, Countertop top) {
		world.getServer().runCommand("setblock " + x + " -59 " + z + " jehomestead:" + block + "[facing=" + facing + ",top=" + top.getSerializedName() + "]");
	}

	private static void set(TestSingleplayerContext world, int x, int y, int z, String block, String facing, boolean open) {
		FurnitureScreenshotTest.set(world, x, y, z, block, facing, open);
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}
}
