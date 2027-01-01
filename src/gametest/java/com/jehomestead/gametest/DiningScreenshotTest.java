package com.jehomestead.gametest;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import com.jehomestead.block.Cushion;
import com.jehomestead.block.Dining;
import com.jehomestead.block.FurnitureWorkbenchMenu;
import com.jehomestead.block.SeatEntity;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

import net.minecraft.client.CameraType;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.ContainerInput;

/** Pictures of tables, chairs and the furniture workbench, which are used with real clicks. */
public class DiningScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:stone_bricks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			tables(context, world);
			chairs(context, world);
			water(context, world);
			room(context, world);
			bench(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			sit(context, world);
			menu(context, world);
			FurnitureScreenshotTest.creativeMenus(context, world);
			GuidebookScreenshots.furniture(context, world);
			world.getServer().runCommand("gamemode survival @p");
			world.getServer().runCommand("clear @p");
			world.getServer().runCommand("setblock 0 -59 0 jehomestead:oak_chair[facing=south]");
			sitDown(context, world);
		}

		// Still on the chair after leaving the world, and not in the floor.
		try (TestSingleplayerContext world = save.open()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(20);
			checkSitting(context);
			context.takeScreenshot("sitting_after_rejoining");
			standUp(context);
		}
	}

	/** In a pool, from above and from inside. */
	private static void water(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		clear(world);
		server.runCommand("fill -4 -59 -4 4 -59 1 minecraft:stone_bricks");
		server.runCommand("fill -3 -59 -3 3 -59 0 minecraft:water");
		server.runCommand("fill -1 -59 -2 0 -59 -1 jehomestead:oak_table[waterlogged=true]");
		server.runCommand("setblock 1 -59 -1 jehomestead:oak_chair[facing=west,cushion=red,waterlogged=true]");
		server.runCommand("setblock -1 -59 0 jehomestead:oak_chair[facing=north,left=true,waterlogged=true]");
		server.runCommand("setblock 0 -59 0 jehomestead:oak_chair[facing=north,right=true,waterlogged=true]");
		// Without water, as those in older worlds.
		server.runCommand("setblock 2 -59 -3 jehomestead:oak_chair[facing=south]");
		context.waitTicks(20);
		PlateScreenshotTest.view(context, world, "0.5 -56.6 3.6 180 36", "furniture_in_water");
		clear(world);
		server.runCommand("fill -4 -59 -4 4 -59 1 minecraft:air");
	}

	private static void tables(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock -5 -59 0 jehomestead:oak_table");
		server.runCommand("fill -3 -59 0 -2 -59 0 jehomestead:oak_table");
		server.runCommand("fill 0 -59 -1 1 -59 0 jehomestead:oak_table");
		server.runCommand("fill 3 -59 -2 3 -59 0 jehomestead:oak_table");
		server.runCommand("fill 4 -59 -2 5 -59 -2 jehomestead:oak_table");
		PlateScreenshotTest.view(context, world, "0.5 -57.2 4.2 180 30", "tables");
		PlateScreenshotTest.view(context, world, "4.9 -57.6 1.0 160 42", "table_bend");
		PlateScreenshotTest.view(context, world, "5.8 -59.9 0.6 140 -8", "table_below");
		clear(world);

		for (int i = 0; i < 13; i++) {
			String wood = Dining.ALL.get(i).counter().wood().name();
			server.runCommand("setblock " + (i - 6) + " -59 " + (i % 2 * -2) + " jehomestead:" + wood + "_table");
			server.runCommand("setblock " + (i - 6) + " -59 " + (i % 2 * -2 + 1) + " jehomestead:" + wood + "_chair[facing=north,cushion=" + Cushion.values()[i + 1].getSerializedName() + "]");
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.0 5.0 180 38", "dining_woods");
		clear(world);
	}

	private static void chairs(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		List<String> facings = List.of("south", "west", "north", "east");

		for (int i = 0; i < 4; i++) {
			server.runCommand("setblock " + (i * 2 - 3) + " -59 0 jehomestead:oak_chair[facing=" + facings.get(i) + "]");
			server.runCommand("setblock " + (i * 2 - 3) + " -59 -2 jehomestead:spruce_chair[cushion=red,facing=" + facings.get(i) + "]");
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.4 3.0 180 32", "chairs");
		clear(world);
		server.runCommand("setblock -4 -59 0 jehomestead:oak_chair[facing=south,left=true]");
		server.runCommand("setblock -3 -59 0 jehomestead:oak_chair[facing=south,right=true]");

		for (int i = 0; i < 4; i++) {
			// Someone who sits there and looks south has the east on the left.
			server.runCommand("setblock " + (i - 1) + " -59 0 jehomestead:oak_chair[facing=south,right=" + (i > 0) + ",left=" + (i < 3) + ",cushion="
					+ List.of("blue", "blue", "yellow", "none").get(i) + "]");
			server.runCommand("setblock " + (i - 1) + " -59 -3 jehomestead:birch_chair[facing=north,left=" + (i > 0) + ",right=" + (i < 3) + ",cushion=green]");
		}

		PlateScreenshotTest.view(context, world, "0.0 -57.6 2.8 180 30", "benches");
		PlateScreenshotTest.view(context, world, "2.6 -57.9 1.7 150 34", "bench_close");
		clear(world);

		for (int i = 0; i < 16; i++) {
			server.runCommand("setblock " + (i % 8 - 3) + " -59 " + (i / 8 * -2) + " jehomestead:oak_chair[facing=south,cushion=" + Cushion.values()[i + 1].getSerializedName() + "]");
		}

		PlateScreenshotTest.view(context, world, "1.0 -57.0 3.6 180 36", "cushions");
		clear(world);
	}

	private static void room(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -5 -60 -5 5 -60 4 minecraft:spruce_planks");
		server.runCommand("fill -5 -59 -5 5 -56 -5 minecraft:white_terracotta");
		server.runCommand("fill -1 -59 -2 1 -59 -1 jehomestead:oak_table");

		for (int x = -1; x <= 1; x++) {
			server.runCommand("setblock " + x + " -59 -3 jehomestead:oak_chair[facing=south,cushion=red,right=" + (x > -1) + ",left=" + (x < 1) + "]");
		}

		server.runCommand("setblock 2 -59 -1 jehomestead:oak_chair[facing=west,cushion=red]");
		server.runCommand("setblock -2 -59 -2 jehomestead:oak_chair[facing=east,cushion=red]");
		server.runCommand("setblock 0 -59 0 jehomestead:oak_chair[facing=north,cushion=red]");
		server.runCommand("setblock 0 -58 -1 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		server.runCommand("setblock 1 -58 -2 jehomestead:plate[facing=south]{food:{id:\"jehomestead:hamburger\",count:1}}");
		server.runCommand("setblock -1 -58 -1 minecraft:candle[candles=3,lit=true]");
		server.runCommand("setblock 4 -59 -4 jehomestead:furniture_workbench[facing=south]");
		PlateScreenshotTest.view(context, world, "2.4 -57.0 2.6 152 34", "dining_room");
		clear(world);
		server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:stone_bricks");
	}

	private static void bench(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock -3 -59 -1 minecraft:crafting_table");
		server.runCommand("setblock -1 -59 -1 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("setblock 1 -59 -1 jehomestead:furniture_workbench[facing=west]");
		server.runCommand("setblock 3 -59 -1 jehomestead:furniture_workbench[facing=north]");
		PlateScreenshotTest.view(context, world, "0.5 -57.4 2.2 180 34", "furniture_workbench");
		clear(world);
	}

	/** Sits down with a click, once without and once with a cushion, and stands up again. */
	private static void sit(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("clear @p");

		for (String cushion : List.of("none", "red")) {
			server.runCommand("setblock 0 -59 0 jehomestead:oak_chair[facing=south,cushion=" + cushion + "]");
			sitDown(context, world);
			context.takeScreenshot("sitting_view_" + cushion);
			context.runOnClient(minecraft -> {
				minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				minecraft.player.setYRot(-35);
				minecraft.player.setXRot(10);
			});
			context.waitTicks(10);
			context.takeScreenshot("sitting_" + cushion);
			context.runOnClient(minecraft -> minecraft.player.setYRot(-100));
			context.waitTicks(10);
			context.takeScreenshot("sitting_side_" + cushion);
			context.runOnClient(minecraft -> minecraft.options.setCameraType(CameraType.FIRST_PERSON));
			standUp(context);
		}

		clear(world);
	}

	private static void sitDown(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("tp @p 0.5 -59 2.0 180 45");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		checkSitting(context);
	}

	private static void checkSitting(ClientGameTestContext context) {
		GuidebookScreenshots.check(context.computeOnClient(minecraft -> minecraft.player.getVehicle() instanceof SeatEntity), "the player should sit");
		float turned = context.computeOnClient(minecraft -> Math.abs(Mth.wrapDegrees(minecraft.player.getYRot())));
		GuidebookScreenshots.check(turned < 1, "the player should look ahead, not " + turned + " degrees to the side");
	}

	private static void standUp(ClientGameTestContext context) {
		context.getInput().holdKeyFor(options -> options.keyShift, 3);
		context.waitTicks(5);
		String position = context.computeOnClient(minecraft -> minecraft.player.isPassenger() ? "the chair" : minecraft.player.position().toString());
		GuidebookScreenshots.check(position.equals("(0.5, -59.0, 1.5)"), "the player should stand before the chair, not at " + position);
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("tp @p 0.5 -59 1.9 180 45");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:spruce_planks 23");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:chest 2");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:cherry_planks 3");
		server.runCommand("item replace entity @p hotbar.3 with minecraft:iron_ingot 9");
		server.runCommand("item replace entity @p hotbar.8 with jehomestead:furniture_workbench");
		context.waitTicks(20);
		context.takeScreenshot("workbench_hotbar");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		shoot(context, 5, -20, "workbench_menu_table");

		// The kitchen.
		click(context, -15, 4 + 27 + 13);

		for (int piece = 1; piece < 7; piece++) {
			click(context, 8 + piece * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
			shoot(context, 5, -20, "workbench_menu_" + piece);
		}

		// The missing trapdoor, and then drawers in cherry, for which the planks are too few.
		click(context, 8 + 2 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		shoot(context, 8 + 88, 120, "workbench_menu_tooltip");
		click(context, 8 + 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		quickMove(context, FurnitureWorkbenchMenu.RESULT);
		shoot(context, 148, 92, "workbench_menu_made");
		click(context, 8 + 8, FurnitureWorkbenchScreen.WOODS_Y + 18 + 9);
		shoot(context, 5, -20, "workbench_menu_cherry");
		context.setScreen(() -> null);
		context.waitTicks(5);
		server.runOnServer(minecraft -> {
			var inventory = minecraft.getPlayerList().getPlayers().getFirst().getInventory();
			int drawers = inventory.countItem(Dining.ALL.get(1).counter().drawers().asItem());
			GuidebookScreenshots.check(drawers == 2, "Expected two counters with drawers, got " + drawers);
		});
		server.runCommand("setblock 0 -59 0 minecraft:air");
	}

	static void click(ClientGameTestContext context, int x, int y) {
		hover(context, x, y);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(4);
	}

	static void quickMove(ClientGameTestContext context, int slot) {
		context.runOnClient(minecraft -> minecraft.gameMode.handleContainerInput(
				minecraft.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, minecraft.player));
		context.waitTicks(4);
	}

	static void shoot(ClientGameTestContext context, int x, int y, String name) {
		hover(context, x, y);
		context.waitTicks(3);
		context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot(name);
	}

	/** The menu is 66 pixels higher than most. */
	static void hover(ClientGameTestContext context, int x, int y) {
		KitchenScreenshotTest.point(context, x, y - 35);
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
		world.getServer().runCommand("kill @e[type=item]");
	}
}
