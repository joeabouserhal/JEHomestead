package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.Curtains;
import com.jehomestead.block.Cushion;
import com.jehomestead.block.Dining;
import com.jehomestead.block.SeatEntity;
import com.jehomestead.block.Trim;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.CameraType;

/** Pictures of bar stools, tablecloths, pendant lamps and curtains, some of them used with real clicks. */
public class RoomScreenshotTest implements FabricClientGameTest {
	private static final List<String> SIDES = List.of("south", "west", "north", "east");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			server.runCommand("fill -12 -60 -9 12 -60 9 minecraft:stone_bricks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			stools(context, world);
			cloths(context, world);
			lamps(context, world);
			curtains(context, world);
			room(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			clicks(context, world);
			workbench(context, world);
		}
	}

	private static void stools(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();

		for (int i = 0; i < 13; i++) {
			server.runCommand("setblock " + (i - 6) + " -59 " + (i % 2 * -2) + " jehomestead:" + Dining.ALL.get(i).counter().wood().name()
					+ "_bar_stool[facing=" + SIDES.get(i % 4) + ",cushion=" + (i % 3 == 0 ? "none" : Cushion.values()[i + 1].getSerializedName()) + "]");
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.4 4.6 180 36", "stools");
		PlateScreenshotTest.view(context, world, "-4.6 -57.8 1.6 160 28", "stools_close");
		clear(world);
	}

	private static void cloths(ClientGameTestContext context, TestSingleplayerContext world) {
		cloth(world, -6, 0, -6, 0, "oak", "red");
		cloth(world, -4, -1, -3, 0, "spruce", "white");
		// An L, a runner down the middle of a table, and stripes.
		cloth(world, -1, -2, -1, 0, "oak", "light_blue");
		cloth(world, 0, -2, 1, -2, "oak", "light_blue");
		world.getServer().runCommand("fill 3 -59 -2 5 -59 0 jehomestead:oak_table");
		cloth(world, 4, -2, 4, 0, "oak", "green");
		cloth(world, 7, -2, 7, 0, "birch", "red");
		cloth(world, 8, -2, 8, 0, "birch", "white");
		world.getServer().runCommand("setblock -4 -58 0 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		world.getServer().runCommand("setblock -3 -58 -1 jehomestead:spruce_tray");
		world.getServer().runCommand("setblock 1 -58 -2 minecraft:lantern");
		PlateScreenshotTest.view(context, world, "1.5 -55.6 4.6 180 38", "cloths");
		PlateScreenshotTest.view(context, world, "-2.0 -57.5 1.8 150 30", "cloths_close");
		PlateScreenshotTest.view(context, world, "1.9 -57.3 0.9 130 35", "cloths_bend");
		PlateScreenshotTest.view(context, world, "-1.9 -59.6 1.4 150 -6", "cloths_below");
		clear(world);

		for (int i = 0; i < 16; i++) {
			cloth(world, i % 8 * 2 - 7, i / 8 * -2, i % 8 * 2 - 7, i / 8 * -2, "oak", Curtains.ALL.get(i).color().getSerializedName());
		}

		PlateScreenshotTest.view(context, world, "0.5 -55.8 4.8 180 36", "cloths_colors");
		clear(world);
	}

	private static void cloth(TestSingleplayerContext world, int x1, int z1, int x2, int z2, String wood, String color) {
		world.getServer().runCommand("fill " + x1 + " -59 " + z1 + " " + x2 + " -59 " + z2 + " jehomestead:" + wood + "_table[cloth=true]{color:\"" + color + "\"}");
	}

	private static void lamps(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -56 -3 4 -56 0 minecraft:spruce_planks");
		server.runCommand("fill -4 -59 -3 4 -57 -3 minecraft:white_terracotta");

		for (Trim trim : Trim.values()) {
			int x = trim.ordinal() * 2 - 4;
			server.runCommand("setblock " + x + " -57 0 jehomestead:pendant_lamp[trim=\"" + trim.getSerializedName() + "\"]");
			server.runCommand("setblock " + x + " -57 -2 minecraft:iron_chain");
			server.runCommand("setblock " + x + " -58 -2 jehomestead:pendant_lamp[lit=false,trim=\"" + trim.getSerializedName() + "\"]");
		}

		PlateScreenshotTest.view(context, world, "0.5 -58.6 3.4 180 0", "lamps");
		PlateScreenshotTest.view(context, world, "0.9 -59.2 1.6 160 -28", "lamps_below");
		PlateScreenshotTest.view(context, world, "0.5 -57.3 1.9 180 20", "lamps_above");
		clear(world);
	}

	private static void curtains(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -11 -59 -3 11 -56 -3 minecraft:white_terracotta");

		for (int i = 0; i < 16; i++) {
			String color = Curtains.ALL.get(i).color().getSerializedName();
			hang(world, i % 8 * 3 - 11, i < 8 ? -56 : -58, 2, 1, color, i % 2 == 1);
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.6 6.8 180 4", "curtains_colors");
		clear(world);
		server.runCommand("fill -7 -59 -3 7 -56 -3 minecraft:white_terracotta");
		server.runCommand("fill -5 -58 -3 -4 -57 -3 jehomestead:rose_window[east=true,west=true]");
		server.runCommand("fill 1 -58 -3 3 -57 -3 jehomestead:rose_window[east=true,west=true]");
		hang(world, -5, -57, 2, 2, "red", false);
		hang(world, 1, -57, 3, 2, "blue", true);
		hang(world, 5, -57, 1, 3, "yellow", true);
		hang(world, 7, -57, 1, 3, "lime", false);
		PlateScreenshotTest.view(context, world, "1.0 -57.6 3.4 180 4", "curtains");
		PlateScreenshotTest.view(context, world, "-2.9 -56.4 -0.6 128 26", "curtains_close");
		PlateScreenshotTest.view(context, world, "1.5 -57.0 -5.0 -25 18", "curtains_behind");
		clear(world);
	}

	/** From the upper corner in the west, in front of a wall in the north. */
	private static void hang(TestSingleplayerContext world, int x, int y, int width, int height, String color, boolean open) {
		for (int column = 0; column < width; column++) {
			for (int row = 0; row < height; row++) {
				world.getServer().runCommand("setblock " + (x + column) + " " + (y - row) + " -2 jehomestead:" + color + "_curtain[facing=south,open=" + open
						+ ",left=" + (column < width - 1) + ",right=" + (column > 0) + ",above=" + (row > 0) + "] strict");
			}
		}
	}

	private static void room(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -6 -60 -5 6 -60 4 minecraft:spruce_planks");
		server.runCommand("fill -6 -59 -5 6 -56 -5 minecraft:white_terracotta");
		server.runCommand("fill -6 -55 -5 6 -55 0 minecraft:stripped_spruce_wood");
		server.runCommand("fill -4 -58 -5 -1 -57 -5 jehomestead:star_glass[white_frame=gold]");
		server.runCommand("fill -5 -58 -4 0 -57 -4 minecraft:air");

		for (int x = -5; x <= 0; x++) {
			for (int y = -58; y <= -57; y++) {
				server.runCommand("setblock " + x + " " + y + " -4 jehomestead:red_curtain[facing=south,open=true,left=" + (x < 0) + ",right=" + (x > -5) + ",above=" + (y == -58) + "] strict");
			}
		}

		cloth(world, -4, -3, -1, -2, "dark_oak", "white");
		server.runCommand("fill -4 -59 -1 -1 -59 -1 jehomestead:dark_oak_chair[facing=north,cushion=red]");
		server.runCommand("setblock -3 -58 -2 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		server.runCommand("setblock -2 -58 -3 minecraft:candle[candles=3,lit=true]");
		server.runCommand("setblock -3 -56 -2 jehomestead:pendant_lamp[trim=gold]");
		server.runCommand("setblock -2 -56 -2 jehomestead:pendant_lamp[trim=gold]");
		server.runCommand("fill 2 -59 -2 5 -59 -2 jehomestead:dark_oak_counter[facing=north,top=smooth_quartz]");
		server.runCommand("fill 2 -59 -1 5 -59 -1 jehomestead:dark_oak_bar_stool[facing=north,cushion=red]");

		for (int x = 2; x <= 5; x++) {
			server.runCommand("setblock " + x + " -56 -2 jehomestead:pendant_lamp[trim=gold]");
		}

		PlateScreenshotTest.view(context, world, "0.6 -57.0 4.4 180 14", "room");
		clear(world);
		server.runCommand("fill -12 -60 -9 12 -60 9 minecraft:stone_bricks");
	}

	/** A cloth and a cushion with real clicks, a curtain that opens and lets the player use what is behind it, and a seat at the counter. */
	private static void clicks(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:oak_table");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:magenta_carpet 2");
		use(context, world, "0.5 -59 2.0 180 26");
		context.takeScreenshot("cloth_after_click");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:yellow_carpet 2");
		use(context, world, "0.5 -59 2.0 180 26");
		context.takeScreenshot("cloth_after_second_click");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:shears");
		use(context, world, "0.5 -59 2.0 180 26");
		context.takeScreenshot("cloth_after_shears");
		clear(world);
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 -1 jehomestead:oak_counter[facing=south]");
		server.runCommand("setblock 0 -59 0 jehomestead:oak_bar_stool[facing=north,cushion=red]");
		use(context, world, "0.5 -59 2.0 180 35");
		GuidebookScreenshots.check(context.computeOnClient(minecraft -> minecraft.player.getVehicle() instanceof SeatEntity), "the player should sit");
		context.takeScreenshot("stool_view");
		context.runOnClient(minecraft -> {
			minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			minecraft.player.setYRot(110);
			minecraft.player.setXRot(10);
		});
		context.waitTicks(10);
		context.takeScreenshot("stool_sitting");
		context.runOnClient(minecraft -> minecraft.options.setCameraType(CameraType.FIRST_PERSON));
		context.getInput().holdKeyFor(options -> options.keyShift, 3);
		clear(world);
	}

	private static void use(ClientGameTestContext context, TestSingleplayerContext world, String position) {
		world.getServer().runCommand("tp @p " + position);
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
	}

	/** Every tab, and all colors and trims of what hangs on walls and ceilings. */
	private static void workbench(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:red_wool 4");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:stick 9");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:gold_ingot 2");
		server.runCommand("item replace entity @p hotbar.3 with minecraft:torch 5");
		use(context, world, "0.5 -59 1.9 180 45");
		context.waitForScreen(FurnitureWorkbenchScreen.class);

		for (int tab = 0; tab < 5; tab++) {
			DiningScreenshotTest.click(context, -15, 4 + 27 * tab + 13);
			DiningScreenshotTest.shoot(context, 5, -20, "workbench_tab_" + tab);
		}

		DiningScreenshotTest.click(context, -15, 4 + 27 * 2 + 13);
		DiningScreenshotTest.click(context, 8 + 4 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.click(context, 8 + 6 * 16 + 8, FurnitureWorkbenchScreen.STYLES_Y + 18 + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "workbench_curtain");
		DiningScreenshotTest.click(context, 8 + 5 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.click(context, 8 + 2 * 16 + 8, FurnitureWorkbenchScreen.STYLES_Y + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "workbench_lamp");
		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -12 -59 -9 12 -55 9 minecraft:air strict");
		world.getServer().runCommand("kill @e[type=item]");
	}
}
