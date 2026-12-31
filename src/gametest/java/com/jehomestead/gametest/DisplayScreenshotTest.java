package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.jehomestead.block.Counters;
import com.jehomestead.block.DisplayBlockEntity;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;

/** Photographs display cases, cake stands and bread baskets, and fills and empties a case with the real keys. */
public class DisplayScreenshotTest implements FabricClientGameTest {
	private static final List<String> FILLING = List.of("jehomestead:croissant 8", "jehomestead:cherry_cupcake 4", "jehomestead:chocolate_cake 1", "jehomestead:baguette 12",
			"jehomestead:doughnut 6", "jehomestead:jam_cookie 16", "jehomestead:apple_pie 2", "minecraft:bread 1",
			"jehomestead:eclair 3", "jehomestead:orange_juice 4", "jehomestead:pizza 1", "minecraft:mushroom_stew 1");
	private static final List<String> BASKET = List.of("minecraft:bread", "jehomestead:baguette", "jehomestead:croissant", "jehomestead:pretzel", "jehomestead:honey_bun", "jehomestead:banana_bread");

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

			// Three joined, between a counter and one of another wood.
			clear(server);
			server.runCommand("setblock -2 -59 0 jehomestead:oak_counter[facing=south]");

			for (int i = 0; i < 3; i++) {
				displayCase(server, i - 1, 0, "oak", "south", i > 0, i < 2, FILLING.subList(i * 4, i * 4 + 4));
			}

			displayCase(server, 2, 0, "cherry", "south", false, false, FILLING.subList(0, 4));
			PlateScreenshotTest.view(context, world, "0.5 -59.6 3.4 180 22", "case_front");
			PlateScreenshotTest.view(context, world, "0.0 -58.9 1.9 200 42", "case_close");
			PlateScreenshotTest.view(context, world, "3.4 -58.6 2.4 135 38", "case_side");
			PlateScreenshotTest.view(context, world, "0.5 -58.6 -2.2 0 38", "case_back");

			// Every wood, and empty.
			clear(server);

			for (int i = 0; i < Counters.ALL.size(); i++) {
				displayCase(server, i % 7 - 3, i / 7 * 2 - 2, Counters.ALL.get(i).wood().name(), "south", false, false, List.of());
			}

			PlateScreenshotTest.view(context, world, "0.5 -56.6 4.4 180 38", "case_woods");

			clear(server);
			List<String> served = List.of("jehomestead:carrot_cake 1", "minecraft:cake 1", "jehomestead:cherry_pie 1", "minecraft:air 0",
					"jehomestead:doughnut 1", "jehomestead:cherry_cupcake 2", "jehomestead:croissant 3", "jehomestead:glow_berry_muffin 4");

			for (int i = 0; i < served.size(); i++) {
				String[] food = served.get(i).split(" ");
				server.runCommand("setblock " + (i % 4 - 2) + " -59 " + (i / 4 - 1) + " jehomestead:cake_stand[facing=north]"
						+ (food[1].equals("0") ? "" : "{food:{id:\"" + food[0] + "\",count:" + food[1] + "},slices_taken:" + (i == 1 ? 3 : 0) + "}"));
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.6 1.7 180 42", "stands");
			PlateScreenshotTest.view(context, world, "-1.0 -59.1 1.4 180 30", "stands_close");

			clear(server);
			String[] facings = {"north", "east", "south", "west"};

			for (int i = 0; i < 4; i++) {
				basket(server, i - 2, -1, facings[i], BASKET);
				basket(server, i - 2, 0, "north", i == 0 ? List.of() : BASKET.subList(0, i * 2 - 1));
			}

			PlateScreenshotTest.view(context, world, "0.0 -58.9 1.4 180 50", "baskets");
			PlateScreenshotTest.view(context, world, "0.0 -59.3 1.1 200 40", "baskets_close");

			// A bakery.
			clear(server);
			server.runCommand("setblock -2 -59 -1 jehomestead:bakers_oven[facing=south]");
			server.runCommand("setblock -1 -59 -1 jehomestead:spruce_counter[facing=south]");
			server.runCommand("setblock 2 -59 -1 jehomestead:spruce_counter[facing=south]");
			displayCase(server, 0, -1, "spruce", "south", false, true, FILLING.subList(0, 4));
			displayCase(server, 1, -1, "spruce", "south", true, false, FILLING.subList(4, 8));
			server.runCommand("setblock -1 -58 -1 jehomestead:cake_stand{food:{id:\"jehomestead:berry_cheesecake\",count:1},slices_taken:2}");
			server.runCommand("setblock 2 -58 -1 jehomestead:bread_basket[facing=north]" + items(BASKET));
			PlateScreenshotTest.view(context, world, "0.5 -58.9 2.0 180 28", "bakery");
			server.runCommand("time set midnight");
			PlateScreenshotTest.view(context, world, "0.5 -58.9 2.0 180 28", "bakery_night");

			// As items.
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @p");
			server.runCommand("item replace entity @p hotbar.0 with jehomestead:oak_display_case");
			server.runCommand("item replace entity @p hotbar.1 with jehomestead:warped_display_case");
			server.runCommand("item replace entity @p hotbar.2 with jehomestead:cake_stand");
			server.runCommand("item replace entity @p hotbar.3 with jehomestead:bread_basket");
			PlateScreenshotTest.view(context, world, "0.5 -59 6 0 10", "display_items");
		}
	}

	private static void byHand(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("setblock 0 -59 0 jehomestead:oak_display_case[facing=south]");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:bread 5");
		// Up close, aiming at the lower right.
		server.runCommand("tp @p 0.75 -59 2.2 180 43");
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);
		press(context);
		check(server, 3, 5);
		context.takeScreenshot("case_by_hand");
		press(context);
		check(server, 3, 0);
		server.runCommand("tp @p 0.25 -59 2.2 180 32");
		context.waitTicks(5);
		press(context);
		check(server, 0, 5);
		press(context);
		check(server, 0, 0);
		server.runCommand("clear @p");
	}

	private static void press(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
	}

	private static void check(TestServerContext server, int place, int count) {
		server.runOnServer(minecraft -> {
			DisplayBlockEntity display = (DisplayBlockEntity) minecraft.overworld().getBlockEntity(new BlockPos(0, -59, 0));
			int held = minecraft.getPlayerList().getPlayers().getFirst().getInventory().countItem(Items.BREAD);

			if (display.getItem(place).getCount() != count || held != 5 - count) {
				throw new AssertionError("Expected " + count + " bread at " + place + ", but the case holds " + display.getItems() + " and the player " + held);
			}
		});
	}

	private static void displayCase(TestServerContext server, int x, int z, String wood, String facing, boolean left, boolean right, List<String> foods) {
		server.runCommand("setblock " + x + " -59 " + z + " jehomestead:" + wood + "_display_case[facing=" + facing + ",left=" + left + ",right=" + right + "]" + items(foods));
	}

	private static void basket(TestServerContext server, int x, int z, String facing, List<String> foods) {
		server.runCommand("setblock " + x + " -59 " + z + " jehomestead:bread_basket[facing=" + facing + "]" + items(foods));
	}

	private static String items(List<String> foods) {
		return "{Items:[" + IntStream.range(0, foods.size()).mapToObj(slot -> {
			String[] food = foods.get(slot).split(" ");
			return "{Slot:" + slot + "b,id:\"" + food[0] + "\",count:" + (food.length > 1 ? food[1] : "1") + "}";
		}).collect(Collectors.joining(",")) + "]}";
	}

	private static void clear(TestServerContext server) {
		server.runCommand("fill -4 -59 -4 4 -57 3 minecraft:air");
	}
}
