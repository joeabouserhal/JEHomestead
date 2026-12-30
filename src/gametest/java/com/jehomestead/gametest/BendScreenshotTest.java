package com.jehomestead.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Photographs counters around inward and outward bends, with the corner piece facing either way. */
public class BendScreenshotTest implements FabricClientGameTest {
	private static final String[] KINDS = {"counter", "counter_with_drawers", "counter_with_doors"};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("gamerule send_command_feedback false");
			world.getServer().runCommand("fill -9 -60 -9 9 -60 9 minecraft:smooth_stone");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);

			for (String wood : new String[] {"oak", "dark_oak"}) {
				// Two inward bends whose corner piece faces south and east, the second one with drawers, and the same outward.
				bend(world, wood, -5, "south", "east", "south", 0);
				bend(world, wood, 1, "south", "east", "east", 1);
				PlateScreenshotTest.view(context, world, "-2.6 -57.2 0.9 150 45", "bend_in_a_" + wood);
				PlateScreenshotTest.view(context, world, "3.4 -57.2 0.9 150 45", "bend_in_b_" + wood);
				PlateScreenshotTest.view(context, world, "-3.2 -57.9 -0.3 135 40", "bend_in_a_close_" + wood);
				PlateScreenshotTest.view(context, world, "2.8 -57.9 -0.3 135 40", "bend_in_b_close_" + wood);
				PlateScreenshotTest.view(context, world, "-2.9 -56.4 -1.0 135 80", "bend_in_a_top_" + wood);
				world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
				bend(world, wood, -5, "north", "west", "north", 0);
				bend(world, wood, 1, "north", "west", "west", 1);
				PlateScreenshotTest.view(context, world, "-6.6 -57.4 -4.6 -45 38", "bend_out_a_" + wood);
				PlateScreenshotTest.view(context, world, "-0.6 -57.4 -4.6 -45 38", "bend_out_b_" + wood);
				world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
				bend(world, wood, -5, "north", "west", "north", 1);
				bend(world, wood, 1, "north", "west", "north", 2);
				PlateScreenshotTest.view(context, world, "-6.6 -57.4 -4.6 -45 38", "bend_out_c_" + wood);
				PlateScreenshotTest.view(context, world, "-0.6 -57.4 -4.6 -45 38", "bend_out_d_" + wood);
				FurnitureScreenshotTest.set(world, 1, -59, -3, wood + "_counter_with_doors", "north", true);
				PlateScreenshotTest.view(context, world, "-0.6 -57.4 -4.6 -45 38", "bend_out_open_" + wood);
				world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
			}
		}
	}

	private static void bend(TestSingleplayerContext world, String wood, int x, String row, String column, String corner, int kind) {
		FurnitureScreenshotTest.set(world, x, -59, -3, wood + "_" + KINDS[kind], corner, kind == 0 ? null : false);

		for (int i = 0; i < 3; i++) {
			FurnitureScreenshotTest.set(world, x + 1 + i, -59, -3, wood + "_" + KINDS[i], row, i == 0 ? null : false);
			FurnitureScreenshotTest.set(world, x, -59, -2 + i, wood + "_" + KINDS[(i + 1) % 3], column, (i + 1) % 3 == 0 ? null : false);
		}
	}
}
