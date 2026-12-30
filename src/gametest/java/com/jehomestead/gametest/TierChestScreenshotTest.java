package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.Chests;
import com.jehomestead.client.screen.StorageScreen;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;

/** Photographs the chests from all sides, closed and open, their icons and their screens, and scrolls with real input. */
public class TierChestScreenshotTest implements FabricClientGameTest {
	private static final List<String> NAMES = List.of("jehomestead:iron_chest", "jehomestead:golden_chest", "jehomestead:diamond_chest", "jehomestead:netherite_chest");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:smooth_stone");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @p");
			context.getInput().pressKey(options -> options.keyToggleGui);
			looks(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			icons(context, server);
			screens(context, world);
		}
	}

	private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
		// Vanilla's chest is at the left, to compare.
		place(world, "minecraft:chest", -5, 0, "south", "single");
		place(world, "minecraft:chest", -5, -3, "south", "single");

		for (int i = 0; i < NAMES.size(); i++) {
			place(world, NAMES.get(i), i * 3 - 3, 0, "south", "single");
			// From the front, a chest's left half is on the right.
			place(world, NAMES.get(i), i * 3 - 3, -3, "south", "right");
			place(world, NAMES.get(i), i * 3 - 2, -3, "south", "left");
		}

		PlateScreenshotTest.view(context, world, "1 -56.6 5.4 180 27", "chests");
		PlateScreenshotTest.view(context, world, "-1.6 -57.9 2.6 172 38", "chests_close");
		PlateScreenshotTest.view(context, world, "4.6 -57.9 2.6 172 38", "chests_close_2");
		PlateScreenshotTest.view(context, world, "1 -56.6 -8.4 0 27", "chests_back");
		lids(world, true);
		PlateScreenshotTest.view(context, world, "1 -56.6 5.4 180 27", "chests_open");
		PlateScreenshotTest.view(context, world, "-1.6 -57.2 -0.6 172 42", "chests_pair_open");
		lids(world, false);
		// One picture while they swing shut.
		context.waitTicks(4);
		context.takeScreenshot(TestScreenshotOptions.of("chests_lid_moving").disableCounterPrefix().withSize(1280, 720));
		PlateScreenshotTest.view(context, world, "-1.6 -57.2 -0.6 172 42", "chests_pair");
		PlateScreenshotTest.view(context, world, "4.4 -57.2 -0.6 172 42", "chests_pair_2");
		// Far away, where the metal would flicker first.
		PlateScreenshotTest.view(context, world, "1 -50 40 180 12", "chests_far");
		world.getServer().runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}

	private static void icons(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("item replace entity @p hotbar.0 with minecraft:chest");

		for (int i = 0; i < NAMES.size(); i++) {
			server.runCommand("item replace entity @p hotbar." + (i + 1) + " with " + NAMES.get(i));
			server.runCommand("item replace entity @p hotbar." + (i + 5) + " with " + BuiltInRegistries.ITEM.getKey(Chests.ALL.get(i).upgrade()));
		}

		server.runCommand("tp @p 0.5 -59 2.2 180 10");
		context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
		context.waitTicks(20);
		context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot("chest_icons");
	}

	private static void screens(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("tp @p 1 -59 2.2 180 45");

		for (int i = 0; i < NAMES.size(); i++) {
			String name = NAMES.get(i).substring(NAMES.get(i).indexOf(':') + 1);

			for (boolean pair : new boolean[] {false, true}) {
				place(world, NAMES.get(i), 0, 0, "south", pair ? "right" : "single");

				if (pair) {
					place(world, NAMES.get(i), 1, 0, "south", "left");
				}

				server.runCommand("tp @p 0.5 -59 2.2 180 40");
				context.waitTicks(5);
				open(context);
				String picture = "screen_" + (pair ? "large_" : "") + name;

				if (i == 0 && !pair) {
					context.takeScreenshot(TestScreenshotOptions.of(picture + "_empty").disableCounterPrefix());
				}

				server.runOnServer(minecraft -> {
					var menu = minecraft.getPlayerList().getPlayers().getFirst().containerMenu;

					for (int slot = 0; slot < menu.slots.size() - 36; slot++) {
						var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(FurnitureScreenshotTest.FOODS.get(slot % FurnitureScreenshotTest.FOODS.size())));
						menu.getSlot(slot).set(slot % 5 == 3 ? ItemStack.EMPTY : new ItemStack(item, Math.min(slot + 1, item.getDefaultMaxStackSize())));
					}
				});
				context.waitTicks(3);
				// The usual window, and a full one at 1920x1080.
				sizes(context, picture, "");
				scrollToEnd(context);
				sizes(context, picture, "_end");

				if (i == 3 && pair) {
					realInput(context, server);
				}

				context.getInput().pressKey(options -> options.keyInventory);
				context.waitTicks(12);
			}
		}
	}

	/** The last row of the largest chest, scrolled into view: shift-click, pick up and put down, and drag the scroll bar. */
	private static void realInput(ClientGameTestContext context, TestServerContext server) {
		int last = 431;
		server.runOnServer(minecraft -> {
			player(minecraft).containerMenu.getSlot(last).set(new ItemStack(Items.DIAMOND, 5));
			player(minecraft).containerMenu.getSlot(last - 1).set(ItemStack.EMPTY);
		});
		// The window was larger for a moment, so the last row is out of view again.
		scrollToEnd(context);
		FurnitureScreenshotTest.pointAtSlot(context, last);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		FurnitureScreenshotTest.pointAtSlot(context, last - 1);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
		server.runOnServer(minecraft -> check(player(minecraft).containerMenu.getSlot(last - 1).getItem().is(Items.DIAMOND), "The diamonds should be one slot to the left"));
		// The test's own clicks never have the shift key with them.
		context.runOnClient(minecraft -> {
			var click = new MouseButtonEvent(minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()), minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()),
					new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
			minecraft.gui.screen().mouseClicked(click, false);
			minecraft.gui.screen().mouseReleased(click);
		});
		context.waitTicks(5);
		server.runOnServer(minecraft -> check(player(minecraft).getInventory().countItem(Items.DIAMOND) == 5, "The diamonds should be in the inventory"));

		// Up to the top with the scroll bar, which must not throw anything away or pick anything up.
		double[] bar = context.computeOnClient(minecraft -> {
			var area = ((StorageScreen) minecraft.gui.screen()).extraAreas().getLast();
			double scale = minecraft.getWindow().getGuiScale();
			return new double[] {(area.getX() + area.getWidth() / 2.0) * scale, (area.getY() + area.getHeight() - 8) * scale, (area.getY() + 4) * scale};
		});
		context.getInput().setCursorPos(bar[0], bar[1]);
		context.waitTick();
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().setCursorPos(bar[0], (bar[1] + bar[2]) / 2);
		context.waitTicks(2);
		context.takeScreenshot(TestScreenshotOptions.of("screen_dragging").disableCounterPrefix());
		context.getInput().setCursorPos(bar[0], bar[2]);
		context.waitTick();
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		// Only works when the first row is shown again.
		FurnitureScreenshotTest.pointAtSlot(context, 0);
	}

	static void scrollToEnd(ClientGameTestContext context) {
		for (int notch = 0; notch < 30; notch++) {
			context.getInput().scroll(-1);
		}

		context.waitTicks(3);
	}

	static void sizes(ClientGameTestContext context, String picture, String suffix) {
		context.takeScreenshot(TestScreenshotOptions.of(picture + suffix).disableCounterPrefix());
		int width = context.computeOnClient(minecraft -> minecraft.getWindow().getWidth());
		int height = context.computeOnClient(minecraft -> minecraft.getWindow().getHeight());
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		context.takeScreenshot(TestScreenshotOptions.of(picture + suffix + "_full").disableCounterPrefix().withSize(1920, 1080));
		// With small pixels everything fits.
		context.runOnClient(minecraft -> minecraft.options.guiScale().set(2));
		context.getInput().resizeWindow(1920, 1079);
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		context.takeScreenshot(TestScreenshotOptions.of(picture + suffix + "_small_scale").disableCounterPrefix().withSize(1920, 1080));
		context.runOnClient(minecraft -> minecraft.options.guiScale().set(0));
		context.getInput().resizeWindow(width, height);
		context.waitTicks(3);
	}

	static void open(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(StorageScreen.class);
		context.waitTicks(12);
		context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
		context.getInput().setCursorPos(5, 5);
		context.waitTick();
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static void place(TestSingleplayerContext world, String block, int x, int z, String facing, String type) {
		world.getServer().runCommand("setblock " + x + " -59 " + z + " " + block + "[facing=" + facing + ",type=" + type + "] strict");
	}

	/** Opens or closes every lid, as if a player were looking inside. */
	private static void lids(TestSingleplayerContext world, boolean open) {
		world.getServer().runOnServer(minecraft -> BlockPos.betweenClosed(-9, -59, -9, 9, -59, 9).forEach(pos -> {
			var block = minecraft.overworld().getBlockState(pos).getBlock();

			if (block instanceof ChestBlock) {
				minecraft.overworld().blockEvent(pos.immutable(), block, ChestBlock.EVENT_SET_OPEN_COUNT, open ? 1 : 0);
			}
		}));
	}
}
