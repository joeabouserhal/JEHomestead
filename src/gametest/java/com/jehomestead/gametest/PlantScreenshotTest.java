package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Takes pictures of every plant next to vanilla's, to check by eye that they belong together. */
public class PlantScreenshotTest implements FabricClientGameTest {
	private static final int[] AGES = {0, 2, 4, 7};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule random_tick_speed 0");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("time set noon");

			// One row for each vegetable, youngest at the back. Carrots, wheat and beetroots are vanilla's.
			server.runCommand("fill -9 -61 -5 13 -61 0 minecraft:farmland[moisture=7]");

			List<Vegetable> vegetables = ModPlants.VEGETABLES.stream().filter(vegetable -> !vegetable.growsInWater()).toList();

			for (int i = 0; i < vegetables.size(); i++) {
				for (int stage = 0; stage < AGES.length; stage++) {
					set(server, i * 2 - 9, -60, stage - 4, id(vegetables.get(i).crop()) + "[age=" + AGES[stage] + "]");
				}
			}

			for (int stage = 0; stage < AGES.length; stage++) {
				set(server, 9, -60, stage - 4, "minecraft:carrots[age=" + AGES[stage] + "]");
				set(server, 11, -60, stage - 4, "minecraft:wheat[age=" + AGES[stage] + "]");
				set(server, 13, -60, stage - 4, "minecraft:beetroots[age=" + stage + "]");
			}

			PlateScreenshotTest.view(context, world, "-4.5 -58.1 1.3 180 45", "crops_1");
			PlateScreenshotTest.view(context, world, "3.5 -58.1 1.3 180 45", "crops_2");

			PlateScreenshotTest.view(context, world, "9.5 -58.1 1.3 180 45", "crops_3");

			// Wild plants among vanilla's flowers and grass.
			server.runCommand("fill -9 -61 -5 13 -61 0 minecraft:grass_block");
			server.runCommand("fill -9 -60 -5 13 -59 0 minecraft:air");
			String[] vanilla = {"short_grass", "poppy", "fern", "sweet_berry_bush[age=3]", "short_grass", "oxeye_daisy"};

			for (int i = 0; i < vegetables.size(); i++) {
				Vegetable vegetable = vegetables.get(i);
				set(server, i * 2 - 6, -60, -2, id(vegetable.wild()));
				set(server, i * 2 - 5, -60, -3, id(vegetable.wild()));
				set(server, i * 2 - 6, -60, -4, "minecraft:" + vanilla[i % vanilla.length]);
			}

			server.runCommand("kill @e[type=item]");

			PlateScreenshotTest.view(context, world, "0.5 -58.2 3.2 180 22", "wild_plants_1");
			PlateScreenshotTest.view(context, world, "9.5 -58.2 3.2 180 22", "wild_plants_2");
			rice(context, world, server);

			// For each fruit: vanilla's leaves, bare, flowering, ripe, then the sapling next to vanilla's.
			server.runCommand("fill -9 -60 -5 9 -59 0 minecraft:air");

			for (int i = 0; i < ModPlants.FRUITS.size(); i++) {
				Fruit fruit = ModPlants.FRUITS.get(i);
				int x = i * 2 - 5;
				set(server, x, -57, -3, id(fruit.treeLeaves()) + "[persistent=true]");

				for (int age = 0; age <= 2; age++) {
					set(server, x, -58 - age, -3, id(fruit.leaves()) + "[persistent=true,age=" + age + "]");
				}

				set(server, x, -60, -1, id(fruit.sapling()));
				set(server, x + 1, -60, -1, id(fruit.treeSapling()));
			}

			server.runCommand("kill @e[type=item]");

			PlateScreenshotTest.view(context, world, "-1.5 -58.6 3.6 180 14", "fruit_leaves_1");
			PlateScreenshotTest.view(context, world, "4.5 -58.6 3.6 180 14", "fruit_leaves_2");

			// In pots, next to vanilla's.
			server.runCommand("fill -9 -60 -5 9 -57 0 minecraft:air");

			for (int i = 0; i < ModPlants.FRUITS.size(); i++) {
				Fruit fruit = ModPlants.FRUITS.get(i);
				set(server, i - 2, -60, -1, id(fruit.pottedSapling()));
				set(server, i - 2, -60, -2, "minecraft:potted_" + BuiltInRegistries.BLOCK.getKey(fruit.treeSapling()).getPath());
			}

			PlateScreenshotTest.view(context, world, "1.5 -58.2 2.4 180 38", "potted_saplings");

			// One grown tree of each kind.
			server.runCommand("fill -9 -60 -5 9 -57 0 minecraft:air");

			for (int i = 0; i < ModPlants.FRUITS.size(); i++) {
				Fruit fruit = ModPlants.FRUITS.get(i);
				String tree = "place feature " + fruit.tree().identifier() + " " + (i % 3 * 12 - 12) + " -60 " + (-10 - i / 3 * 14);
				server.runCommand(tree);
			}

			PlateScreenshotTest.view(context, world, "0.5 -54.0 10 180 5", "fruit_trees_1");
			PlateScreenshotTest.view(context, world, "0.5 -54.0 -14 180 5", "fruit_trees_2");
			PlateScreenshotTest.view(context, world, "12.5 -56.0 -33 0 0", "fruit_trees_3");
		}
	}

	/** Four stages of rice in a paddy, wild rice at the shore, and the same from under the water. */
	private static void rice(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		String crop = "jehomestead:rice_crop";
		String wild = "jehomestead:wild_rice";
		server.runCommand("fill -9 -60 -5 9 -59 0 minecraft:air");
		server.runCommand("fill -9 -61 -5 9 -61 0 minecraft:grass_block");
		server.runCommand("fill -4 -62 -4 4 -62 -1 minecraft:dirt");
		server.runCommand("fill -4 -61 -4 4 -61 -1 minecraft:water");

		for (int stage = 0; stage < AGES.length; stage++) {
			for (int z = -4; z < -1; z++) {
				tall(server, stage - 4, z, crop, ",age=" + AGES[stage], AGES[stage] > 1);
			}
		}

		for (int[] spot : new int[][] {{1, -4}, {2, -4}, {2, -3}, {4, -4}, {4, -3}, {4, -1}, {3, -2}}) {
			tall(server, spot[0], spot[1], wild, "", true);
		}

		server.runCommand("kill @e[type=item]");
		PlateScreenshotTest.view(context, world, "0.5 -59.4 3.0 180 28", "rice");
		PlateScreenshotTest.view(context, world, "-1.5 -59.2 0.6 180 42", "rice_paddy");
		PlateScreenshotTest.view(context, world, "0.6 -62.2 -1.4 120 8", "rice_under_water");
		server.runCommand("fill -4 -61 -4 4 -61 -1 minecraft:grass_block");
	}

	private static void tall(TestServerContext server, int x, int z, String block, String state, boolean tall) {
		set(server, x, -61, z, block + "[half=lower,waterlogged=true" + state + "]");

		if (tall) {
			set(server, x, -60, z, block + "[half=upper" + state + "]");
		}
	}

	private static String id(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).toString();
	}

	private static void set(TestServerContext server, int x, int y, int z, String block) {
		server.runCommand("setblock " + x + " " + y + " " + z + " " + block);
	}
}
