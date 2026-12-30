package com.jeconfections.gametest;

import java.util.List;

import com.jeconfections.block.BlenderBlockEntity;
import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.client.screen.BlenderScreen;
import com.jeconfections.item.ModItems;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

/** Uses the kitchen blocks with real key presses and takes pictures of them. */
public class KitchenScreenshotTest implements FabricClientGameTest {
	private static final BlockPos BOARD = new BlockPos(0, -59, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -4 -60 -4 4 -60 3 minecraft:oak_planks");
			server.runCommand("time set noon");
			cutPorkchop(context, world);

			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("kill @e[type=item]");
			List<String> meats = List.of("minecraft:porkchop", "minecraft:beef", "minecraft:chicken", "minecraft:mutton", "minecraft:rabbit",
					"minecraft:cooked_porkchop", "minecraft:cooked_beef", "minecraft:air");

			for (int i = 0; i < meats.size(); i++) {
				board(server, i % 4 - 2, i / 4 - 1, "north", meats.get(i));
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.9 1.05 180 56", "cutting_boards");

			server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
			List<String> others = List.of("minecraft:cod", "minecraft:salmon", "minecraft:cooked_salmon", "minecraft:potato",
					"jeconfections:tomato", "jeconfections:onion", "jeconfections:cucumber", "minecraft:carrot");

			for (int i = 0; i < others.size(); i++) {
				board(server, i % 4 - 2, i / 4 - 1, "north", others.get(i));
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.9 1.05 180 56", "cutting_boards_2");

			server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
			List<String> directions = List.of("north", "east", "south", "west");

			for (int i = 0; i < directions.size(); i++) {
				board(server, i - 2, 0, directions.get(i), "minecraft:porkchop");
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.9 2.05 180 56", "cutting_board_directions");
			server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
			blenders(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			blendOranges(context, world);
			TradeScreenshots.take(context, world);
			GuidebookScreenshots.take(context, world);
			AdvancementScreenshots.take(context, world);
		}
	}

	/** Holds a porkchop and a knife and clicks three times: put down, cut, and a click on the empty board. */
	private static void cutPorkchop(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		// Hungry, so that a click which isn't meant for the board would start a bite.
		server.runCommand("effect give @p minecraft:hunger 2 255 true");
		server.runCommand("tp @p 0.5 -59 1.7 180 55");
		server.runCommand("setblock 0 -59 0 jeconfections:cutting_board");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:porkchop 2");
		world.getConnection().waitForChunksRender();
		context.waitTicks(45);

		click(context);
		check(server, true, 1, 0);
		context.takeScreenshot("board_with_meat");

		// Another porkchop doesn't fit, and must not be eaten either.
		context.getInput().holdKeyFor(options -> options.keyUse, 50);
		check(server, true, 1, 0);

		server.runCommand("item replace entity @p hotbar.1 with jeconfections:knife");
		context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
		context.waitTicks(5);
		click(context);
		context.takeScreenshot("board_after_cutting");
		check(server, false, 1, 1);
		server.runCommand("clear @p");
	}

	/** Empty, with fruit, running, and each direction. */
	private static void blenders(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		blender(server, -2, 0, "south", "", "");
		blender(server, -1, 0, "south", "jeconfections:orange jeconfections:orange jeconfections:orange", "");
		blender(server, 0, 0, "south", "minecraft:apple jeconfections:banana minecraft:melon_slice", "");
		blender(server, 1, 0, "south", "jeconfections:orange jeconfections:orange jeconfections:orange", "minecraft:glass_bottle");
		List<String> directions = List.of("north", "east", "west", "south");

		for (int i = 0; i < directions.size(); i++) {
			blender(server, i - 2, -2, directions.get(i), "jeconfections:pear jeconfections:plum jeconfections:cherries", "");
		}

		PlateScreenshotTest.view(context, world, "0.0 -58.6 2.6 180 32", "blenders");
		PlateScreenshotTest.view(context, world, "0.9 -58.9 1.7 170 35", "blender_close");
		server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
	}

	private static void blender(TestServerContext server, int x, int z, String facing, String fruit, String bottle) {
		String pos = x + " -59 " + z;
		server.runCommand("setblock " + pos + " jeconfections:blender[facing=" + facing + "]");
		String[] fruits = fruit.isEmpty() ? new String[0] : fruit.split(" ");

		for (int slot = 0; slot < fruits.length; slot++) {
			server.runCommand("item replace block " + pos + " container." + slot + " with " + fruits[slot] + " 64");
		}

		if (!bottle.isEmpty()) {
			server.runCommand("item replace block " + pos + " container.3 with " + bottle + " 64");
		}
	}

	/** Places a blender, opens it, puts oranges and bottles in it, and waits for the juice. */
	private static void blendOranges(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("tp @p 0.5 -59 1.7 180 55");
		server.runCommand("item replace entity @p hotbar.0 with jeconfections:blender");
		server.runCommand("item replace entity @p hotbar.1 with jeconfections:orange 7");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:glass_bottle 5");
		// Spectators can't switch slots, so wait until the game mode has changed.
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		context.waitTicks(10);
		click(context);
		context.takeScreenshot("blender_placed");
		click(context);
		context.waitForScreen(BlenderScreen.class);
		context.takeScreenshot("blender_menu_empty");
		// Picks up the oranges and puts two in each slot, one at a time.
		clickMenu(context, 34, 150, InputConstants.MOUSE_BUTTON_LEFT);

		for (int orange = 0; orange < 6; orange++) {
			clickMenu(context, 38 + orange % 3 * 18, 32, InputConstants.MOUSE_BUTTON_RIGHT);
		}

		clickMenu(context, 34, 150, InputConstants.MOUSE_BUTTON_LEFT);
		// The test framework can't hold shift while clicking, so this does what a shift-click on the bottles does.
		context.runOnClient(minecraft -> minecraft.gameMode.handleContainerInput(minecraft.player.containerMenu.containerId,
				BlenderBlockEntity.SLOTS + 27 + 2, 0, ContainerInput.QUICK_MOVE, minecraft.player));
		context.waitTicks(60);
		context.takeScreenshot("blender_menu_running");
		context.waitTicks(60);
		context.takeScreenshot("blender_menu_done");
		context.setScreen(() -> null);
		context.waitTicks(5);
		context.takeScreenshot("blender_running");

		server.runOnServer(minecraft -> {
			BlenderBlockEntity blender = (BlenderBlockEntity) minecraft.overworld().getBlockEntity(BOARD);

			if (!blender.getItem(BlenderBlockEntity.RESULT).is(ModItems.ORANGE_JUICE)) {
				throw new AssertionError("Expected orange juice, got " + blender.getItem(BlenderBlockEntity.RESULT));
			}
		});
	}

	/** Moves the mouse to a position in the open menu, which is as large as the inventory. */
	static void point(ClientGameTestContext context, int x, int y) {
		double[] cursor = context.computeOnClient(minecraft -> {
			double scale = minecraft.getWindow().getGuiScale();
			int left = (minecraft.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (minecraft.getWindow().getGuiScaledHeight() - 166) / 2;
			return new double[] {(left + x) * scale, (top + y) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
	}

	private static void clickMenu(ClientGameTestContext context, int x, int y, int button) {
		point(context, x, y);
		context.waitTick();
		context.getInput().pressMouse(button);
		context.waitTicks(3);
	}

	private static void click(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
	}

	private static void check(TestServerContext server, boolean onBoard, int porkchops, int wear) {
		server.runOnServer(minecraft -> {
			boolean found = ((FoodBlockEntity) minecraft.overworld().getBlockEntity(BOARD)).getFood().is(Items.PORKCHOP);
			var inventory = minecraft.getPlayerList().getPlayers().getFirst().getInventory();
			int count = inventory.countItem(Items.PORKCHOP);
			int damage = inventory.getItem(1).is(ModItems.KNIFE) ? inventory.getItem(1).getDamageValue() : 0;

			if (found != onBoard || count != porkchops || damage != wear) {
				throw new AssertionError("Expected meat on board=" + onBoard + ", " + porkchops + " porkchops and wear " + wear
						+ ", got " + found + ", " + count + " and " + damage);
			}
		});
	}

	private static void board(TestServerContext server, int x, int z, String facing, String food) {
		String contents = food.equals("minecraft:air") ? "" : "{food:{id:\"" + food + "\",count:1}}";
		server.runCommand("setblock " + x + " -59 " + z + " jeconfections:cutting_board[facing=" + facing + "]" + contents);
	}
}
