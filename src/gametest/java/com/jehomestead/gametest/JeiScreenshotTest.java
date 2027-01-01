package com.jehomestead.gametest;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.CabinetBlockEntity;
import com.jehomestead.block.StoveMenu;
import com.jehomestead.client.screen.BlenderScreen;
import com.jehomestead.client.screen.StorageScreen;
import com.jehomestead.client.screen.BakersOvenScreen;
import com.jehomestead.client.screen.StoveScreen;
import com.jehomestead.item.ModItems;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;

/** Opens the pages in Just Enough Items. JEI is not part of the usual test run, so this only does something when it is added. */
public class JeiScreenshotTest implements FabricClientGameTest {
	private static final BlockPos BLENDER = new BlockPos(0, -59, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!FabricLoader.getInstance().isModLoaded("jei")) {
			return;
		}

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamemode survival @p");
			server.runCommand("fill -4 -60 -4 4 -60 3 minecraft:oak_planks");
			List<String> items = List.of("jehomestead:orange_juice", "jehomestead:mixed_fruit_smoothie", "jehomestead:raw_bacon", "minecraft:porkchop",
					"minecraft:salmon", "jehomestead:carrot_sticks", "jehomestead:salmon_roll",
					"jehomestead:red_rose_glass[block_state={white_frame:\"gold\"}]", "minecraft:blue_stained_glass_pane");
			List<String> furniture = List.of("jehomestead:birch_counter_with_doors", "jehomestead:furniture_workbench", "jehomestead:fridge", "jehomestead:oak_counter[block_state={top:\"granite\"}]", "minecraft:bricks", "jehomestead:red_rimmed_plate", "jehomestead:oak_sink", "jehomestead:birch_wall_cabinet", "jehomestead:pendant_lamp[block_state={trim:\"gold\"}]");

			for (int slot = 0; slot < items.size(); slot++) {
				server.runCommand("item replace entity @p hotbar." + slot + " with " + items.get(slot));
			}

			world.getConnection().waitForChunksRender();
			context.waitTicks(40);
			page(context, 0, InputConstants.KEY_R, "jei_orange_juice");
			page(context, 1, InputConstants.KEY_R, "jei_mixed_fruit_smoothie");
			page(context, 2, InputConstants.KEY_R, "jei_raw_bacon");
			page(context, 3, InputConstants.KEY_U, "jei_uses_of_porkchop");
			page(context, 4, InputConstants.KEY_U, "jei_uses_of_salmon");
			page(context, 5, InputConstants.KEY_R, "jei_carrot_sticks");
			page(context, 6, InputConstants.KEY_R, "jei_salmon_roll");
			page(context, 7, InputConstants.KEY_R, "jei_gold_rose_glass");
			page(context, 8, InputConstants.KEY_U, "jei_uses_of_blue_pane");

			for (int slot = 0; slot < furniture.size(); slot++) {
				server.runCommand("item replace entity @p hotbar." + slot + " with " + furniture.get(slot));
			}

