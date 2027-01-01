package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.item.ModItems;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Photographs whole baked goods with every number of slices, and places, eats, cuts and picks up a pie with the real keys. */
public class SliceScreenshotTest implements FabricClientGameTest {
	private static final List<String> GOODS = List.of("jehomestead:apple_pie", "jehomestead:cherry_pie", "minecraft:pumpkin_pie",
			"jehomestead:rabbit_pot_pie", "jehomestead:pizza", "jehomestead:banana_bread",
			"jehomestead:plum_pie", "jehomestead:banana_cream_pie", "jehomestead:cornbread", "jehomestead:knafeh");
	private static final List<String> CAKES = List.of("minecraft:cake", "jehomestead:chocolate_cake", "jehomestead:carrot_cake", "jehomestead:orange_cake", "jehomestead:berry_cheesecake");
	private static final List<String> SLICES = List.of("apple_pie", "cherry_pie", "pumpkin_pie", "rabbit_pot_pie", "pizza", "banana_bread", "cake", "plum_pie",
			"banana_cream_pie", "cornbread", "chocolate_cake", "carrot_cake", "orange_cake", "berry_cheesecake", "knafeh");
	private static final int PER_PICTURE = 8;
	private static final List<String> SMALL_GOODS = List.of("baguette", "pretzel", "cheese_roll", "jam_cookie", "croissant", "doughnut",
			"chocolate_doughnut", "cherry_cupcake", "brownie", "eclair", "honey_bun", "glow_berry_muffin",
			"baklawa", "maamoul", "awamat", "pita_bread", "sambousek", "rakakat");
	private static final int SMALL_PER_PICTURE = 6;
	private static final BlockPos PIE = new BlockPos(0, -59, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:spruce_planks");
			byHand(context, world);
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);

			for (int group = 0; group * 3 < GOODS.size(); group++) {
				for (String surface : List.of("placed_good", "plate")) {
					clear(server);

					for (int row = 0; row < Math.min(3, GOODS.size() - group * 3); row++) {
						for (int taken = 0; taken < 4; taken++) {
							set(server, taken - 2, row - 2, surface, "north", GOODS.get(group * 3 + row), taken);
						}
					}

					PlateScreenshotTest.view(context, world, "0.0 -58.2 1.5 180 58", surface + "_" + (group + 1));
				}
			}

			for (String cake : CAKES) {
				clear(server);

				for (int taken = 0; taken < 7; taken++) {
					set(server, taken % 4 - 2, taken / 4 - 1, "plate", "north", cake, taken);
				}

				PlateScreenshotTest.view(context, world, "0.0 -58.9 1.05 180 56", cake.substring(cake.indexOf(':') + 1));
			}

			// The big ones on a table, whole and started, with vanilla's cake for comparison.
			clear(server);
			server.runCommand("setblock -2 -59 -1 minecraft:cake");
			server.runCommand("setblock -2 -59 0 minecraft:cake[bites=3]");

			for (int i = 1; i < CAKES.size(); i++) {
				set(server, i - 2, -1, "placed_good", "north", CAKES.get(i), 0);
				set(server, i - 2, 0, "placed_good", "north", CAKES.get(i), 3);
			}

			PlateScreenshotTest.view(context, world, "0.5 -57.9 2.2 180 48", "cakes_placed");

			for (int start = 0; start < SLICES.size(); start += PER_PICTURE) {
				clear(server);

				for (int i = start; i < Math.min(start + PER_PICTURE, SLICES.size()); i++) {
					set(server, (i - start) % 4 - 2, (i - start) / 4 - 1, "plate", "north", "jehomestead:" + SLICES.get(i) + "_slice", 0);
				}

				PlateScreenshotTest.view(context, world, "0.0 -58.9 1.05 180 56", "slices_" + (start / PER_PICTURE + 1));
			}

			for (int start = 0; start < SMALL_GOODS.size(); start += SMALL_PER_PICTURE) {
				clear(server);

				for (int i = 0; i < SMALL_PER_PICTURE; i++) {
					set(server, i % 3 - 1, i / 3 - 1, "plate", "north", "jehomestead:" + SMALL_GOODS.get(start + i), 0);
				}

				PlateScreenshotTest.view(context, world, "0.5 -58.9 1.05 180 56", "small_goods_" + (start / SMALL_PER_PICTURE + 1));
			}

			// A set table, with the good turned every way and vanilla's cake next to it for comparison.
			clear(server);
			server.runCommand("fill -2 -59 -1 2 -59 0 jehomestead:oak_table");
			String[] facings = {"north", "east", "south", "west"};

			for (int i = 0; i < 4; i++) {
				server.runCommand(command(i - 2, -58, -1, "placed_good", facings[i], i % 2 == 0 ? "jehomestead:cherry_pie" : "jehomestead:banana_bread", i % 2 + 1));
			}

			server.runCommand("setblock 2 -58 -1 minecraft:cake[bites=2]");
			server.runCommand(command(-2, -58, 0, "oak_tray", "north", "jehomestead:pizza", 1));
			server.runCommand(command(-1, -58, 0, "plate", "north", "jehomestead:apple_pie", 2));
			server.runCommand(command(0, -58, 0, "plate", "north", "jehomestead:cake_slice", 0));
			server.runCommand(command(1, -58, 0, "plate", "north", "minecraft:cake", 3));
			server.runCommand(command(2, -58, 0, "placed_good", "north", "minecraft:pumpkin_pie", 0));
			PlateScreenshotTest.view(context, world, "0.5 -57.6 2.6 180 38", "table");
		}
	}

	private static void byHand(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("tp @p 0.5 -59 1.25 180 55");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:apple_pie");
		server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().getFoodData().setFoodLevel(10));
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);
		press(context);
		check(server, 4, 0, 10);
		press(context);
		check(server, 3, 0, 13);
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:knife");
		context.waitTicks(5);
		press(context);
		check(server, 2, 1, 13);
		context.takeScreenshot("outline");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		press(context);
		context.getInput().releaseKey(options -> options.keyShift);
		check(server, 0, 3, 13);
		server.runCommand("clear @p");
	}

	private static void press(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
	}

	private static void check(TestServerContext server, int left, int held, int hunger) {
		server.runOnServer(minecraft -> {
			ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
			int found = minecraft.overworld().getBlockEntity(PIE) instanceof FoodBlockEntity pie ? pie.getSlicesLeft() : 0;
			int slices = player.getInventory().countItem(ModItems.APPLE_PIE_SLICE);
			int food = player.getFoodData().getFoodLevel();

			if (found != left || slices != held || food != hunger) {
				throw new AssertionError("Expected " + left + " slices left, " + held + " held and hunger " + hunger + ", got " + found + ", " + slices + " and " + food);
			}
		});
	}

	private static void clear(TestServerContext server) {
		server.runCommand("fill -4 -59 -4 4 -56 3 minecraft:air");
	}

	private static void set(TestServerContext server, int x, int z, String block, String facing, String food, int taken) {
		server.runCommand(command(x, -59, z, block, facing, food, taken));
	}

	private static String command(int x, int y, int z, String block, String facing, String food, int taken) {
		return "setblock " + x + " " + y + " " + z + " jehomestead:" + block + "[facing=" + facing + "]{food:{id:\"" + food + "\",count:1},slices_taken:" + taken + "}";
	}
}
