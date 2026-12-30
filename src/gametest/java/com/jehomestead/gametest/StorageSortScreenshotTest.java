package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.client.screen.StorageScreen;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Clicks the sort button of every kind of storage, and reads the guidebook. */
public class StorageSortScreenshotTest implements FabricClientGameTest {
	/** The name of the pictures, the block, and what is saved in it. */
	private static final List<List<String>> STORAGE = List.of(
			List.of("drawers", "jehomestead:mangrove_counter_with_drawers[facing=south]", ""),
			List.of("shelves", "jehomestead:dark_oak_counter_with_doors[facing=south]", ""),
			List.of("cabinet", "jehomestead:birch_wall_cabinet[facing=south]", "{storage_tier:\"gold\"}"),
			List.of("fridge", "jehomestead:fridge[facing=south,half=lower]", ""),
			List.of("freezer", "jehomestead:chest_freezer[facing=south]", "{storage_tier:\"diamond\"}"),
			List.of("chest", "jehomestead:iron_chest[facing=south]", ""),
			List.of("netherite_chest", "jehomestead:netherite_chest[facing=south]", ""));

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:smooth_stone");
			server.runCommand("time set noon");
			server.runCommand("tp @p 0.5 -59 2.2 180 40");

			for (List<String> storage : STORAGE) {
				sort(context, server, storage);
			}

			GuidebookScreenshots.take(context, world);
		}
	}

	private static void sort(ClientGameTestContext context, TestServerContext server, List<String> storage) {
		if (storage.getFirst().equals("fridge")) {
			server.runCommand("setblock 0 -58 0 jehomestead:fridge[facing=south,half=upper] strict");
		}

		server.runCommand("setblock 0 -59 0 " + storage.get(1) + storage.get(2) + " strict");
		context.waitTicks(5);
		TierChestScreenshotTest.open(context);
		server.runOnServer(minecraft -> {
			var menu = minecraft.getPlayerList().getPlayers().getFirst().containerMenu;

			for (int slot = 0; slot < menu.slots.size() - 36; slot++) {
				var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(FurnitureScreenshotTest.FOODS.get(slot * 4 % FurnitureScreenshotTest.FOODS.size())));
				menu.getSlot(slot).set(slot % 3 == 1 ? ItemStack.EMPTY : new ItemStack(item, Math.min(slot % 11 + 1, item.getDefaultMaxStackSize())));
			}
		});
		context.waitTicks(3);
		context.takeScreenshot(TestScreenshotOptions.of("sort_" + storage.getFirst() + "_before").disableCounterPrefix());
		double[] button = context.computeOnClient(minecraft -> {
			var area = ((StorageScreen) minecraft.gui.screen()).extraAreas().getFirst();
			double scale = minecraft.getWindow().getGuiScale();
			return new double[] {(area.getX() + area.getWidth() / 2.0) * scale, (area.getY() + area.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(button[0], button[1]);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(15);
		// With the button lit and its name shown.
		context.takeScreenshot(TestScreenshotOptions.of("sort_" + storage.getFirst() + "_hover").disableCounterPrefix());
		context.getInput().setCursorPos(5, 5);
		context.waitTicks(2);
		TierChestScreenshotTest.sizes(context, "sort_" + storage.getFirst(), "");
		server.runOnServer(minecraft -> {
			var menu = minecraft.getPlayerList().getPlayers().getFirst().containerMenu;
			boolean empty = false;

			for (int slot = 0; slot < menu.slots.size() - 36; slot++) {
				TierChestScreenshotTest.check(!empty || !menu.getSlot(slot).hasItem(), "There should be no gaps in " + storage.getFirst());
				empty |= !menu.getSlot(slot).hasItem();
			}

			TierChestScreenshotTest.check(empty, "The stacks should be merged in " + storage.getFirst());
		});
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(8);
		// Without this, everything inside drops.
		server.runCommand("data modify block 0 -59 0 Items set value []");
		server.runCommand("fill 0 -59 0 0 -58 0 minecraft:air strict");
	}
}
