package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.Counters;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;
import com.jehomestead.client.screen.StorageScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Pictures of pantries, range hoods, drinks racks and utensil rails, and of a kitchen with all of them. */
public class FullKitchenScreenshotTest implements FabricClientGameTest {
	private static final List<String> SIDES = List.of("south", "west", "north", "east");
	private static final List<String> DRINKS = List.of("jehomestead:orange_juice", "jehomestead:banana_smoothie", "minecraft:honey_bottle",
			"jehomestead:plum_jam", "jehomestead:limonada", "jehomestead:sweet_berry_jam");
	private static final List<String> UTENSILS = List.of("jehomestead:knife", "minecraft:iron_shovel", "minecraft:carrot", "minecraft:lantern");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			server.runCommand("fill -12 -60 -9 12 -60 9 minecraft:stone_bricks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			pantries(context, world);
			wall(context, world);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			screens(context, world);
			clicks(context, world);
			workbench(context, world);
		}
	}

	private static void pantries(ClientGameTestContext context, TestSingleplayerContext world) {
		for (int i = 0; i < 13; i++) {
			pantry(world, i - 6, 0, Counters.ALL.get(i).wood().name(), "south", i % 4 == 2);
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.6 6.4 180 6", "pantries");
		clear(world);

		for (int i = 0; i < 8; i++) {
			pantry(world, i * 2 - 7, 0, "oak", SIDES.get(i % 4), i > 3);
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.8 6.0 180 16", "pantry_directions");
		clear(world);

		for (boolean open : new boolean[] {false, true}) {
			pantry(world, 0, 0, "spruce", "south", open);
			PlateScreenshotTest.view(context, world, "1.9 -58.4 2.6 146 14", open ? "pantry_close_open" : "pantry_close");
		}

		clear(world);
	}

	private static void pantry(TestSingleplayerContext world, int x, int z, String wood, String facing, boolean open) {
		for (String half : List.of("lower", "upper")) {
			world.getServer().runCommand("setblock " + x + " " + (half.equals("lower") ? -59 : -58) + " " + z
					+ " jehomestead:" + wood + "_pantry[facing=" + facing + ",half=" + half + ",open=" + open + "] strict");
		}
	}

	private static void wall(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -7 -59 -3 7 -56 -3 minecraft:white_terracotta");

		for (int i = 0; i < 13; i++) {
			String wood = Counters.ALL.get(i).wood().name();
			rack(server, i % 7 - 3, i < 7 ? -57 : -58, -2, wood, i == 2 || i == 9 ? 6 : i % 3);
		}

		PlateScreenshotTest.view(context, world, "0.5 -58.5 2.6 180 0", "racks");
		PlateScreenshotTest.view(context, world, "-0.1 -57.9 -0.2 165 14", "racks_close");
		clear(world);
		server.runCommand("fill -7 -59 -3 7 -56 -3 minecraft:white_terracotta");
		rail(server, -2, -57, -2, List.of());
		rail(server, -1, -57, -2, UTENSILS);
		rail(server, 0, -57, -2, List.of("minecraft:iron_sword", "minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_hoe"));
		rail(server, 1, -57, -2, List.of("minecraft:bread", "jehomestead:tomato", "minecraft:bucket", "minecraft:shears"));
		rail(server, 2, -57, -2, List.of("minecraft:oak_planks", "jehomestead:plate", "minecraft:iron_spear", "minecraft:bow"));
		PlateScreenshotTest.view(context, world, "0.5 -58.3 1.2 180 0", "rails");
		PlateScreenshotTest.view(context, world, "0.6 -57.4 -0.4 150 18", "rails_close");
		clear(world);
		server.runCommand("fill -7 -59 -3 7 -56 -3 minecraft:white_terracotta");

		for (int i = 0; i < 4; i++) {
			server.runCommand("setblock " + (i * 2 - 3) + " -57 -1 jehomestead:range_hood[facing=" + SIDES.get(i) + ",lit=" + (i != 1) + "]");
		}

		PlateScreenshotTest.view(context, world, "0.5 -57.6 3.0 180 8", "hoods");
		PlateScreenshotTest.view(context, world, "-1.4 -59.4 1.4 150 -24", "hoods_below");
		PlateScreenshotTest.view(context, world, "-1.9 -57.0 1.0 155 26", "hoods_close");
		clear(world);
	}

	private static void rack(TestServerContext server, int x, int y, int z, String wood, int drinks) {
		server.runCommand("setblock " + x + " " + y + " " + z + " jehomestead:" + wood + "_drinks_rack[facing=south]");

		for (int place = 0; place < drinks; place++) {
			server.runCommand("item replace block " + x + " " + y + " " + z + " container." + place + " with " + DRINKS.get(place));
		}
	}

	private static void rail(TestServerContext server, int x, int y, int z, List<String> items) {
		server.runCommand("setblock " + x + " " + y + " " + z + " jehomestead:utensil_rail[facing=south]");

		for (int place = 0; place < items.size(); place++) {
			server.runCommand("item replace block " + x + " " + y + " " + z + " container." + place + " with " + items.get(place));
		}
	}

	private static void stove(TestServerContext server, int x) {
		server.runCommand("setblock " + x + " -59 -3 jehomestead:stove[facing=south]");

		for (int burner = 0; burner < 4; burner++) {
			server.runCommand("item replace block " + x + " -59 -3 container." + burner + " with minecraft:beef 16");
		}

		server.runCommand("item replace block " + x + " -59 -3 container.4 with minecraft:coal 4");
	}

	/** With a stove that burns under its hood, and then next to one without a hood, which smokes. */
	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -7 -60 -4 7 -60 5 minecraft:spruce_planks");
		server.runCommand("fill -7 -59 -4 7 -56 -4 minecraft:white_terracotta");
		server.runCommand("fill -4 -59 -3 4 -59 -3 jehomestead:oak_counter_with_drawers[facing=south,top=smooth_quartz]");
		stove(server, -1);
		server.runCommand("setblock 2 -59 -3 jehomestead:bakers_oven[facing=south]");
		server.runCommand("setblock 0 -59 -3 jehomestead:oak_sink[facing=south,top=smooth_quartz]");
		server.runCommand("setblock 4 -59 -3 jehomestead:oak_counter_with_doors[facing=south,top=smooth_quartz]");
		pantry(world, -5, -3, "oak", "south", false);
		FurnitureScreenshotTest.fridge(world, 5, -59, -3, "south", false);

		for (int x : new int[] {-4, -3, 3, 4}) {
			server.runCommand("setblock " + x + " -57 -3 jehomestead:oak_wall_cabinet[facing=south]");
		}

		server.runCommand("setblock -1 -57 -3 jehomestead:range_hood[facing=south]");
		server.runCommand("setblock 2 -57 -3 jehomestead:range_hood[facing=south]");
		rack(server, -2, -57, -3, "oak", 6);
		rail(server, 0, -57, -3, UTENSILS);
		rail(server, 1, -57, -3, List.of("minecraft:iron_sword", "jehomestead:tomato", "minecraft:iron_axe", "jehomestead:corn"));
		context.waitTicks(60);
		PlateScreenshotTest.view(context, world, "0.5 -58.0 2.4 180 6", "full_kitchen");
		PlateScreenshotTest.view(context, world, "-3.4 -58.0 0.2 216 6", "full_kitchen_left");
		PlateScreenshotTest.view(context, world, "2.9 -58.2 -0.3 150 4", "full_kitchen_right");
		clear(world);
		server.runCommand("setblock -1 -57 -3 jehomestead:range_hood[facing=south]");
		stove(server, -1);
		stove(server, 1);
		context.waitTicks(80);
		PlateScreenshotTest.view(context, world, "0.5 -58.4 1.0 180 6", "hood_smoke");
		clear(world);
		server.runCommand("fill -12 -60 -9 12 -60 9 minecraft:stone_bricks");
	}

	/** A pantry in two woods, without an upgrade, and with the first and the last one. */
	private static void screens(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("clear @p");

		for (String wood : List.of("oak", "warped")) {
			for (String tier : List.of("none", "iron", "netherite")) {
				pantry(world, 0, 0, wood, "south", false);

				if (!tier.equals("none")) {
					server.runCommand("data merge block 0 -59 0 {storage_tier:\"" + tier + "\"}");
				}

				for (int slot = 0; slot < 54; slot += 4) {
					server.runCommand("item replace block 0 -59 0 container." + slot + " with " + DRINKS.get(slot / 4 % 6));
				}

				use(context, world, "0.5 -59 2.2 180 5");
				context.waitForScreen(StorageScreen.class);
				context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
				context.waitTicks(3);
				context.takeScreenshot("screen_pantry_" + wood + "_" + tier);
				context.setScreen(() -> null);
				context.waitTicks(5);
				clear(world);
			}
		}
	}

	/** Places everything by hand, and uses single places. */
	private static void clicks(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -3 -59 -2 3 -56 -2 minecraft:white_terracotta");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:cherry_drinks_rack");
		use(context, world, "0.5 -59 1.2 180 -8");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:cherry_juice 2");
		use(context, world, "0.5 -59 1.2 180 -11");
		use(context, world, "0.5 -59 1.2 172 0");
		context.takeScreenshot("rack_after_clicks");
		server.runCommand("setblock 0 -58 -1 minecraft:air");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:utensil_rail");
		use(context, world, "0.5 -59 1.2 180 -8");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:knife");
		use(context, world, "0.5 -59 1.2 176 -5");
		context.takeScreenshot("rail_after_clicks");
		server.runCommand("setblock 0 -58 -1 minecraft:air");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:range_hood");
		use(context, world, "0.5 -59 1.2 180 -8");
		server.runCommand("clear @p");
		use(context, world, "0.5 -59 1.2 180 -4");
		context.takeScreenshot("hood_after_clicks");
		clear(world);
	}

	private static void use(ClientGameTestContext context, TestSingleplayerContext world, String position) {
		world.getServer().runCommand("tp @p " + position);
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
	}

	private static void workbench(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock 0 -59 0 jehomestead:furniture_workbench[facing=south]");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:oak_planks 16");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:chest 2");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:iron_ingot 9");
		server.runCommand("item replace entity @p hotbar.3 with minecraft:oak_trapdoor 2");
		use(context, world, "0.5 -59 1.9 180 45");
		context.waitForScreen(FurnitureWorkbenchScreen.class);

		for (int tab = 0; tab < 5; tab++) {
			DiningScreenshotTest.click(context, -15, 4 + 27 * tab + 13);
			DiningScreenshotTest.shoot(context, 5, -20, "kitchen_workbench_tab_" + tab);
		}

		DiningScreenshotTest.click(context, -15, 4 + 27 + 13);
		DiningScreenshotTest.click(context, 8 + 7 * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
		DiningScreenshotTest.shoot(context, 5, -20, "kitchen_workbench_pantry");
		DiningScreenshotTest.click(context, -15, 4 + 27 * 2 + 13);

		for (int piece = 1; piece < 4; piece++) {
			DiningScreenshotTest.click(context, 8 + piece * 16 + 8, FurnitureWorkbenchScreen.PIECES_Y + 9);
			DiningScreenshotTest.shoot(context, 5, -20, "kitchen_workbench_wall_" + piece);
		}

		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -12 -59 -9 12 -55 9 minecraft:air strict");
		world.getServer().runCommand("kill @e[type=item]");
	}
}
