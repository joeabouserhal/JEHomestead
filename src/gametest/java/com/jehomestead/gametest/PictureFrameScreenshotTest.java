package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.client.picture.PictureFrameScreen;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrameEntity;
import com.jehomestead.picture.PictureFrames;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Pictures of all picture frames and sizes, and of the screen that changes them. */
public class PictureFrameScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("fill -9 -60 -4 9 -60 6 minecraft:spruce_planks");
			server.runCommand("fill -9 -59 -4 9 -52 -4 minecraft:white_terracotta");

			for (int i = 0; i < PictureFrames.ALL.size(); i++) {
				hang(server, PictureFrames.ALL.get(i), FrameSize.SMALL_SQUARE, i % 6 - 3, -57 + i / 6, "south");
			}

			PlateScreenshotTest.view(context, world, "0 -57.1 0.9 180 0", "frames_all");
			PlateScreenshotTest.view(context, world, "-1.6 -57 -1.6 180 8", "frames_close");
			clear(server);

			for (int i = 0; i < 6; i++) {
				server.runCommand("setblock " + (i - 3) + " -59 -2 jehomestead:spruce_counter[facing=south,top=polished_diorite]");
				stand(server, PictureFrames.ALL.get(i * 3 + 2), i - 3, -58, -2, new int[] {2, 2, 3, 0, 1, 2}[i]);
			}

			PlateScreenshotTest.view(context, world, "0 -58.6 1.3 180 8", "frames_standing");
			PlateScreenshotTest.view(context, world, "3.9 -58.4 -0.4 112 18", "frames_standing_side");
			server.runCommand("fill -4 -59 -2 4 -59 -2 air");
			clear(server);
			hang(server, style("oak"), FrameSize.SMALL_SQUARE, -8, -58, "south");
			hang(server, style("spruce"), FrameSize.SQUARE, -7, -58, "south");
			hang(server, style("gold"), FrameSize.LARGE_SQUARE, -3, -57, "south");
			hang(server, style("black"), FrameSize.SMALL_WIDE, -8, -55, "south");
			hang(server, style("cherry"), FrameSize.WIDE, 0, -58, "south");
			hang(server, style("copper"), FrameSize.LARGE_WIDE, 0, -55, "south");
			hang(server, style("white"), FrameSize.SMALL_LONG, 3, -58, "south");
			hang(server, style("warped"), FrameSize.LONG, 4, -57, "south");
			hang(server, style("dark_oak"), FrameSize.LARGE_LONG, 7, -57, "south");
			server.runCommand("setblock -3 -59 -3 minecraft:torch");
			PlateScreenshotTest.view(context, world, "0 -57.5 6 180 0", "frames_sizes");
			PlateScreenshotTest.view(context, world, "-1.4 -58.4 -2 180 0", "frames_gold_close");
			server.runCommand("time set midnight");
			PlateScreenshotTest.view(context, world, "0 -57.5 6 180 0", "frames_night");
			server.runCommand("time set noon");
			clear(server);
			server.runCommand("setblock 0 -57 0 minecraft:stone");
			hang(server, style("oak"), FrameSize.SMALL_SQUARE, 0, -57, 1, "south");
			hang(server, style("oak"), FrameSize.SMALL_SQUARE, 1, -57, 0, "east");
			hang(server, style("oak"), FrameSize.SMALL_SQUARE, 0, -57, -1, "north");
			hang(server, style("oak"), FrameSize.SMALL_SQUARE, -1, -57, 0, "west");
			PlateScreenshotTest.view(context, world, "2.2 -57.6 2.2 135 10", "frames_south_east");
			PlateScreenshotTest.view(context, world, "-1.2 -57.6 -1.2 -45 10", "frames_north_west");
			server.runCommand("setblock 0 -57 0 air");
			clear(server);
			context.getInput().pressKey(options -> options.keyToggleGui);
			byHand(context, server);
			workbench(context, server);
		}
	}

	/** Real clicks: it is hung up, made large in its screen, and taken down again. */
	private static void byHand(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode survival @p");

		for (int i = 0; i < 9; i++) {
			server.runCommand("item replace entity @p hotbar." + i + " with jehomestead:" + PictureFrames.ALL.get(i * 2).name() + "_picture_frame");
		}

		server.runCommand("tp @p 0.5 -59 -1.5 180 0");
		context.waitTicks(40);
		context.takeScreenshot("frame_in_hand");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
		context.getInput().pressKey(options -> options.keyHotbarSlots[8]);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(PictureFrameScreen.class);
		DiningScreenshotTest.shoot(context, -60, -20, "frame_screen");
		size(context, FrameSize.LARGE_WIDE);
		DiningScreenshotTest.shoot(context, -60, -20, "frame_screen_wide");
		done(context);
		Checks.check(context.computeOnClient(minecraft -> minecraft.level.getEntitiesOfClass(PictureFrameEntity.class, minecraft.player.getBoundingBox().inflate(8)).getFirst().getSize())
				== FrameSize.LARGE_WIDE, "the frame should be large");
		server.runCommand("setblock 1 -58 -3 minecraft:stone");
		context.takeScreenshot("frame_large_by_hand");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(PictureFrameScreen.class);
		size(context, FrameSize.SMALL_LONG);
		size(context, FrameSize.SQUARE);
		point(context, FrameSize.LARGE_SQUARE);
		context.waitTicks(20);
		context.takeScreenshot("frame_screen_no_room");
		size(context, FrameSize.SQUARE);
		done(context);
		context.takeScreenshot("frame_moved_over");
		server.runCommand("setblock 1 -58 -3 air");
		context.getInput().pressKey(options -> options.keyAttack);
		context.waitTicks(30);
		context.takeScreenshot("frame_taken");
	}

	private static void workbench(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 2 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:cherry_planks 4");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:glass_pane 3");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:paper 3");
		server.runCommand("item replace entity @p hotbar.3 with minecraft:iron_ingot 3");
		server.runCommand("item replace entity @p hotbar.4 with minecraft:white_dye 3");
		server.runCommand("tp @p 0.5 -59 3.9 180 45");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnitureWorkbenchScreen.class);
		DiningScreenshotTest.click(context, -15, 4 + 27 * 5 + 13);
		DiningScreenshotTest.shoot(context, 5, -20, "frame_workbench");
		DiningScreenshotTest.click(context, 8 + 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.click(context, 8 + 16 + 8, FurnitureWorkbenchScreen.STYLES_Y + 9);
		DiningScreenshotTest.shoot(context, -15, 4 + 27 * 5 + 13, "metal_frame_workbench");
	}

	static void openFrame(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(PictureFrameScreen.class);
	}

	static void done(ClientGameTestContext context) {
		at(context, PictureFrameScreen.WIDTH - 50, PictureFrameScreen.DONE_Y + 10);
		click(context);
		context.waitForScreen(null);
		context.waitTicks(6);
	}

	static void click(ClientGameTestContext context) {
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(6);
	}

	/** In the screen. */
	static void at(ClientGameTestContext context, double x, double y) {
		double[] cursor = context.computeOnClient(minecraft -> {
			double scale = minecraft.getWindow().getGuiScale();
			return new double[] {((minecraft.getWindow().getGuiScaledWidth() - PictureFrameScreen.WIDTH) / 2 + x) * scale, ((minecraft.getWindow().getGuiScaledHeight() - PictureFrameScreen.HEIGHT) / 2 + y) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
	}

	static void size(ClientGameTestContext context, FrameSize size) {
		point(context, size);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(6);
	}

	private static void point(ClientGameTestContext context, FrameSize size) {
		double[] cursor = context.computeOnClient(minecraft -> {
			double scale = minecraft.getWindow().getGuiScale();
			int left = (minecraft.getWindow().getGuiScaledWidth() - PictureFrameScreen.WIDTH) / 2;
			int top = (minecraft.getWindow().getGuiScaledHeight() - PictureFrameScreen.HEIGHT) / 2;
			return new double[] {(left + PictureFrameScreen.LEFT + size.ordinal() % 3 * 28 + 13) * scale, (top + PictureFrameScreen.TOP + size.ordinal() / 3 * 28 + 13) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
	}

	static PictureFrames.Style style(String name) {
		return PictureFrames.ALL.stream().filter(style -> style.name().equals(name)).findFirst().orElseThrow();
	}

	static void clear(TestServerContext server) {
		server.runCommand("kill @e[type=jehomestead:picture_frame]");
	}

	private static void hang(TestServerContext server, PictureFrames.Style style, FrameSize size, int x, int y, String facing) {
		hang(server, style, size, x, y, -3, facing);
	}

	private static void hang(TestServerContext server, PictureFrames.Style style, FrameSize size, int x, int y, int z, String facing) {
		summon(server, style, size, x, y, z, List.of("south", "west", "north", "east").indexOf(facing), false);
	}

	private static void stand(TestServerContext server, PictureFrames.Style style, int x, int y, int z, int facing) {
		summon(server, style, FrameSize.SMALL_SQUARE, x, y, z, facing, true);
	}

	static void summon(TestServerContext server, PictureFrames.Style style, FrameSize size, int x, int y, int z, int facing, boolean standing) {
		summon(server, style, size, x, y, z, facing, standing, "");
	}

	static void summon(TestServerContext server, PictureFrames.Style style, FrameSize size, int x, int y, int z, int facing, boolean standing, String photo) {
		server.runCommand("summon jehomestead:picture_frame " + x + " " + y + " " + z + " {block_pos:[I;" + x + "," + y + "," + z + "],facing:" + facing + "b,standing:" + standing
				+ ",style:\"" + style.name() + "\",contents:{size:\"" + size.getSerializedName() + "\"" + (photo.isEmpty() ? "" : ",photo:\"" + photo + "\"") + "}}");
	}
}
