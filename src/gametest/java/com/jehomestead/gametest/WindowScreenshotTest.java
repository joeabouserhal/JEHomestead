package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Builds windows and takes pictures, to check by eye how they join. */
public class WindowScreenshotTest implements FabricClientGameTest {
	private static final List<String> DESIGNS = List.of("grid", "lattice", "gothic", "scalloped", "star", "rose");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("time set noon");

			walls(context, world);
			closeUps(context, world);
			bends(context, world);
			colors(context, world);
			trims(context, world);
			glassBlocks(context, world);

			context.getInput().pressKey(options -> options.keyToggleGui);
			FurnitureScreenshotTest.creativeMenus(context, world);
			GuidebookScreenshots.windows(context, world);
		}
	}

	/** Every design, four blocks high, clear above colored glass, and with white frames. */
	private static void walls(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();

		for (String glass : List.of("", "light_blue_", "red_", "white_frame")) {
			clear(server);
			server.runCommand("fill -13 -60 -3 12 -54 -3 minecraft:stone_bricks");

			for (int i = 0; i < DESIGNS.size(); i++) {
				String window = (glass.equals("white_frame") ? "yellow_" : glass) + DESIGNS.get(i) + "_window";
				fill(server, i * 4 - 12, -59, -3, i * 4 - 10, -56, -3, window + (glass.equals("white_frame") ? "[white_frame=true]" : ""));
			}

			PlateScreenshotTest.view(context, world, "-3.0 -57.2 3.2 180 0", "windows_left_" + (glass.isEmpty() ? "clear" : glass));
			PlateScreenshotTest.view(context, world, "3.0 -57.2 3.2 180 0", "windows_right_" + (glass.isEmpty() ? "clear" : glass));
		}
	}

	/** One block wide, facing south and west, because the game shades those sides differently. */
	private static void closeUps(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();

		for (String frame : List.of("", "[white_frame=true]")) {
			clear(server);
			server.runCommand("fill -13 -60 -3 1 -54 -3 minecraft:stone_bricks");
			server.runCommand("fill 6 -60 -13 6 -54 5 minecraft:stone_bricks");

			for (int i = 0; i < DESIGNS.size(); i++) {
				fill(server, i * 2 - 10, -59, -3, i * 2 - 10, -57, -3, DESIGNS.get(i) + "_window" + frame);
				fill(server, 6, -59, i * 2 - 8, 6, -57, i * 2 - 8, DESIGNS.get(i) + "_window" + frame);
			}

			String name = "close_" + (frame.isEmpty() ? "dark_" : "white_");
			PlateScreenshotTest.view(context, world, "-4.5 -59.1 1.8 180 0", name + "south");
			PlateScreenshotTest.view(context, world, "1.2 -59.1 -2.5 -90 0", name + "west");
		}

		clear(server);
	}

	/** A bay window, windows that meet in a T and a cross, open ends, steps, single ones, and two designs side by side. */
	private static void bends(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		clear(server);
		server.runCommand("fill -13 -60 -13 12 -60 5 minecraft:oak_planks");
		fill(server, -8, -59, -4, -4, -57, -4, "grid_window[white_frame=true]");
		fill(server, -8, -59, -7, -8, -57, -5, "grid_window[white_frame=true]");
		fill(server, -4, -59, -7, -4, -57, -5, "grid_window[white_frame=true]");
		fill(server, -1, -59, -5, 3, -58, -5, "lattice_window");
		fill(server, 1, -59, -7, 1, -58, -3, "lattice_window");
		fill(server, 1, -57, -5, 1, -57, -5, "lattice_window");
		fill(server, 5, -59, -4, 5, -59, -4, "gothic_window");
		fill(server, 6, -59, -4, 6, -58, -4, "gothic_window");
		fill(server, 7, -59, -4, 7, -57, -4, "gothic_window");
		fill(server, 8, -59, -4, 9, -57, -4, "red_star_window");
		fill(server, 3, -59, -2, 3, -59, -2, "rose_window");
		PlateScreenshotTest.view(context, world, "-6.0 -56.8 0.8 180 18", "windows_bay");
		PlateScreenshotTest.view(context, world, "1.5 -56.4 -0.6 180 28", "windows_cross");
		PlateScreenshotTest.view(context, world, "7.0 -57.4 0.4 180 12", "windows_steps");
		PlateScreenshotTest.view(context, world, "-3.0 -55.4 -1.0 135 40", "windows_bay_corner");
	}

	/** All colors next to vanilla's panes, and joined into one window. */
	private static void colors(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		clear(server);
		server.runCommand("fill -13 -60 -6 12 -53 -6 minecraft:smooth_quartz");
		List<Windows.Window> windows = Windows.of(Windows.Shape.PANE, WindowDesign.GRID);

		for (int i = 0; i < windows.size(); i++) {
			int x = i % 9 - 4;
			int y = i < 9 ? -56 : -59;
			server.runCommand("setblock " + x + " " + (y + 1) + " -4 " + name(windows.get(i).plain()));
			server.runCommand("setblock " + x + " " + y + " -4 " + name(windows.get(i).block()));
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.6 1.6 180 0", "windows_colors");
		clear(server);
		server.runCommand("fill -13 -60 -3 12 -53 -3 minecraft:stone_bricks");

		for (int i = 0; i < 24; i++) {
			server.runCommand("setblock " + (i % 6 - 3) + " " + (i / 6 - 59) + " -3 " + name(Windows.of(Windows.Shape.PANE, WindowDesign.SCALLOPED).get(i * 7 % 17).block()));
		}

		PlateScreenshotTest.view(context, world, "0.0 -57.2 2.0 180 0", "windows_mixed");
	}

	/** Each trim around a window and around a wall of glass blocks. */
	private static void trims(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		clear(server);
		server.runCommand("fill -13 -60 -3 12 -52 -3 minecraft:stone_bricks");

		for (Trim trim : Trim.values()) {
			int x = trim.ordinal() * 4 - 9;
			String state = "[white_frame=" + trim.getSerializedName() + "]";
			fill(server, x, -59, -3, x + 2, -57, -3, "light_blue_gothic_window" + state);
			fill(server, x, -55, -3, x + 2, -53, -3, "star_glass" + state);
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.6 7.5 180 4", "windows_trims");
		PlateScreenshotTest.view(context, world, "-5.0 -58.0 2.2 180 0", "windows_trims_near_1");
		PlateScreenshotTest.view(context, world, "5.5 -58.0 2.2 180 0", "windows_trims_near_2");
	}

	/** Every design as a block, then big pieces with corners, steps, holes, mixed colors and other trims next to them. */
	private static void glassBlocks(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		clear(server);
		server.runCommand("fill -13 -60 -13 12 -60 5 minecraft:oak_planks");

		for (int i = 0; i < DESIGNS.size(); i++) {
			String glass = DESIGNS.get(i) + "_glass[white_frame=" + Trim.values()[i % 5].getSerializedName() + "]";
			fill(server, i * 2 - 5, -59, -2, i * 2 - 5, -59, -2, glass);
			fill(server, i * 3 - 8, -59, -7, i * 3 - 7, -58, -6, (i % 2 == 0 ? "" : List.of("red_", "blue_", "yellow_").get(i / 2)) + glass);
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.4 1.6 180 24", "glass_single");
		PlateScreenshotTest.view(context, world, "0.5 -56.4 -1.0 180 24", "glass_double");
		clear(server);
		// A cube with a corner missing, a wall with a hole, steps, and a wall of two trims.
		fill(server, -9, -59, -6, -7, -57, -4, "grid_glass[white_frame=gold]");
		server.runCommand("setblock -7 -57 -4 minecraft:air");
		fill(server, -5, -59, -5, -1, -56, -5, "light_blue_scalloped_glass");
		server.runCommand("fill -3 -58 -5 -3 -57 -5 minecraft:air");
		fill(server, 1, -59, -5, 1, -59, -5, "gothic_glass[white_frame=copper]");
		fill(server, 2, -59, -5, 2, -58, -5, "red_gothic_glass[white_frame=copper]");
		fill(server, 3, -59, -5, 3, -57, -5, "gothic_glass[white_frame=copper]");
		fill(server, 3, -59, -4, 3, -58, -3, "gothic_glass[white_frame=copper]");
		fill(server, 5, -59, -5, 6, -57, -5, "lattice_glass[white_frame=oxidized_copper]");
		fill(server, 7, -59, -5, 8, -57, -5, "lattice_glass[white_frame=true]");
		fill(server, 9, -59, -5, 10, -58, -5, "lattice_window[white_frame=true]");
		PlateScreenshotTest.view(context, world, "-7.0 -55.9 -0.6 160 28", "glass_cube");
		PlateScreenshotTest.view(context, world, "-5.6 -56.2 -1.6 125 30", "glass_cube_corner");
		PlateScreenshotTest.view(context, world, "-2.5 -57.0 -0.4 180 8", "glass_hole");
		PlateScreenshotTest.view(context, world, "1.0 -56.0 -0.4 200 24", "glass_steps");
		PlateScreenshotTest.view(context, world, "8.0 -56.6 -0.6 180 12", "glass_two_trims");
		clear(server);
	}

	private static String name(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).toString();
	}

	private static void clear(TestServerContext server) {
		server.runCommand("fill -13 -59 -13 12 -52 5 minecraft:air");
	}

	private static void fill(TestServerContext server, int x, int y, int z, int toX, int toY, int toZ, String block) {
		server.runCommand("fill " + x + " " + y + " " + z + " " + toX + " " + toY + " " + toZ + " jehomestead:" + block);
	}
}