			context.waitTicks(5);
			page(context, 0, InputConstants.KEY_R, "jei_counter_with_doors");
			page(context, 1, InputConstants.KEY_U, "jei_furniture_workbench");
			page(context, 2, InputConstants.KEY_R, "jei_fridge");
			page(context, 3, InputConstants.KEY_R, "jei_granite_counter");
			page(context, 4, InputConstants.KEY_U, "jei_uses_of_bricks");
			page(context, 5, InputConstants.KEY_R, "jei_plate");
			page(context, 6, InputConstants.KEY_R, "jei_sink");
			page(context, 7, InputConstants.KEY_R, "jei_wall_cabinet");
			page(context, 8, InputConstants.KEY_R, "jei_gold_lamp");
			server.runCommand("item replace entity @p hotbar.0 with jehomestead:spruce_pantry");
			server.runCommand("item replace entity @p hotbar.1 with jehomestead:range_hood");
			server.runCommand("item replace entity @p hotbar.2 with jehomestead:icon_of_saint_george");
			server.runCommand("item replace entity @p hotbar.3 with jehomestead:small_icon_of_saint_charbel");
			context.waitTicks(5);
			page(context, 0, InputConstants.KEY_R, "jei_pantry");
			page(context, 1, InputConstants.KEY_R, "jei_range_hood");
			page(context, 2, InputConstants.KEY_R, "jei_icon");
			page(context, 3, InputConstants.KEY_R, "jei_small_icon");
			stove(context, world);
			oven(context, world);
			station(context, world);
			fillFromPage(context, world);
			counter(context, world);
		}
	}

	/** Points at an item in the inventory and presses JEI's key for its recipes or uses. */
	private static void page(ClientGameTestContext context, int hotbarSlot, int key, String name) {
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		KitchenScreenshotTest.point(context, 16 + hotbarSlot * 18, 150);
		context.waitTicks(3);
		context.getInput().pressKey(key);
		context.waitTicks(10);
		context.takeScreenshot(name);
		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	/** What an oven bakes, by clicking the arrow in its menu, and what flour is for. */
	static void oven(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("item replace entity @p hotbar.0 with jehomestead:flour");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:cake");
		server.runCommand("tp @p 0.5 -59 1.7 180 55");
		server.runCommand("setblock 0 -59 0 jehomestead:bakers_oven[facing=south]");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(BakersOvenScreen.class);
		KitchenScreenshotTest.point(context, BakersOvenScreen.ARROW_X + 5, BakersOvenScreen.ARROW_Y + 7 - 35);
		context.waitTicks(5);
		context.takeScreenshot("jei_oven_menu");
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
		context.takeScreenshot("jei_oven");
		context.setScreen(() -> null);
		context.waitTicks(5);
		page(context, 0, InputConstants.KEY_U, "jei_flour");
		page(context, 1, InputConstants.KEY_R, "jei_cake");
	}

	/** What the cooking station makes, and both ways to make a salad. */
	static void station(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		// The server still has the last menu open, and would send the new items to that.
		context.runOnClient(minecraft -> minecraft.player.closeContainer());
		context.waitTicks(5);
		server.runCommand("clear @p");
		server.runCommand("item replace entity @p hotbar.0 with jehomestead:chicken_caesar_salad");
		server.runCommand("item replace entity @p hotbar.1 with jehomestead:cooking_station");
		context.waitTicks(20);
		page(context, 1, InputConstants.KEY_U, "jei_station");
		page(context, 1, InputConstants.KEY_R, "jei_station_recipe");
		page(context, 0, InputConstants.KEY_R, "jei_salad");
	}

	/** The arrows in a stove's menu show what it cooks. */
	static void stove(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("item replace entity @p hotbar.0 with minecraft:beef");
		server.runCommand("tp @p 0.5 -59 1.7 180 55");
		server.runCommand("setblock 0 -59 0 jehomestead:stove[facing=south]");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(StoveScreen.class);
		server.runCommand("item replace block 0 -59 0 container.1 with minecraft:chicken 5");
		server.runCommand("item replace block 0 -59 0 container.4 with minecraft:coal 5");
		KitchenScreenshotTest.point(context, StoveScreen.ARROWS_X + StoveMenu.BURNER_DISTANCE + 5, StoveScreen.ARROWS_Y + 4 - 10);
		context.waitTicks(20);
		context.takeScreenshot("jei_stove_menu");
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
		context.takeScreenshot("jei_stove");
		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	/** JEI's list of items must leave room for the open doors at the sides of the screen. */
	private static void counter(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("setblock 0 -59 0 jehomestead:oak_counter_with_doors[facing=south]");
		world.getServer().runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst()
				.openMenu((CabinetBlockEntity) minecraft.overworld().getBlockEntity(BLENDER)));
		context.waitForScreen(StorageScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("jei_counter");
		context.setScreen(() -> null);
	}

	/** Opens a blender, clicks its arrow to see the drinks, and clicks the + of the Orchard Smoothie. */
	private static void fillFromPage(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("tp @p 0.5 -59 1.7 180 55");
		server.runCommand("setblock 0 -59 0 jehomestead:blender");
		server.runCommand("give @p minecraft:apple 5");
		server.runCommand("give @p jehomestead:pear 2");
		server.runCommand("give @p jehomestead:plum 2");
		server.runCommand("give @p minecraft:glass_bottle 3");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(BlenderScreen.class);
		context.takeScreenshot("jei_blender_menu");
		KitchenScreenshotTest.point(context, BlenderScreen.ARROW_X + 5, BlenderScreen.ARROW_Y + 7 - 10);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
		context.takeScreenshot("jei_all_drinks");
		// JEI lists the two drinks that this fruit is enough for first, so the smoothie is the second one.
		KitchenScreenshotTest.point(context, 162, 175);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitForScreen(BlenderScreen.class);
		context.waitTicks(20);
		context.takeScreenshot("jei_filled_blender");
		context.waitTicks(BlenderBlockEntity.BLENDING_TIME);
		context.takeScreenshot("jei_finished_smoothie");

		server.runOnServer(minecraft -> {
			BlenderBlockEntity blender = (BlenderBlockEntity) minecraft.overworld().getBlockEntity(BLENDER);

			if (!blender.getItem(BlenderBlockEntity.RESULT).is(ModItems.ORCHARD_SMOOTHIE)) {
				throw new AssertionError("Expected an orchard smoothie, got " + blender.getItem(BlenderBlockEntity.RESULT));
			}
		});
	}
}
