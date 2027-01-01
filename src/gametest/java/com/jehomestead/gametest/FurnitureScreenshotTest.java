package com.jehomestead.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.CabinetBlock;
import com.jehomestead.block.CabinetBlockEntity;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.client.screen.StorageScreen;
import com.jehomestead.item.ModCreativeTabs;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Photographs the furniture in every wood, and opens it with real clicks. */
public class FurnitureScreenshotTest implements FabricClientGameTest {
	private static final BlockPos FRONT = new BlockPos(0, -59, 0);
	private static final List<String> KINDS = List.of("counter", "counter_with_drawers", "counter_with_doors");
	static final List<String> FOODS = List.of("minecraft:apple", "jehomestead:pizza", "minecraft:bread", "jehomestead:cheese",
			"minecraft:carrot", "jehomestead:orange_juice", "minecraft:egg", "jehomestead:tomato", "minecraft:cooked_beef");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:smooth_stone");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			fridges(context, world);
			woods(context, world);
			directions(context, world);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			useStorage(context, world);
			useFridge(context, world);
			screens(context, world);
			items(context, world);
			creativeMenus(context, world);
		}
	}

	private static void fridges(ClientGameTestContext context, TestSingleplayerContext world) {
		List<String> directions = List.of("south", "west", "north", "east");

		for (boolean open : new boolean[] {false, true}) {
			for (int i = 0; i < 4; i++) {
				fridge(world, i * 2 - 2, -59, 1, directions.get(i), open);
			}

			PlateScreenshotTest.view(context, world, "2.0 -57.2 6.0 180 14", open ? "fridge_directions_open" : "fridge_directions");
			clear(world);
		}

		world.getServer().runCommand("fill -4 -59 -3 4 -56 -3 minecraft:white_terracotta");
		set(world, -1, -59, -2, "oak_counter_with_drawers", "south", false);
		set(world, -2, -59, -2, "oak_counter_with_doors", "south", false);
		set(world, 1, -59, -2, "oak_counter", "south", null);
		set(world, 2, -59, -2, "oak_counter_with_drawers", "south", false);
		world.getServer().runCommand("setblock 1 -58 -2 jehomestead:blender[facing=south]");
		world.getServer().runCommand("setblock -1 -58 -2 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");

		for (boolean open : new boolean[] {false, true}) {
			fridge(world, 0, -59, -2, "south", open);
			PlateScreenshotTest.view(context, world, "1.6 -58.6 1.4 155 14", open ? "fridge_kitchen_open" : "fridge_kitchen");
			PlateScreenshotTest.view(context, world, "-0.4 -58.8 0.9 200 18", open ? "fridge_close_open" : "fridge_close");
		}

		clear(world);
	}

	static void fridge(TestSingleplayerContext world, int x, int y, int z, String facing, boolean open) {
		for (String half : List.of("lower", "upper")) {
			// Without updates, because the first half would not stay alone.
			world.getServer().runCommand("setblock " + x + " " + (half.equals("lower") ? y : y + 1) + " " + z
					+ " jehomestead:fridge[facing=" + facing + ",half=" + half + ",open=" + open + "] strict");
		}
	}

	/** Places a fridge, opens it by its upper half, and looks at its screen without and with food. */
	private static void useFridge(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("setblock 0 -59 0 minecraft:air");
		server.runCommand("item replace entity @p hotbar.0 with jehomestead:fridge");
		server.runCommand("tp @p 0.5 -59 2.2 180 45");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		context.waitTicks(3);
		context.takeScreenshot("fridge_in_hand");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		checkOpen(server, false);
		server.runCommand("tp @p 0.5 -59 2.2 180 5");
		context.waitTicks(5);

		for (boolean filled : new boolean[] {false, true}) {
			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(StorageScreen.class);
			context.waitTicks(5);
			checkOpen(server, true);

			if (filled) {
				for (int slot = 0; slot < 54; slot += 2) {
					server.runCommand("item replace block 0 -59 0 container." + slot + " with " + FOODS.get(slot % FOODS.size()) + (slot % 3 == 0 ? " 1" : " 16"));
				}

				pointAtSlot(context, 22);
				context.waitTicks(3);
			}

			context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
			context.waitTick();
			context.takeScreenshot(filled ? "screen_fridge" : "screen_fridge_empty");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			checkOpen(server, false);
		}

		server.runCommand("fill 0 -59 0 0 -58 0 minecraft:air");
		server.runCommand("kill @e[type=item]");
	}

	/** Three kinds above each other, closed and open. */
	private static void woods(ClientGameTestContext context, TestSingleplayerContext world) {
		for (boolean open : new boolean[] {false, true}) {
			for (int i = 0; i < Counters.ALL.size(); i++) {
				String wood = Counters.ALL.get(i).wood().name();
				set(world, i - 6, -57, 0, wood + "_counter", "south", null);
				set(world, i - 6, -58, 0, wood + "_counter_with_drawers", "south", open);
				set(world, i - 6, -59, 0, wood + "_counter_with_doors", "south", open);
			}

			PlateScreenshotTest.view(context, world, "0.5 -58.6 7.2 180 6", open ? "counter_woods_open" : "counter_woods");
			PlateScreenshotTest.view(context, world, "-3.5 -57.8 3.4 180 18", open ? "counter_woods_open_left" : "counter_woods_left");
			PlateScreenshotTest.view(context, world, "4.5 -57.8 3.4 180 18", open ? "counter_woods_open_right" : "counter_woods_right");
		}

		clear(world);
	}

	private static void directions(ClientGameTestContext context, TestSingleplayerContext world) {
		List<String> directions = List.of("south", "west", "north", "east");

		for (int i = 0; i < 4; i++) {
			set(world, i * 2 - 3, -59, 0, "oak_counter", directions.get(i), null);
			set(world, i * 2 - 3, -59, -2, "oak_counter_with_drawers", directions.get(i), true);
			set(world, i * 2 - 3, -59, -4, "oak_counter_with_doors", directions.get(i), true);
		}

		PlateScreenshotTest.view(context, world, "0.5 -56.6 4.0 180 38", "counter_directions");
		clear(world);

		for (int i = 0; i < 3; i++) {
			set(world, i - 1, -59, 0, "oak_" + KINDS.get(i), "south", i == 0 ? null : false);
			set(world, i - 1, -59, -3, "spruce_" + KINDS.get(i), "south", i == 0 ? null : true);
		}

		PlateScreenshotTest.view(context, world, "0.5 -58.9 2.6 180 24", "counter_close");
		PlateScreenshotTest.view(context, world, "0.9 -58.4 0.3 170 40", "counter_close_open");
		clear(world);
	}

	/** A row around a corner, with things on it. */
	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -3 4 -56 -3 minecraft:white_terracotta");
		server.runCommand("fill -4 -59 -3 -4 -56 3 minecraft:white_terracotta");
		List<String> back = List.of("counter", "counter_with_drawers", "counter_with_doors", "counter", "counter_with_drawers", "counter_with_doors", "counter");

		for (int i = 0; i < back.size(); i++) {
			set(world, i - 3, -59, -2, "oak_" + back.get(i), "south", i == 0 || i == 3 || i == 6 ? null : i == 4);
		}

		for (int i = 0; i < 3; i++) {
			set(world, -3, -59, i - 1, "oak_" + KINDS.get(2 - i), "east", i == 2 ? null : i == 0);
		}

		server.runCommand("setblock 0 -58 -2 jehomestead:blender[facing=south]");
		server.runCommand("setblock -2 -58 -2 jehomestead:cutting_board[facing=south]");
		server.runCommand("setblock 1 -58 -2 jehomestead:plate[facing=south]{food:{id:\"jehomestead:pizza\",count:1}}");
		server.runCommand("setblock -3 -58 0 jehomestead:plate[facing=east]{food:{id:\"jehomestead:hamburger\",count:1}}");
		PlateScreenshotTest.view(context, world, "1.2 -58.2 2.4 160 28", "counter_kitchen");
		clear(world);
	}

	/** Clicks on the counters, and checks that they open, close and stay closed. */
	private static void useStorage(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("tp @p 0.5 -59 2.2 180 45");

		for (String kind : KINDS.subList(1, 3)) {
			server.runCommand("setblock 0 -59 0 minecraft:air");
			server.runCommand("setblock 0 -59 -1 minecraft:stone");
			server.runCommand("item replace entity @p hotbar.0 with jehomestead:oak_" + kind);
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
			checkOpen(server, false);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(StorageScreen.class);
			context.waitTicks(5);
			checkOpen(server, true);
			context.takeScreenshot(kind + "_screen_empty");
			// Like a player, because the server only hears about it this way.
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			checkOpen(server, false);
		}
	}

	/** Both screens in every wood, with food in them and the mouse on a slot. */
	private static void screens(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();

		for (int slot = 0; slot < FOODS.size(); slot++) {
			server.runCommand("item replace entity @p hotbar." + slot + " with " + FOODS.get(slot));
		}

		for (Counters.Counter counter : Counters.ALL) {
			for (Function<Counters.Counter, Block> kind : List.<Function<Counters.Counter, Block>>of(Counters.Counter::drawers, Counters.Counter::doors)) {
				String name = BuiltInRegistries.BLOCK.getKey(kind.apply(counter)).getPath();
				server.runCommand("setblock 0 -59 0 jehomestead:" + name + "[facing=south]");

				for (int slot = 0; slot < 27; slot += 2) {
					server.runCommand("item replace block 0 -59 0 container." + slot + " with " + FOODS.get(slot % FOODS.size()) + (slot % 3 == 0 ? " 1" : " 16"));
				}

				server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst()
						.openMenu((CabinetBlockEntity) minecraft.overworld().getBlockEntity(FRONT)));
				context.waitForScreen(StorageScreen.class);
				pointAtSlot(context, 13);
				context.waitTicks(3);
				// Messages about new recipes would cover the right door.
				context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
				context.waitTick();
				context.takeScreenshot("screen_" + name);
				context.getInput().pressKey(options -> options.keyInventory);
				context.waitTicks(2);
			}
		}
	}

	static void pointAtSlot(ClientGameTestContext context, int index) {
		double[] cursor = context.computeOnClient(minecraft -> {
			StorageScreen screen = (StorageScreen) minecraft.gui.screen();
			double scale = minecraft.getWindow().getGuiScale();

			for (var child : screen.children()) {
				if (child instanceof SlotGroup group) {
					for (SlotWidget slot : group.children()) {
						if (slot.slot().index == index) {
							return new double[] {(slot.getX() + 9) * scale, (slot.getY() + 9) * scale};
						}
					}
				}
			}

			throw new AssertionError("Slot " + index + " is not shown");
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
	}

	/** Every counter as an item. */
	private static void items(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		List<Block> blocks = Counters.blocks().toList();

		for (int i = 0; i < 36; i++) {
			server.runCommand("item replace entity @p " + (i < 9 ? "hotbar." + i : "inventory." + (i - 9)) + " with "
					+ BuiltInRegistries.BLOCK.getKey(blocks.get(i)));
		}

		context.waitTicks(5);
		context.getInput().setCursorPos(5, 5);
		context.getInput().pressKey(InputConstants.KEY_E);
		context.waitTicks(5);
		context.takeScreenshot("counter_items");
		context.setScreen(() -> null);
		server.runCommand("clear @p");
	}

	/** Every item of the mod is in one of the two menus, and only once. */
	static void creativeMenus(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode creative @p");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(CreativeModeInventoryScreen.class);
		List<Item> shown = new ArrayList<>();

		for (ResourceKey<CreativeModeTab> key : List.of(ModCreativeTabs.FOODS, ModCreativeTabs.FURNITURE, ModCreativeTabs.WINDOWS)) {
			context.runOnClient(minecraft -> {
				CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(key);
				CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) minecraft.gui.screen();
				screen.switchToPage(screen.getPage(tab));
				screen.setSelectedTab(tab);
				tab.getDisplayItems().forEach(stack -> shown.add(stack.getItem()));
				minecraft.gui.toastManager().clear();
			});
			context.waitTicks(3);
			context.takeScreenshot("creative_" + key.identifier().getPath());
		}

		List<Item> all = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(JEHomestead.MOD_ID)).toList();

		// One counter comes with every stone too, and a lamp and a clear window and glass block of each design with the other trims.
		int trimmed = (1 + WindowDesign.values().length * Windows.Shape.values().length) * (Trim.values().length - 1);

		if (shown.size() != all.size() + Countertop.stones().count() + trimmed || !shown.containsAll(all)) {
			throw new AssertionError("The creative menus show " + shown.size() + " of " + all.size() + " items");
		}

		context.setScreen(() -> null);
	}

	static void set(TestSingleplayerContext world, int x, int y, int z, String block, String facing, Boolean open) {
		world.getServer().runCommand("setblock " + x + " " + y + " " + z + " jehomestead:" + block + "[facing=" + facing + (open == null ? "" : ",open=" + open) + "]");
	}

	private static void clear(TestSingleplayerContext world) {
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}

	private static void checkOpen(TestServerContext server, boolean open) {
		server.runOnServer(minecraft -> {
			if (minecraft.overworld().getBlockState(FRONT).getValue(CabinetBlock.OPEN) != open) {
				throw new AssertionError("The counter should be " + (open ? "open" : "closed"));
			}
		});
	}
}
