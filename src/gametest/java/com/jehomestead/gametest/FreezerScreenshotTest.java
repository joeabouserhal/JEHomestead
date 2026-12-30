package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.client.screen.StorageScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Photographs the chest freezer alone and joined, its moving lid, its screens, and a whole kitchen. */
public class FreezerScreenshotTest implements FabricClientGameTest {
	private static final BlockPos FRONT = new BlockPos(0, -59, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:smooth_stone");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			directions(context, world);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			use(context, world);
		}
	}

	private static void directions(ClientGameTestContext context, TestSingleplayerContext world) {
		place(world, -4, -59, 2, "south", "single");
		place(world, -2, -59, 2, "west", "single");
		place(world, 0, -59, 2, "north", "single");
		place(world, 2, -59, 2, "east", "single");
		// From the front, a chest's left half is on the right.
		place(world, -4, -59, -1, "south", "right");
		place(world, -3, -59, -1, "south", "left");
		place(world, -1, -59, -1, "north", "left");
		place(world, 0, -59, -1, "north", "right");
		place(world, 2, -59, -1, "west", "right");
		place(world, 2, -59, 0, "west", "left");
		PlateScreenshotTest.view(context, world, "-0.5 -56.4 6.6 180 34", "freezer_directions");
		lids(world, true);
		PlateScreenshotTest.view(context, world, "-0.5 -56.4 6.6 180 34", "freezer_directions_open");
		PlateScreenshotTest.view(context, world, "-3.2 -57.5 1.6 175 45", "freezer_close_open");
		lids(world, false);
		// One picture while they swing shut.
		context.waitTicks(4);
		context.takeScreenshot(TestScreenshotOptions.of("freezer_lid_moving").disableCounterPrefix().withSize(1280, 720));
		PlateScreenshotTest.view(context, world, "-3.2 -57.5 1.6 175 45", "freezer_close");
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}

	/** Everything together, around a corner. */
	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -5 -60 -3 4 -60 4 minecraft:spruce_planks");
		server.runCommand("fill -5 -59 -3 4 -56 -3 minecraft:white_terracotta");
		server.runCommand("fill -5 -59 -3 -5 -56 4 minecraft:white_terracotta");
		FurnitureScreenshotTest.fridge(world, -4, -59, -2, "south", false);
		List<String> back = List.of("counter_with_doors", "counter_with_drawers", "counter", "counter_with_drawers");

		for (int i = 0; i < back.size(); i++) {
			FurnitureScreenshotTest.set(world, i - 3, -59, -2, "oak_" + back.get(i), "south", i == 2 ? null : false);
		}

		place(world, 1, -59, -2, "south", "right");
		place(world, 2, -59, -2, "south", "left");
		FurnitureScreenshotTest.set(world, -4, -59, 0, "oak_counter_with_drawers", "east", false);
		FurnitureScreenshotTest.set(world, -4, -59, -1, "oak_counter", "east", null);
		place(world, -4, -59, 1, "east", "single");
		server.runCommand("setblock -1 -58 -2 jehomestead:blender[facing=south]");
		server.runCommand("setblock -3 -58 -2 jehomestead:cutting_board[facing=south]");
		server.runCommand("setblock 0 -58 -2 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		server.runCommand("setblock -4 -58 0 jehomestead:plate[facing=east]{food:{id:\"jehomestead:hamburger\",count:1}}");
		PlateScreenshotTest.view(context, world, "1.6 -57.4 3.0 155 24", "kitchen_complete");
		lids(world, true);
		PlateScreenshotTest.view(context, world, "2.2 -57.6 1.4 160 32", "kitchen_freezer_open");
		server.runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}

	/** Places two with real clicks, and looks into one and into both. */
	private static void use(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("item replace entity @p hotbar.0 with jehomestead:chest_freezer 2");
		server.runCommand("tp @p 0.5 -59 2.2 180 45");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		context.waitTicks(3);
		context.takeScreenshot("freezer_in_hand");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		screen(context, server, "screen_freezer", 27);
		server.runCommand("tp @p 1.5 -59 2.2 180 45");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		screen(context, server, "screen_large_freezer", 54);
	}

	private static void screen(ClientGameTestContext context, TestServerContext server, String name, int slots) {
		for (boolean filled : new boolean[] {false, true}) {
			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(StorageScreen.class);
			context.waitTicks(12);
			checkLid(server, true);

			if (filled) {
				server.runOnServer(minecraft -> {
					var menu = minecraft.getPlayerList().getPlayers().getFirst().containerMenu;

					for (int slot = 0; slot < slots; slot += 2) {
						var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(
								FurnitureScreenshotTest.FOODS.get(slot % FurnitureScreenshotTest.FOODS.size())));
						menu.getSlot(slot).set(new ItemStack(item, slot % 3 == 0 ? 1 : Math.min(16, item.getDefaultMaxStackSize())));
					}
				});
				FurnitureScreenshotTest.pointAtSlot(context, 13);
				context.waitTicks(3);
			}

			context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
			context.waitTick();
			context.takeScreenshot(filled ? name : name + "_empty");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(12);
			checkLid(server, false);
		}
	}

	private static void checkLid(TestServerContext server, boolean open) {
		server.runOnServer(minecraft -> {
			if (ChestBlockEntity.getOpenCount(minecraft.overworld(), FRONT) > 0 != open) {
				throw new AssertionError("The freezer should be " + (open ? "open" : "closed"));
			}
		});
	}

	private static void place(TestSingleplayerContext world, int x, int y, int z, String facing, String type) {
		world.getServer().runCommand("setblock " + x + " " + y + " " + z + " jehomestead:chest_freezer[facing=" + facing + ",type=" + type + "] strict");
	}

	/** Opens or closes every lid, as if a player were looking inside. */
	private static void lids(TestSingleplayerContext world, boolean open) {
		world.getServer().runOnServer(minecraft -> BlockPos.betweenClosed(-9, -59, -9, 9, -59, 9).forEach(pos -> {
			if (minecraft.overworld().getBlockState(pos).is(ModBlocks.FREEZER)) {
				minecraft.overworld().blockEvent(pos.immutable(), ModBlocks.FREEZER, ChestBlock.EVENT_SET_OPEN_COUNT, open ? 1 : 0);
			}
		}));
	}
}
