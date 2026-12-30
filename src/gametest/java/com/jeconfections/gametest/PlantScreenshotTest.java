package com.jeconfections.gametest;

import com.jeconfections.plant.Fruit;
import com.jeconfections.plant.ModPlants;
import com.jeconfections.plant.Vegetable;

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
			server.runCommand("fill -9 -61 -5 9 -61 0 minecraft:farmland[moisture=7]");

			for (int i = 0; i < ModPlants.VEGETABLES.size(); i++) {
				for (int stage = 0; stage < AGES.length; stage++) {
					set(server, i * 2 - 9, -60, stage - 4, id(ModPlants.VEGETABLES.get(i).crop()) + "[age=" + AGES[stage] + "]");
				}
			}

			for (int stage = 0; stage < AGES.length; stage++) {
				set(server, 5, -60, stage - 4, "minecraft:carrots[age=" + AGES[stage] + "]");
				set(server, 7, -60, stage - 4, "minecraft:wheat[age=" + AGES[stage] + "]");
				set(server, 9, -60, stage - 4, "minecraft:beetroots[age=" + stage + "]");
			}

			PlateScreenshotTest.view(context, world, "-4.5 -58.1 1.3 180 45", "crops_1");
			PlateScreenshotTest.view(context, world, "4.5 -58.1 1.3 180 45", "crops_2");

			// Wild plants among vanilla's flowers and grass.
			server.runCommand("fill -9 -61 -5 9 -61 0 minecraft:grass_block");
			server.runCommand("fill -9 -60 -5 9 -59 0 minecraft:air");
			String[] vanilla = {"short_grass", "poppy", "fern", "sweet_berry_bush[age=3]", "short_grass", "oxeye_daisy", "azure_bluet"};

			for (int i = 0; i < ModPlants.VEGETABLES.size(); i++) {
				Vegetable vegetable = ModPlants.VEGETABLES.get(i);
				set(server, i * 2 - 6, -60, -2, id(vegetable.wild()));
				set(server, i * 2 - 5, -60, -3, id(vegetable.wild()));
				set(server, i * 2 - 6, -60, -4, "minecraft:" + vanilla[i]);
			}

			server.runCommand("kill @e[type=item]");

			PlateScreenshotTest.view(context, world, "0.5 -58.2 3.2 180 22", "wild_plants");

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

			PlateScreenshotTest.view(context, world, "0.5 -58.6 3.6 180 14", "fruit_leaves");

			// One grown tree of each kind.
			server.runCommand("fill -9 -60 -5 9 -57 0 minecraft:air");

			for (int i = 0; i < ModPlants.FRUITS.size(); i++) {
				Fruit fruit = ModPlants.FRUITS.get(i);
				String tree = "place feature " + fruit.tree().identifier() + " " + (i % 3 * 12 - 12) + " -60 " + (-10 - i / 3 * 14);
				server.runCommand(tree);
			}

			PlateScreenshotTest.view(context, world, "0.5 -54.0 10 180 5", "fruit_trees_1");
			PlateScreenshotTest.view(context, world, "0.5 -54.0 -10 180 5", "fruit_trees_2");
		}
	}

	private static String id(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).toString();
	}

	private static void set(TestServerContext server, int x, int y, int z, String block) {
		server.runCommand("setblock " + x + " " + y + " " + z + " " + block);
	}
}
