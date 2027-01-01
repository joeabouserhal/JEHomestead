package com.jehomestead.gametest;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;

import com.jehomestead.block.CookingStationMenu;
import com.jehomestead.client.screen.CookingStationScreen;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BatchRecipe;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.components.inventory.IconRadioButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

/** Photographs cooking stations in a row of counters, cold and burning, and cooks with real clicks. */
@SuppressWarnings("UnstableApiUsage")
public class CookingStationScreenshotTest implements FabricClientGameTest {
	private static final List<BatchRecipe.Tab> TABS = Arrays.stream(BatchRecipe.Tab.values()).filter(tab -> tab.kind == BatchRecipe.Kind.COOKING).toList();

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("fill -9 -60 -9 9 -60 9 minecraft:spruce_planks");
			context.getInput().pressKey(options -> options.keyToggleGui);
			kitchen(context, world);
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("gamemode survival @p");
			menu(context, world);
		}
	}

	private static void kitchen(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("fill -4 -59 -4 4 -55 -4 minecraft:white_terracotta");
		server.runCommand("setblock -2 -59 -3 jehomestead:bakers_oven[facing=south]");
		server.runCommand("setblock -1 -59 -3 jehomestead:cooking_station[facing=south]");
		server.runCommand("setblock 0 -59 -3 jehomestead:oak_counter_with_doors[facing=south]");
		server.runCommand("setblock 1 -59 -3 jehomestead:stove[facing=south]");
		server.runCommand("gamemode spectator @p");
		PlateScreenshotTest.view(context, world, "0.0 -57.9 0.4 180 20", "station_kitchen");
		PlateScreenshotTest.view(context, world, "0.6 -58.6 -1.0 140 38", "station_side");
		server.runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
		server.runCommand("setblock 0 -59 1 jehomestead:cooking_station[facing=south]");
		server.runCommand("setblock 1 -59 0 jehomestead:cooking_station[facing=east]");
		server.runCommand("setblock 0 -59 -1 jehomestead:cooking_station[facing=north]");
		server.runCommand("setblock -1 -59 0 jehomestead:cooking_station[facing=west]");
		PlateScreenshotTest.view(context, world, "0.5 -57.0 0.52 180 90", "station_directions");
		server.runCommand("fill -9 -59 -9 9 -55 9 minecraft:air");
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("setblock 0 -59 0 jehomestead:cooking_station[facing=south]");
		List<String> items = List.of("minecraft:chicken 8", "minecraft:bread 4", "jehomestead:lettuce 3", "jehomestead:cheese 5", "minecraft:bowl 7",
				"minecraft:carrot 4", "minecraft:egg 3", "minecraft:cod 2", "jehomestead:onion 2");

		for (int i = 0; i < items.size(); i++) {
			server.runCommand("item replace entity @p hotbar." + i + " with " + items.get(i));
		}

		server.runCommand("tp @p 0.5 -59 2.0 180 45");
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(CookingStationScreen.class);
		context.waitTicks(3);

		for (BatchRecipe.Tab tab : TABS) {
			openTab(context, tab);
			check(context, menu -> menu.getRecipes().get(menu.getChosen()).value().tab() == tab, tab + " should be open");
			shoot(context, 5, -20, "station_menu_" + tab.getSerializedName());
		}

		openTab(context, BatchRecipe.Tab.SANDWICHES);
		shoot(context, CookingStationScreen.TAB_X + 2 * CookingStationScreen.TAB_DISTANCE + 9, CookingStationScreen.TAB_Y + 9, "station_menu_tab_tooltip");
		choose(context, ModItems.CHEESE_SANDWICH);
		shoot(context, CookingStationScreen.BUTTON_X + 20, CookingStationScreen.BUTTON_Y + 8, "station_menu_button");
		press(context);
		// The most ingredients there are have to fit next to each other. Its tooltips name what will do instead.
		openTab(context, BatchRecipe.Tab.BOWLS);
		choose(context, ModItems.FISH_STEW);
		List<String> tooltip = context.computeOnClient(minecraft -> new ItemStack(ModItems.FISH_STEW).getTooltipLines(Item.TooltipContext.of(minecraft.level), minecraft.player, TooltipFlag.NORMAL)
				.stream().map(Component::getString).toList());
		// Other mods can add lines of their own.
		Checks.check(tooltip.size() > 1 && tooltip.subList(0, 2).equals(List.of("Fish Stew", "Water Breathing (03:00)")), "fish stew should show its buff, not " + tooltip);
		shoot(context, 5, -20, "station_menu_six_ingredients");
		shoot(context, CookingStationScreen.INGREDIENTS_X + 18 + 8, CookingStationScreen.INGREDIENTS_Y + 8, "station_menu_missing");
		shoot(context, CookingStationScreen.BUTTON_X + 20, CookingStationScreen.BUTTON_Y + 8, "station_menu_reason");
		scroll(context);
		openTab(context, BatchRecipe.Tab.BOWLS);
		choose(context, ModItems.CHICKEN_CAESAR_SALAD);
		press(context);
		press(context);
		openTab(context, BatchRecipe.Tab.SIDES);
		choose(context, ModItems.FRIED_EGG);
		press(context);
		context.waitTicks(3);
		String made = context.computeOnClient(minecraft -> Stream.of(ModItems.CHEESE_SANDWICH, ModItems.CHICKEN_CAESAR_SALAD, ModItems.FRIED_EGG, Items.CHICKEN, Items.EGG)
				.map(item -> String.valueOf(minecraft.player.getInventory().countItem(item))).collect(Collectors.joining(" ")));
		Checks.check(made.equals("1 2 1 6 2"), "a sandwich, two salads and an egg should be there at once, not " + made);
		shoot(context, 5, -20, "station_menu_made");
		// With the keyboard, the chosen dish keeps the focus.
		focusRecipe(context);
		context.getInput().pressKey(InputConstants.KEY_DOWN);
		context.waitTicks(2);
		String below = focusedRecipe(context);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(3);
		context.takeScreenshot("station_menu_keyboard");
		Checks.check(below != null && below.equals(focusedRecipe(context)), "the keyboard should stay on " + below);
		check(context, menu -> menu.getRecipes().get(menu.getChosen()).value().result().create().getHoverName().getString().equals(below), below + " should be chosen");
		context.setScreen(() -> null);
	}

	/** With the mouse wheel, the bar and the arrow keys. */
	private static void scroll(ClientGameTestContext context) {
		openTab(context, BatchRecipe.Tab.ICE_CREAM);
		List<String> all = names(context);
		Checks.check(all.size() == 20, "two full rows should show, not " + all.size());
		shoot(context, CookingStationScreen.TAB_X + 30, 50, "station_menu_scroll_top");
		context.getInput().scroll(-1);
		context.waitTicks(2);
		Checks.check(names(context).subList(0, 10).equals(all.subList(10, 20)), "the wheel should move the list by one row");
		context.getInput().scroll(-9);
		context.waitTicks(2);
		List<String> last = names(context);
		Checks.check(last.size() == 17, "the last row should have 7 dishes, not " + (last.size() - 10));
		choose(context, ModItems.BANANA_SPLIT);
		shoot(context, 5, -20, "station_menu_banana_split");
		// The upper end of the bar.
		DiningScreenshotTest.click(context, 170, 41 + 9);
		context.waitTicks(2);
		Checks.check(names(context).equals(all), "the bar should go back to the top");
		focusRecipe(context);

		for (int i = 0; i < 3; i++) {
			context.getInput().pressKey(InputConstants.KEY_DOWN);
			context.waitTicks(2);
		}

		String focused = focusedRecipe(context);
		Checks.check(names(context).equals(last) && last.subList(10, 17).contains(focused), "the keyboard should reach the last row, not " + focused);
	}

	/** Of the dishes that can be seen. */
	private static List<String> names(ClientGameTestContext context) {
		return context.computeOnClient(minecraft -> minecraft.gui.screen().children().stream().filter(IconRadioButton.class::isInstance)
				.map(child -> ((IconRadioButton) child).getMessage().getString()).toList());
	}

	/** The menu is 18 pixels less high than the one that the other tests click in. */
	private static void shoot(ClientGameTestContext context, int x, int y, String name) {
		DiningScreenshotTest.shoot(context, x, y + 9, name);
	}

	/** Presses the tab key until a recipe is chosen. */
	static void focusRecipe(ClientGameTestContext context) {
		for (int i = 0; i < 90 && focusedRecipe(context) == null; i++) {
			context.getInput().pressKey(InputConstants.KEY_TAB);
			context.waitTick();
		}
	}

	/** The name of the recipe that the keyboard is on, or null. */
	static String focusedRecipe(ClientGameTestContext context) {
		return context.computeOnClient(minecraft -> minecraft.gui.screen().getFocused() instanceof IconRadioButton button ? button.getMessage().getString() : null);
	}

	private static void openTab(ClientGameTestContext context, BatchRecipe.Tab tab) {
		DiningScreenshotTest.click(context, CookingStationScreen.TAB_X + TABS.indexOf(tab) * CookingStationScreen.TAB_DISTANCE + 9, CookingStationScreen.TAB_Y + 9 + 9);
		context.waitTicks(3);
	}

	/** Clicks a dish on the open tab. */
	private static void choose(ClientGameTestContext context, Item dish) {
		String name = context.computeOnClient(minecraft -> dish.getDefaultInstance().getHoverName().getString());
		int[] place = context.computeOnClient(minecraft -> minecraft.gui.screen().children().stream()
				.filter(child -> child instanceof IconRadioButton button && button.getMessage().getString().equals(name)).map(child -> (IconRadioButton) child)
				.map(button -> new int[] {button.getX() - (minecraft.gui.screen().width - 176) / 2 + 8, button.getY() - (minecraft.gui.screen().height - 236) / 2 + 9})
				.findFirst().orElseThrow());
		DiningScreenshotTest.click(context, place[0], place[1]);
		context.waitTicks(3);
		check(context, menu -> menu.getRecipes().get(menu.getChosen()).value().result().create().is(dish), dish + " should be chosen");
	}

	private static void press(ClientGameTestContext context) {
		DiningScreenshotTest.click(context, CookingStationScreen.BUTTON_X + 20, CookingStationScreen.BUTTON_Y + 8 + 9);
		context.waitTicks(3);
	}

	private static void check(ClientGameTestContext context, Predicate<CookingStationMenu> fits, String problem) {
		Checks.check(context.computeOnClient(minecraft -> fits.test((CookingStationMenu) minecraft.player.containerMenu)), problem);
	}
}
