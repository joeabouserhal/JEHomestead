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

/** Photographs counters with stone tops, around bends and in the menus. */
public class CountertopScreenshotTest implements FabricClientGameTest {
	private static final String[] KINDS = {"counter", "counter_with_drawers", "counter_with_doors"};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:spruce_planks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			tops(context, world);
			bends(context, world);
			islands(context, world);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			workbench(context, world);
			screens(context, world);
		}
	}

	private static void tops(ClientGameTestContext context, TestSingleplayerContext world) {
		for (Countertop top : Countertop.values()) {
			int i = top.ordinal();
			set(world, i % 7 - 3, i / 7 * -2, Counters.ALL.get(i % 13).wood().name() + "_" + KINDS[i % 3], "south", top);
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.4 3.4 180 42", "stone_tops");
		clear(world);
	}

	/** Rows of three around an inward and an outward corner. */
	private static void bends(ClientGameTestContext context, TestSingleplayerContext world) {
		for (Countertop top : List.of(Countertop.BRICKS, Countertop.SMOOTH_STONE, Countertop.POLISHED_GRANITE, Countertop.POLISHED_DIORITE,
				Countertop.POLISHED_ANDESITE, Countertop.POLISHED_DEEPSLATE)) {
			for (int i = 0; i < 4; i++) {
				set(world, -5 + i, -3, "oak_" + KINDS[i % 3], "south", top);
				set(world, 1 + i, -3, "dark_oak_" + KINDS[i % 3], "north", top);

				if (i > 0) {
					set(world, -5, -3 + i, "oak_" + KINDS[i % 3], "east", top);
					set(world, 1, -3 + i, "dark_oak_" + KINDS[i % 3], "west", top);
				}
			}

			PlateScreenshotTest.view(context, world, "-2.2 -56.9 1.0 145 42", "stone_bend_in_" + top.getSerializedName());
			PlateScreenshotTest.view(context, world, "-0.8 -57.2 -4.8 -45 38", "stone_bend_out_" + top.getSerializedName());
			clear(world);
		}
	}

	/** Back to back with other woods, a cross with four inner corners, a ring, and two stones that don't join. */
	private static void islands(ClientGameTestContext context, TestSingleplayerContext world) {
		for (int x = 0; x < 3; x++) {
			set(world, x - 6, -1, "oak_counter_with_doors", "south", Countertop.POLISHED_ANDESITE);
			set(world, x - 6, -2, "dark_oak_counter_with_drawers", "north", Countertop.POLISHED_ANDESITE);
			set(world, x - 1, -2, "birch_counter", "south", Countertop.POLISHED_GRANITE);
			set(world, 0, x - 3, "birch_counter", "south", Countertop.POLISHED_GRANITE);

			for (int z = 0; z < 3; z++) {
				if (x != 1 || z != 1) {
					set(world, x + 4, z - 3, "spruce_counter", "south", Countertop.SMOOTH_STONE);
				}
			}
		}

		set(world, -2, 1, "oak_counter", "south", Countertop.POLISHED_DIORITE);
		set(world, -1, 1, "oak_counter", "south", Countertop.POLISHED_DIORITE);
		set(world, 0, 1, "oak_counter", "south", Countertop.POLISHED_DEEPSLATE);
		set(world, 1, 1, "oak_counter", "south", Countertop.POLISHED_DEEPSLATE);
		set(world, 2, 1, "oak_counter", "south", Countertop.WOOD);
		PlateScreenshotTest.view(context, world, "0.5 -54.6 5.0 180 50", "stone_islands");
		PlateScreenshotTest.view(context, world, "0.5 -56.4 0.4 180 70", "stone_cross");
		// Breaking one changes the others.
		world.getServer().runCommand("setblock 0 -59 -2 minecraft:air");
		world.getServer().runCommand("setblock 4 -59 -3 minecraft:air");
		PlateScreenshotTest.view(context, world, "0.5 -54.6 5.0 180 50", "stone_islands_broken");
		clear(world);
	}

	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -4 4 -56 -4 minecraft:white_terracotta");
		server.runCommand("fill -4 -59 -4 -4 -56 2 minecraft:white_terracotta");
		List<String> row = List.of("counter_with_doors", "counter_with_drawers", "counter_with_doors", "counter", "counter_with_drawers");

		for (int i = 0; i < 5; i++) {
			set(world, -3 + i, -3, "spruce_" + row.get(i), "south", Countertop.POLISHED_DIORITE);
		}

		set(world, -3, -2, "spruce_counter_with_doors", "east", Countertop.POLISHED_DIORITE);
		set(world, -3, -1, "spruce_counter_with_drawers", "east", Countertop.POLISHED_DIORITE);
		FurnitureScreenshotTest.fridge(world, 2, -59, -3, "south", false);
		server.runCommand("setblock -1 -58 -3 jehomestead:blender[facing=south]");
		server.runCommand("setblock 1 -58 -3 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		server.runCommand("setblock -3 -58 -1 jehomestead:cutting_board[facing=east]");
		PlateScreenshotTest.view(context, world, "1.6 -57.1 1.4 148 28", "stone_kitchen");
		clear(world);
	}

	/** Chooses granite and bricks, makes drawers with them, and puts one down. */
	private static void workbench(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("tp @p 0.5 -59 1.9 180 45");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:oak_planks 24");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:chest 3");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:granite 1");
		server.runCommand("item replace entity @p hotbar.3 with minecraft:bricks 7");
		server.runCommand("item replace entity @p hotbar.7 with jehomestead:oak_counter[block_state={top:\"polished_deepslate\"}]");
		server.runCommand("item replace entity @p hotbar.8 with minecraft:oak_trapdoor 1");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		DiningScreenshotTest.shoot(context, 5, -20, "stone_menu_table");
		top(context, Countertop.GRANITE);
		DiningScreenshotTest.click(context, -15, 4 + 27 + 13);
		piece(context, 0);
		DiningScreenshotTest.shoot(context, 5, -20, "stone_menu_wood");
		top(context, Countertop.GRANITE);
		DiningScreenshotTest.shoot(context, 5, -20, "stone_menu_granite");
		piece(context, 2);
		DiningScreenshotTest.shoot(context, 148, 92, "stone_menu_doors");
		piece(context, 1);
		top(context, Countertop.BRICKS);
		DiningScreenshotTest.quickMove(context, 0);
		DiningScreenshotTest.shoot(context, 8 + 7 * 18 + 8, 212 + 8, "stone_menu_tooltip");
		context.setScreen(() -> null);
		context.waitTicks(5);
		server.runOnServer(minecraft -> {
			var inventory = minecraft.getPlayerList().getPlayers().getFirst().getInventory();
			int made = inventory.getNonEquipmentItems().stream().filter(stack -> stack.is(Counters.ALL.getFirst().drawers().asItem())
					&& Countertop.of(stack) == Countertop.BRICKS).mapToInt(stack -> stack.getCount()).sum();
			GuidebookScreenshots.check(made == 3, "Expected three drawers with bricks, got " + made);
		});
		context.takeScreenshot("stone_hotbar");
		server.runCommand("setblock 0 -59 0 minecraft:air");
	}

	private static void piece(ClientGameTestContext context, int piece) {
		DiningScreenshotTest.click(context, 8 + piece * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
	}

	private static void top(ClientGameTestContext context, Countertop top) {
		DiningScreenshotTest.click(context, 8 + top.ordinal() % 8 * 16 + 8, FurnitureWorkbenchScreen.STYLES_Y + top.ordinal() / 8 * 18 + 9);
	}

	private static void screens(ClientGameTestContext context, TestSingleplayerContext world) {
		for (Countertop top : Countertop.values()) {
			set(world, 0, 0, "oak_" + KINDS[1 + top.ordinal() % 2], "south", top);
			world.getServer().runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst()
					.openMenu((CabinetBlockEntity) minecraft.overworld().getBlockEntity(new BlockPos(0, -59, 0))));
			context.waitForScreen(StorageScreen.class);
			context.waitTicks(3);
			context.takeScreenshot("stone_screen_" + top.getSerializedName());
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(2);
		}
	}

	private static void set(TestSingleplayerContext world, int x, int z, String block, String facing, Countertop top) {
		world.getServer().runCommand("setblock " + x + " -59 " + z + " jehomestead:" + block + "[facing=" + facing + ",top=" + top.getSerializedName() + "]");
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
		world.getServer().runCommand("kill @e[type=item]");
	}
}
