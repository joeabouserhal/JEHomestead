package com.jeconfections.gametest;

import java.util.List;

import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.item.ModItems;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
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
			List<String> meats = List.of("porkchop", "beef", "chicken", "mutton", "rabbit", "cooked_porkchop", "cooked_beef", "air");

			for (int i = 0; i < meats.size(); i++) {
				board(server, i % 4 - 2, i / 4 - 1, "north", meats.get(i));
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.9 1.05 180 56", "cutting_boards");

			server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
			List<String> directions = List.of("north", "east", "south", "west");

			for (int i = 0; i < directions.size(); i++) {
				board(server, i - 2, 0, directions.get(i), "porkchop");
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.9 2.05 180 56", "cutting_board_directions");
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
		String contents = food.equals("air") ? "" : "{food:{id:\"minecraft:" + food + "\",count:1}}";
		server.runCommand("setblock " + x + " -59 " + z + " jeconfections:cutting_board[facing=" + facing + "]" + contents);
	}
}
