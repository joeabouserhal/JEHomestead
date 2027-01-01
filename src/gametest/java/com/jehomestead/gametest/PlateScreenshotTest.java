package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PlateBlock;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Serves every food in a flat world and takes pictures, to check by eye how plates look. */
public class PlateScreenshotTest implements FabricClientGameTest {
	private static final int COLUMNS = 4;
	private static final int PER_PICTURE = 8;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			List<String> foods = server.computeOnServer(minecraft -> BuiltInRegistries.ITEM.stream()
					.filter(item -> PlateBlock.canHold(new ItemStack(item)))
					.map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
					.sorted()
					.toList());
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -4 -60 -4 4 -60 3 minecraft:oak_planks");
			placeAndPickUpStew(context, world);
			// Spectators have no hand or hotbar in the way.
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("time set noon");

			for (int start = 0; start < foods.size(); start += PER_PICTURE) {
				List<String> served = foods.subList(start, Math.min(start + PER_PICTURE, foods.size()));
				clear(server);

				for (int i = 0; i < served.size(); i++) {
					plate(server, i % COLUMNS - 2, i / COLUMNS - 1, "north", served.get(i));
				}

				view(context, world, "0.0 -58.9 1.05 180 56", "plates_" + (start / PER_PICTURE + 1));
			}

			// Bowls and jars stand on their own.
			clear(server);
			List<String> placed = List.of("bowl minecraft:mushroom_stew", "bowl minecraft:suspicious_stew", "jar minecraft:honey_bottle",
					"bowl minecraft:rabbit_stew", "bowl minecraft:beetroot_soup", "jar jehomestead:sweet_berry_jam",
					"bowl jehomestead:pumpkin_soup", "bowl jehomestead:garden_salad", "jar jehomestead:nether_wart_jam",
					"bowl jehomestead:fresh_salad", "bowl jehomestead:tomato_soup", "bowl jehomestead:fruit_salad",
					"jar jehomestead:orange_juice", "jar jehomestead:plum_jam", "bowl jehomestead:chicken_salad");

			for (int i = 0; i < placed.size(); i++) {
				String[] food = placed.get(i).split(" ");
				server.runCommand("setblock " + (i % 5 - 2) + " -59 " + (i / 5 - 2) + " jehomestead:placed_" + food[0] + "{food:{id:\"" + food[1] + "\",count:1}}");
			}

			view(context, world, "0.5 -59.0 1.4 180 50", "placed");

			clear(server);
			List<String> riceAndFish = List.of("salmon_rice_bowl", "fried_rice", "fish_stew", "orange_chicken", "rice_pudding",
					"hummus", "moutabal", "tabbouleh", "caesar_salad", "chicken_caesar_salad");

			for (int i = 0; i < riceAndFish.size(); i++) {
				server.runCommand("setblock " + (i % 5 - 2) + " -59 " + (i / 5 - 1) + " jehomestead:placed_bowl{food:{id:\"jehomestead:" + riceAndFish.get(i) + "\",count:1}}");
			}

			view(context, world, "0.5 -59.2 1.7 180 50", "placed_2");

			clear(server);
			List<String> drinks = List.of("orange_juice", "limonada", "apple_juice", "pear_juice", "cherry_juice", "plum_juice", "melon_juice",
					"sweet_berry_juice", "glow_berry_juice", "banana_smoothie", "tropical_smoothie",
					"berry_smoothie", "orchard_smoothie", "mixed_fruit_smoothie");

			for (int i = 0; i < drinks.size(); i++) {
				server.runCommand("setblock " + (i % 5 - 2) + " -59 " + (i / 5 - 2) + " jehomestead:placed_jar{food:{id:\"jehomestead:" + drinks.get(i) + "\",count:1}}");
			}

			view(context, world, "0.5 -59.0 1.4 180 50", "drinks");

			// The same food should be turned a quarter further on each plate.
			clear(server);
			List<String> directions = List.of("north", "east", "south", "west");

			for (int i = 0; i < directions.size(); i++) {
				plate(server, i - 1, 0, directions.get(i), "jehomestead:egg_on_toast");
			}

			view(context, world, "1.0 -59.35 1.6 180 48", "plate_directions");

			// Only the glow berries should stay bright.
			clear(server);
			server.runCommand("time set midnight");
			List<String> night = List.of("minecraft:glow_berries", "jehomestead:glow_berry_muffin", "jehomestead:fried_egg", "jehomestead:apple_pie");

			for (int i = 0; i < night.size(); i++) {
				plate(server, i - 2, 0, "north", night.get(i));
			}

			view(context, world, "0.0 -58.9 2.05 180 56", "night");
		}
	}

	/** Presses the real keys, since placing depends on the client and server agreeing. */
	private static void placeAndPickUpStew(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		BlockPos pos = new BlockPos(0, -59, 0);
		server.runCommand("gamemode survival @p");
		server.runCommand("tp @p 0.5 -59 1.5 180 60");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:mushroom_stew");
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);

		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		check(server, pos, true, 0);
		context.takeScreenshot("placed_by_hand");

		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		check(server, pos, false, 1);
		server.runCommand("clear @p");
	}

	private static void check(TestServerContext server, BlockPos pos, boolean placed, int held) {
		server.runOnServer(minecraft -> {
			boolean found = minecraft.overworld().getBlockState(pos).is(ModBlocks.PLACED_BOWL);
			int count = minecraft.getPlayerList().getPlayers().getFirst().getInventory().countItem(Items.MUSHROOM_STEW);

			if (found != placed || count != held) {
				throw new AssertionError("Expected placed=" + placed + " and " + held + " stew held, got placed=" + found + " and " + count);
			}
		});
	}

	private static void clear(TestServerContext server) {
		server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
	}

	private static void plate(TestServerContext server, int x, int z, String facing, String food) {
		server.runCommand("setblock " + x + " -59 " + z + " jehomestead:plate[facing=" + facing + "]{food:{id:\"" + food + "\",count:1}}");
	}

	static void view(ClientGameTestContext context, TestSingleplayerContext world, String position, String name) {
		world.getServer().runCommand("tp @p " + position);
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720));
	}
}
