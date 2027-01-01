package com.jehomestead.gametest;

import com.mojang.blaze3d.platform.InputConstants;

import com.jehomestead.block.GlassCutterMenu;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.client.screen.GlassCutterScreen;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Pictures of the glass cutter and its menu, which is used with real clicks. */
public class GlassCutterScreenshotTest implements FabricClientGameTest {
	private static final int HOTBAR = 2 + 27;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			block(context, world);
			menu(context, world);
			FurnitureScreenshotTest.creativeMenus(context, world);
			GuidebookScreenshots.windows(context, world);
		}
	}

	/** Next to vanilla's workstations, from all sides. */
	private static void block(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode spectator @p");
		context.getInput().pressKey(options -> options.keyToggleGui);
		server.runCommand("fill -6 -60 -6 6 -60 4 minecraft:oak_planks");
		server.runCommand("setblock -2 -59 -2 minecraft:stonecutter[facing=south]");
		server.runCommand("setblock -1 -59 -2 jehomestead:glass_cutter[facing=south]");
		server.runCommand("setblock 0 -59 -2 minecraft:cartography_table");
		server.runCommand("setblock 1 -59 -2 minecraft:loom[facing=south]");
		PlateScreenshotTest.view(context, world, "0.0 -57.9 1.2 180 32", "cutter_row");
		server.runCommand("fill -2 -59 -2 1 -59 -2 minecraft:air");
		server.runCommand("setblock -2 -59 -2 jehomestead:glass_cutter[facing=south]");
		server.runCommand("setblock 0 -59 -2 jehomestead:glass_cutter[facing=west]");
		server.runCommand("setblock 2 -59 -2 jehomestead:glass_cutter[facing=north]");
		PlateScreenshotTest.view(context, world, "0.5 -57.9 1.0 180 32", "cutter_sides");
		server.runCommand("fill -2 -59 -2 2 -59 -2 minecraft:air");
		context.getInput().pressKey(options -> options.keyToggleGui);
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @p");
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:glass_cutter[facing=south]");
		server.runCommand("tp @p 0.5 -59 1.9 180 45");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:glass_pane 12");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:light_blue_stained_glass_pane 20");
		server.runCommand("item replace entity @p hotbar.2 with minecraft:red_stained_glass_pane 5");
		server.runCommand("item replace entity @p hotbar.8 with jehomestead:glass_cutter");
		context.waitTicks(20);
		context.takeScreenshot("cutter_hotbar");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(GlassCutterScreen.class);
		shoot(context, 5, -20, "cutter_menu_empty");

		quickMove(context, HOTBAR);
		click(context, button(2)[0], button(2)[1]);
		shoot(context, 5, -20, "cutter_menu_gothic");
		// Everything in one click. The design stays for the next color.
		quickMove(context, GlassCutterMenu.RESULT);
		quickMove(context, HOTBAR + 1);
		shoot(context, button(4)[0], button(4)[1], "cutter_menu_next_color");

		for (WindowDesign design : WindowDesign.values()) {
			int[] button = button(design.ordinal());
			click(context, button[0], button[1]);
			shoot(context, 5, -20, "cutter_menu_" + design.getSerializedName() + "_blue");
		}

		quickMove(context, GlassCutterMenu.RESULT);
		quickMove(context, HOTBAR + 2);
		shoot(context, 5, -20, "cutter_menu_rose_red");

		// Gold without a nugget, then every trim with one, on a glass block.
		server.runCommand("item replace entity @p hotbar.3 with minecraft:yellow_stained_glass 9");
		quickMove(context, GlassCutterMenu.GLASS);
		context.waitTicks(4);
		quickMove(context, HOTBAR + 3);
		click(context, trim(Trim.GOLD)[0], trim(Trim.GOLD)[1]);
		shoot(context, 144, 55, "cutter_menu_missing");
		server.runCommand("give @p minecraft:gold_nugget 3");
		server.runCommand("give @p minecraft:copper_nugget 3");
		context.waitTicks(4);

		for (Trim trim : Trim.values()) {
			click(context, trim(trim)[0], trim(trim)[1]);
			shoot(context, trim(trim)[0], trim(trim)[1], "cutter_menu_trim_" + trim.id());
			click(context, 144, 55);
			quickMove(context, 10);
			shoot(context, 5, -20, "cutter_menu_took_" + trim.id());
			server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().containerMenu.setCarried(ItemStack.EMPTY));
			context.waitTicks(3);
		}

		context.setScreen(() -> null);
		context.waitTicks(5);
		server.runCommand("setblock 0 -59 0 minecraft:air");
		Item gothic = Windows.of(Windows.Shape.PANE, WindowDesign.GOTHIC).getFirst().block().asItem();
		server.runOnServer(minecraft -> {
			var inventory = minecraft.getPlayerList().getPlayers().getFirst().getInventory();
			int windows = inventory.countItem(gothic);

			if (windows != 12) {
				throw new AssertionError("Expected 12 Gothic windows, got " + windows);
			}
		});
	}

	/** The middle of a design's button. The menu is 20 pixels higher than the inventory. */
	private static int[] button(int design) {
		return new int[] {60 + design % 3 * 16 + 8, 17 + design / 3 * 18 + 9 - 10};
	}

	private static int[] trim(Trim trim) {
		return new int[] {44 + trim.ordinal() * 16 + 8, 59 + 9 - 10};
	}

	private static void click(ClientGameTestContext context, int x, int y) {
		KitchenScreenshotTest.point(context, x, y);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(4);
	}

	/** What a shift-click does. The clicks of these tests can't have a key held down. */
	private static void quickMove(ClientGameTestContext context, int slot) {
		context.runOnClient(minecraft -> minecraft.gameMode.handleContainerInput(
				minecraft.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, minecraft.player));
		context.waitTicks(4);
	}

	private static void shoot(ClientGameTestContext context, int x, int y, String name) {
		KitchenScreenshotTest.point(context, x, y);
		context.waitTicks(3);
		context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot(name);
	}
}
