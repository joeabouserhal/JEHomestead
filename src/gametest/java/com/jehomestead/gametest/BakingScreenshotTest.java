package com.jehomestead.gametest;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import com.jehomestead.block.BakersOvenBlockEntity;
import com.jehomestead.block.BakersOvenMenu;
import com.jehomestead.client.screen.BakersOvenScreen;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Photographs ovens in a row of counters, cold and burning, and bakes with real clicks. */
@SuppressWarnings("UnstableApiUsage")
public class BakingScreenshotTest implements FabricClientGameTest {
	/** One place stays free, or the oven would wait. */
	private static final List<String> GOODS = List.of("minecraft:bread", "jehomestead:apple_pie", "minecraft:cake");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:spruce_planks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			menu(context, world);
			workbench(context, world);
			GuidebookScreenshots.baking(context, world);
		}
	}

	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -4 4 -55 -4 minecraft:white_terracotta");
		server.runCommand("setblock -2 -59 -3 jehomestead:oak_counter_with_drawers[facing=south]");
		server.runCommand("setblock 0 -59 -3 jehomestead:oak_counter_with_doors[facing=south]");
		server.runCommand("setblock 1 -59 -3 jehomestead:stove[facing=south]");
		oven(world, -1, -3, "south", 0);
		server.runCommand("gamemode spectator @p");
		PlateScreenshotTest.view(context, world, "0.0 -57.9 0.4 180 20", "oven_cold");
		oven(world, -1, -3, "south", 1);
		cool(world, -1, -3);
		PlateScreenshotTest.view(context, world, "0.0 -57.9 0.4 180 20", "oven_burning");
		PlateScreenshotTest.view(context, world, "-0.5 -59.9 -0.9 180 10", "oven_window");
		PlateScreenshotTest.view(context, world, "-0.5 -58.2 -1.0 180 50", "oven_worktop");
		server.runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
		oven(world, 0, 1, "south", 1);
		oven(world, 1, 0, "east", 4);
		oven(world, 0, -1, "north", 8);
		oven(world, -1, 0, "west", 0);
		cool(world, 0, 1);
		cool(world, 1, 0);
		cool(world, 0, -1);
		cool(world, -1, 0);
		PlateScreenshotTest.view(context, world, "0.5 -57.0 0.52 180 90", "oven_directions");
		server.runCommand("time set midnight");
		PlateScreenshotTest.view(context, world, "2.8 -58.2 3.0 137 32", "oven_night");
		server.runCommand("time set noon");
		server.runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}

	/** Bakes one of the recipes, for free. */
	private static void oven(TestSingleplayerContext world, int x, int z, String facing, int recipe) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode creative @p");
		server.runCommand("setblock " + x + " -59 " + z + " jehomestead:bakers_oven[facing=" + facing + "]");

		if (recipe > 0) {
			server.runCommand("item replace block " + x + " -59 " + z + " container.0 with minecraft:coal 4");
			server.runOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.CREATIVE);
				BakersOvenBlockEntity oven = (BakersOvenBlockEntity) minecraft.overworld().getBlockEntity(new BlockPos(x, -59, z));
				BakersOvenMenu menu = (BakersOvenMenu) oven.createMenu(1, player.getInventory(), player);
				menu.clickMenuButton(player, recipe);
				menu.clickMenuButton(player, BakersOvenMenu.BAKE_ALL);
			});
		}

		server.runCommand("gamemode spectator @p");
	}

	private static void cool(TestSingleplayerContext world, int x, int z) {
		for (int place = 0; place < GOODS.size(); place++) {
			world.getServer().runCommand("item replace block " + x + " -59 " + z + " container." + (place + 1) + " with " + GOODS.get(place));
		}
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:bakers_oven[facing=south]");
		List<String> items = List.of("jehomestead:flour 20", "minecraft:sugar 16", "minecraft:brown_egg 5", "minecraft:milk_bucket", "minecraft:coal 6",
				"minecraft:cocoa_beans 3", "jehomestead:bakers_oven", "minecraft:honey_bottle 2");

		for (int i = 0; i < items.size(); i++) {
			server.runCommand("item replace entity @p hotbar." + i + " with " + items.get(i));
		}

		server.runCommand("tp @p 0.5 -59 2.0 180 45");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(BakersOvenScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("oven_menu_bread");
		DiningScreenshotTest.click(context, -15, 4 + 2 * 27 + 13);
		DiningScreenshotTest.shoot(context, 5, -20, "oven_menu_cakes");
		// The most ingredients there are have to fit next to each other.
		DiningScreenshotTest.click(context, 8 + 3 * 16 + 8, 17 + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "oven_menu_five_ingredients");
		DiningScreenshotTest.click(context, 8 + 8, 17 + 9);
		// One cake is all the milk is for, so the button must be off afterwards.
		bake(context);
		boolean one = context.computeOnClient(minecraft -> ((BakersOvenMenu) minecraft.player.containerMenu).getBatches() == 1
				&& minecraft.player.getInventory().countItem(Items.MILK_BUCKET) == 0 && !((BakersOvenMenu) minecraft.player.containerMenu).canBake());
		GuidebookScreenshots.check(one, "one cake should be in the oven");
		DiningScreenshotTest.quickMove(context, BakersOvenBlockEntity.SLOTS + 27 + 4);
		context.waitTicks(120);
		DiningScreenshotTest.shoot(context, 37 + 22, 86 + 19, "oven_menu_baking");
		context.waitTicks(110);
		boolean bucket = context.computeOnClient(minecraft -> minecraft.player.getInventory().countItem(Items.BUCKET) == 1);
		GuidebookScreenshots.check(bucket, "the bucket should be back");
		// Then cookies, and a click on the window for the batches that wait.
		DiningScreenshotTest.click(context, -15, 4 + 27 + 13);
		DiningScreenshotTest.click(context, 8 + 8, 17 + 9);
		bake(context);
		bake(context);
		context.waitTicks(40);
		DiningScreenshotTest.shoot(context, 5, -20, "oven_menu_pastries");
		DiningScreenshotTest.click(context, 37 + 22, 86 + 19);
		context.waitTicks(3);
		boolean back = context.computeOnClient(minecraft -> ((BakersOvenMenu) minecraft.player.containerMenu).getBatches() == 1
				&& minecraft.player.getInventory().countItem(Items.COCOA_BEANS) == 2);
		GuidebookScreenshots.check(back, "one batch of cookies should have come back");
		DiningScreenshotTest.click(context, -15, 4 + 3 * 27 + 13);
		DiningScreenshotTest.shoot(context, 89 + 20, 90 + 8, "oven_menu_busy");
		// With the keyboard, the chosen recipe keeps the focus.
		CookingStationScreenshotTest.focusRecipe(context);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.waitTick();
		String second = CookingStationScreenshotTest.focusedRecipe(context);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(3);
		boolean kept = second != null && second.equals(CookingStationScreenshotTest.focusedRecipe(context)) && context.computeOnClient(minecraft -> {
			BakersOvenMenu menu = (BakersOvenMenu) minecraft.player.containerMenu;
			return menu.getRecipes().get(menu.getChosen()).value().result().create().getHoverName().getString().equals(second);
		});
		GuidebookScreenshots.check(kept, "the keyboard should choose and stay on " + second);

		for (int place = 1; place <= 4; place++) {
			server.runCommand("item replace block 0 -59 0 container." + place + " with minecraft:apple");
		}

		context.waitTicks(5);
		DiningScreenshotTest.shoot(context, 98 + 11, 111 + 7, "oven_menu_full");
		context.setScreen(() -> null);
		context.waitTicks(20);
		context.takeScreenshot("oven_in_use");
	}

	private static void bake(ClientGameTestContext context) {
		DiningScreenshotTest.click(context, 89 + 20, 90 + 8);
		context.waitTicks(3);
	}

	private static void workbench(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:bricks 8");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		DiningScreenshotTest.click(context, -15, 4 + 3 * 27 + 13);
		DiningScreenshotTest.shoot(context, 5, -20, "oven_workbench");
		context.setScreen(() -> null);
	}
}
