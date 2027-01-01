package com.jehomestead.gametest;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.jehomestead.block.Icons;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.registries.BuiltInRegistries;

/** Pictures of the icons on a wall and on counters, from all sides, in the hand and on the workbench. */
public class IconScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("fill -4 -60 -4 4 -60 4 minecraft:spruce_planks");
			server.runCommand("fill -4 -59 -4 4 -56 -4 minecraft:white_terracotta");
			server.runCommand("fill -2 -59 -3 2 -59 -3 jehomestead:spruce_counter[facing=south,top=polished_diorite]");

			for (int shown = 0; shown < Icons.ALL.size(); shown += 5) {
				for (int i = 0; i < 5; i++) {
					String icon = name(Math.min(shown, Icons.ALL.size() - 5) + i);
					server.runCommand("setblock " + (i - 2) + " -57 -3 " + icon + "[facing=south]");
					server.runCommand("setblock " + (i - 2) + " -58 -3 " + icon + "[facing=south,standing=true]");
				}

				PlateScreenshotTest.view(context, world, "0.5 -58.5 0.6 180 0", "icons_" + shown / 5);
				PlateScreenshotTest.view(context, world, "0.5 -58.5 -0.9 180 0", "icons_close_" + shown / 5);
			}

			PlateScreenshotTest.view(context, world, "3.4 -58.2 -1.2 118 12", "icons_side");
			server.runCommand("fill -2 -59 0 2 -59 0 jehomestead:oak_table");

			for (int i = 0; i < 4; i++) {
				server.runCommand("setblock " + (i - 2) + " -58 0 " + name(i + 2) + "[standing=true,facing=" + new String[] {"north", "east", "south", "west"}[i] + "]");
			}

			PlateScreenshotTest.view(context, world, "1.2 -57.2 2.6 155 28", "icons_all_directions");
			small(context, world, server);
			candles(context, world, server);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");

			for (int i = 0; i < 9; i++) {
				server.runCommand("item replace entity @p hotbar." + i + " with " + (i % 2 == 0 ? name(i) : name(i - 1).replace(":", ":small_")));
			}

			server.runCommand("tp @p 0.5 -59 3.5 180 0");
			context.waitTicks(40);
			context.takeScreenshot("icon_in_hand");
			context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
			context.waitTicks(20);
			context.takeScreenshot("small_icon_in_hand");
			server.runCommand("item replace entity @p hotbar.1 with jehomestead:church_candle 9");
			context.waitTicks(20);
			context.takeScreenshot("candle_in_hand");
			smallByHand(context, server);
			server.runCommand("clear @p");
			server.runCommand("setblock 0 -59 2 jehomestead:furniture_workbench[facing=south]");
			server.runCommand("item replace entity @p hotbar.0 with minecraft:cherry_planks 4");
			server.runCommand("item replace entity @p hotbar.1 with minecraft:brown_egg 3");
			server.runCommand("item replace entity @p hotbar.2 with minecraft:gold_nugget 5");
			server.runCommand("tp @p 0.5 -59 3.9 180 45");
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(FurnitureWorkbenchScreen.class);
			DiningScreenshotTest.click(context, -15, 4 + 27 * 2 + 13);
			DiningScreenshotTest.click(context, 8 + 6 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
			int last = Icons.ALL.size() - 1;
			DiningScreenshotTest.click(context, 8 + last % 8 * 16 + 8, FurnitureWorkbenchScreen.STYLES_Y + last / 8 * 18 + 9);
			DiningScreenshotTest.shoot(context, 5, -20, "icon_workbench");
			DiningScreenshotTest.click(context, 8 + 7 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
			DiningScreenshotTest.shoot(context, 5, -20, "small_icon_workbench");
			server.runCommand("item replace entity @p hotbar.3 with minecraft:honeycomb 2");
			server.runCommand("item replace entity @p hotbar.4 with minecraft:string 2");
			DiningScreenshotTest.click(context, -15, 4 + 27 * 4 + 13);
			DiningScreenshotTest.click(context, 8 + 5 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
			DiningScreenshotTest.shoot(context, 5, -20, "candle_workbench");
		}
	}

	/** Four in each block, next to large ones, and in all directions. */
	private static void small(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("fill -2 -58 0 2 -58 0 air");
		server.runCommand("fill -2 -59 0 2 -59 0 air");

		for (int i = 0; i < 4; i++) {
			server.runCommand("setblock " + (i - 2) + " -57 -3 " + small("south", false, 4 * i, 4));
			server.runCommand("setblock " + (i - 2) + " -58 -3 " + small("south", true, 4 * i, i == 3 ? 2 : 4));
		}

		server.runCommand("setblock 2 -57 -3 " + name(3) + "[facing=south]");
		server.runCommand("setblock 2 -58 -3 " + name(3) + "[facing=south,standing=true]");
		PlateScreenshotTest.view(context, world, "0.5 -58.5 0.6 180 0", "small_icons");
		PlateScreenshotTest.view(context, world, "-0.5 -58.1 -1.2 180 12", "small_icons_close");
		PlateScreenshotTest.view(context, world, "3.4 -58.2 -1.2 118 12", "small_icons_side");
		server.runCommand("fill -2 -59 0 2 -59 0 jehomestead:oak_table");
		String[] sides = {"north", "east", "south", "west"};

		for (int i = 0; i < 4; i++) {
			server.runCommand("setblock " + (i - 2) + " -58 0 " + small(sides[i], true, 2 * i, 4));
		}

		PlateScreenshotTest.view(context, world, "1.2 -57.2 2.6 155 28", "small_icons_all_directions");
		server.runCommand("fill -2 -59 0 2 -58 0 air");
		server.runCommand("setblock 0 -57 0 minecraft:stone");
		server.runCommand("setblock 1 -57 0 " + small("east", false, 0, 4));
		server.runCommand("setblock -1 -57 0 " + small("west", false, 4, 4));
		server.runCommand("setblock 0 -57 1 " + small("south", false, 7, 4));
		server.runCommand("setblock 0 -57 -1 " + small("north", false, 3, 4));
		PlateScreenshotTest.view(context, world, "2.4 -58 2.4 135 0", "small_icons_south_east");
		PlateScreenshotTest.view(context, world, "-1.4 -58 -1.4 -45 0", "small_icons_north_west");
		server.runCommand("fill -1 -57 -1 1 -57 1 air");
	}

	/** One to nine of them, unlit and lit, by day and at night in front of the icons. */
	private static void candles(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("fill -2 -58 -3 2 -57 -3 air");

		for (boolean lit : new boolean[] {false, true}) {
			for (int i = 0; i < 5; i++) {
				server.runCommand("setblock " + (i - 2) + " -58 -3 " + candles(2 * i + 1, lit));
			}

			PlateScreenshotTest.view(context, world, "0.5 -58.4 0.2 180 8", "candles_" + (lit ? "lit" : "unlit"));
		}

		PlateScreenshotTest.view(context, world, "1.5 -58.3 -1.2 180 20", "candles_close");
		PlateScreenshotTest.view(context, world, "0.5 -57 -1.6 180 62", "candles_above");
		server.runCommand("time set midnight");

		for (int i = 0; i < 5; i++) {
			server.runCommand("setblock " + (i - 2) + " -57 -3 " + (i % 2 == 0 ? name(new int[] {3, 0, 10}[i / 2]) + "[facing=south]" : small("south", false, 4 * (i / 2), 4)));
		}

		server.runCommand("setblock -2 -58 -3 " + small("south", true, 0, 4));
		server.runCommand("setblock 2 -58 -3 " + small("south", true, 4, 4));
		server.runCommand("setblock -1 -58 -3 " + candles(4, true));
		server.runCommand("setblock 0 -58 -3 " + candles(9, true));
		server.runCommand("setblock 1 -58 -3 " + candles(6, true));
		PlateScreenshotTest.view(context, world, "0.5 -58.5 0.2 180 0", "candles_night");
		server.runCommand("time set noon");
	}

	private static String candles(int count, boolean lit) {
		return "jehomestead:church_candle[candles=" + count + ",lit=" + lit + "]";
	}

	/** With real clicks on a wall: three icons next to each other, of which one is taken again. */
	private static void smallByHand(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("fill -2 -58 -3 2 -57 -3 air");
		server.runCommand("kill @e[type=item]");
		server.runCommand("clear @p");
		server.runCommand("item replace entity @p hotbar.0 with " + name(4).replace(":", ":small_") + " 4");
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);

		// The eyes are at -57.38. The wall's front is at -3.
		for (String look : new String[] {"0.25 -59 -0.5 180 -12", "0.75 -59 -0.5 180 -12", "0.25 -59 -0.5 180 3"}) {
			server.runCommand("tp @p " + look);
			context.waitTicks(8);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(8);
		}

		context.takeScreenshot("small_icons_by_hand");
		context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
		server.runCommand("tp @p 0.75 -59 -0.5 180 -12");
		context.waitTicks(8);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
		context.takeScreenshot("small_icon_taken");
	}

	/** @param first the icon in the first place, and the next ones follow */
	private static String small(String facing, boolean standing, int first, int count) {
		return "jehomestead:small_icons[facing=" + facing + ",standing=" + standing + "]{Items:[" + IntStream.range(0, count)
				.mapToObj(place -> "{Slot:" + place + "b,id:\"" + name((first + place) % Icons.ALL.size()).replace(":", ":small_") + "\",count:1}").collect(Collectors.joining(",")) + "]}";
	}

	private static String name(int icon) {
		return BuiltInRegistries.BLOCK.getKey(Icons.ALL.get(icon).block()).toString();
	}
}
