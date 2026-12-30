package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.Chests;
import com.jehomestead.block.StorageTier;
import com.jehomestead.client.screen.StorageScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Upgrades storage with real keys, and photographs the screens of upgraded furniture. */
public class StorageUpgradeScreenshotTest implements FabricClientGameTest {
	/** The name of the pictures, and the block. */
	private static final List<List<String>> FURNITURE = List.of(
			List.of("drawers", "jehomestead:oak_counter_with_drawers[facing=south]"),
			List.of("shelves", "jehomestead:spruce_counter_with_doors[facing=south,top=polished_andesite]"),
			List.of("cabinet", "jehomestead:cherry_wall_cabinet[facing=south]"),
			List.of("fridge", "jehomestead:fridge[facing=south,half=lower]"),
			List.of("freezer", "jehomestead:chest_freezer[facing=south]"));

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:smooth_stone");
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @p");
			server.runCommand("tp @p 0.5 -59 2.2 180 40");
			use(context, server);
			item(context, server);

			for (List<String> furniture : FURNITURE) {
				for (Chests.Chest chest : Chests.ALL) {
					screen(context, server, furniture, chest.tier());
				}
			}
		}
	}

	/** A double chest from vanilla's to netherite, and the messages when it doesn't work. */
	private static void use(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("setblock 0 -59 0 minecraft:chest[facing=south,type=right] strict");
		server.runCommand("setblock 1 -59 0 minecraft:chest[facing=south,type=left] strict");
		server.runCommand("item replace block 1 -59 0 container.26 with minecraft:diamond 5");

		for (int i = 0; i < Chests.ALL.size(); i++) {
			server.runCommand("item replace entity @p hotbar." + i + " with " + BuiltInRegistries.ITEM.getKey(Chests.ALL.get(i).upgrade()) + " " + (i == 0 ? 3 : 2));
		}

		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		click(context, 1);
		context.takeScreenshot(TestScreenshotOptions.of("upgrade_refused").disableCounterPrefix());
		check(server, "minecraft:chest");

		for (int i = 0; i < Chests.ALL.size(); i++) {
			click(context, i);
			check(server, BuiltInRegistries.BLOCK.getKey(Chests.ALL.get(i).block()).toString());
			context.takeScreenshot(TestScreenshotOptions.of("upgrade_" + Chests.ALL.get(i).tier().getSerializedName()).disableCounterPrefix());
		}

		context.getInput().releaseKey(options -> options.keyShift);
		server.runOnServer(minecraft -> {
			var inventory = minecraft.getPlayerList().getPlayers().getFirst().getInventory();
			TierChestScreenshotTest.check(inventory.countItem(Chests.of(StorageTier.IRON).upgrade()) == 1, "One iron upgrade should be left");
			TierChestScreenshotTest.check(inventory.countItem(Chests.of(StorageTier.NETHERITE).upgrade()) == 0, "The netherite upgrades should be used up");
		});
		server.runCommand("clear @p");
		server.runCommand("fill 0 -59 0 1 -59 0 minecraft:air strict");
	}

	private static void click(ClientGameTestContext context, int slot) {
		context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
	}

	private static void check(TestServerContext server, String block) {
		server.runOnServer(minecraft -> {
			for (BlockPos half : List.of(new BlockPos(0, -59, 0), new BlockPos(1, -59, 0))) {
				String there = BuiltInRegistries.BLOCK.getKey(minecraft.overworld().getBlockState(half).getBlock()).toString();
				TierChestScreenshotTest.check(there.equals(block), "There should be " + block + ", not " + there);
			}
		});
	}

	/** The tooltip of furniture that was broken. */
	private static void item(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("item replace entity @p container.9 with jehomestead:oak_counter_with_drawers[jehomestead:storage_tier=\"diamond\"]");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		KitchenScreenshotTest.point(context, 16, 92);
		context.waitTicks(5);
		context.takeScreenshot(TestScreenshotOptions.of("upgraded_item").disableCounterPrefix());
		context.getInput().pressKey(options -> options.keyInventory);
		server.runCommand("clear @p");
		context.waitTicks(5);
	}

	private static void screen(ClientGameTestContext context, TestServerContext server, List<String> furniture, StorageTier tier) {
		if (furniture.getFirst().equals("fridge")) {
			server.runCommand("setblock 0 -58 0 jehomestead:fridge[facing=south,half=upper] strict");
		}

		server.runCommand("setblock 0 -59 0 " + furniture.get(1) + "{storage_tier:\"" + tier.getSerializedName() + "\"} strict");
		context.waitTicks(5);
		TierChestScreenshotTest.open(context);
		server.runOnServer(minecraft -> {
			var menu = minecraft.getPlayerList().getPlayers().getFirst().containerMenu;

			for (int slot = 0; slot < menu.slots.size() - 36; slot++) {
				var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(FurnitureScreenshotTest.FOODS.get(slot % FurnitureScreenshotTest.FOODS.size())));
				menu.getSlot(slot).set(slot % 5 == 3 ? ItemStack.EMPTY : new ItemStack(item, Math.min(slot + 1, item.getDefaultMaxStackSize())));
			}
		});
		context.waitTicks(3);
		String picture = "upgraded_" + furniture.getFirst() + "_" + tier.getSerializedName();
		TierChestScreenshotTest.sizes(context, picture, "");

		if (context.computeOnClient(minecraft -> !((StorageScreen) minecraft.gui.screen()).extraAreas().isEmpty())) {
			TierChestScreenshotTest.scrollToEnd(context);
			context.takeScreenshot(TestScreenshotOptions.of(picture + "_end").disableCounterPrefix());
			int last = context.computeOnClient(minecraft -> ((StorageScreen) minecraft.gui.screen()).getMenu().getSlotCount() - 1);
			// Fails when the last slot isn't shown.
			FurnitureScreenshotTest.pointAtSlot(context, last);
		}

		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(8);
		// Without this, everything inside drops.
		server.runCommand("data modify block 0 -59 0 Items set value []");
		server.runCommand("fill 0 -59 0 0 -58 0 minecraft:air strict");
	}
}
