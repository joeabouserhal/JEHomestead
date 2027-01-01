package com.jehomestead.gametest;

import java.util.List;
import java.util.function.ToIntFunction;

import com.jehomestead.block.Counters;
import com.jehomestead.block.Dining;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.client.guide.GuidebookScreen;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.ModPlants;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** Reads the guidebook: every food and plant has a page, clicks turn to the right one, and it opens where it was closed. */
final class GuidebookScreenshots {
	private GuidebookScreenshots() {
	}

	static void take(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		context.setScreen(() -> null);
		server.runCommand("clear @p");
		server.runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
		server.runCommand("item replace entity @p weapon.mainhand with jehomestead:guidebook");
		context.waitTicks(10);
		open(context);
		context.takeScreenshot("guidebook_contents");

		context.runOnClient(minecraft -> {
			for (Item item : ModItems.ALL) {
				check(book(minecraft).book().pageOf(item) > 0, item + " has no page");
			}

			ModPlants.VEGETABLES.forEach(plant -> check(book(minecraft).book().pageOf(plant.seeds()) > 0, plant.name() + " has no page"));
			ModPlants.FRUITS.forEach(plant -> check(book(minecraft).book().pageOf(plant.sapling().asItem()) > 0, plant.name() + " has no page"));
		});

		// The first chapter's first picture, then the chapter itself.
		click(context, 40, 48);
		int index = context.computeOnClient(minecraft -> book(minecraft).page());
		check(index == 1, "the first chapter should be on page 1, not " + index);
		context.takeScreenshot("guidebook_crafting");
		click(context, 40, 48);
		int recipe = context.computeOnClient(minecraft -> book(minecraft).page());
		check(recipe > 1, "clicking an item should turn to its recipe");

		// Out of the way of the pages.
		context.getInput().setCursorPos(5, 5);

		for (Item item : List.of(ModItems.HAMBURGER, ModItems.SALMON_ROLL, ModItems.FRIED_EGG, ModItems.BACON, ModItems.BANANA_SMOOTHIE,
				ModItems.MIXED_FRUIT_SMOOTHIE, ModItems.TOMATO, ModItems.CUCUMBER, ModItems.RICE, ModItems.PEAR, Items.APPLE)) {
			show(context, book -> book.book().pageOf(item));
			context.takeScreenshot("guidebook_" + item.toString().split(":")[1]);
		}

		for (Block counter : List.of(Counters.ALL.getFirst().plain(), Counters.ALL.getFirst().doors(), ModBlocks.FRIDGE, ModBlocks.FREEZER, Counters.ALL.getFirst().pantry(), ModBlocks.RANGE_HOOD)) {
			show(context, book -> book.book().pageOf(counter.asItem()));
			context.takeScreenshot("guidebook_" + BuiltInRegistries.BLOCK.getKey(counter).getPath());
		}

		// The chapter about storage comes right before the windows, and how to use the furniture right before that.
		int windows = context.computeOnClient(minecraft -> book(minecraft).book().pageOf(Windows.of(WindowDesign.values()[0]).getFirst().block().asItem()));

		for (int page = windows - 6; page < windows; page++) {
			int shown = page;
			show(context, book -> shown);
			context.takeScreenshot("guidebook_storage_" + (page - windows + 7));
		}

		int pages = context.computeOnClient(minecraft -> book(minecraft).book().pages().size());

		for (int page = pages - 17; page < pages; page++) {
			int shown = page;
			show(context, book -> shown);
			context.takeScreenshot("guidebook_page_" + (page + 1));
		}

		context.setScreen(() -> null);
		context.waitTicks(5);
		open(context);
		int reopened = context.computeOnClient(minecraft -> book(minecraft).page());
		check(reopened == pages - 1, "the book should open on page " + (pages - 1) + ", not " + reopened);
		click(context, 40, 20);
		check(context.computeOnClient(minecraft -> book(minecraft).page()) == 0, "Contents should turn to the first page");
		context.setScreen(() -> null);
	}

	/** The chapter about baking. */
	static void baking(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("setblock 0 -59 0 minecraft:air");
		world.getServer().runCommand("clear @p");
		world.getServer().runCommand("item replace entity @p weapon.mainhand with jehomestead:guidebook");
		context.waitTicks(10);
		open(context);
		context.takeScreenshot("guidebook_contents_baking");
		context.runOnClient(minecraft -> ModItems.ALL.forEach(item -> check(book(minecraft).book().pageOf(item) > 0, item + " has no page")));

		for (Item item : List.of(Items.BREAD, Items.CAKE, Items.PUMPKIN_PIE, ModItems.APPLE_PIE_SLICE)) {
			show(context, book -> book.book().pageOf(item));
			context.takeScreenshot("guidebook_baking_" + BuiltInRegistries.ITEM.getKey(item).getPath());
		}

		// These come right before the first recipe.
		List<String> about = List.of("display", "slices", "oven");

		for (int i = 0; i < about.size(); i++) {
			int before = i + 1;
			show(context, book -> book.book().pageOf(ModItems.BURGER_BUN) - before);
			context.takeScreenshot("guidebook_" + about.get(i));
		}

		context.setScreen(() -> null);
	}

	/** The chapter about furniture. */
	static void furniture(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("item replace entity @p weapon.mainhand with jehomestead:guidebook");
		context.waitTicks(10);
		open(context);
		context.takeScreenshot("guidebook_contents_furniture");
		context.runOnClient(minecraft -> Furniture.PIECES.stream().flatMap(piece -> piece.makes().stream()).forEach(make ->
				check(book(minecraft).book().pageOf(make.item().asItem()) > 0, make + " has no page")));

		for (Item item : List.of(Dining.ALL.getFirst().table().asItem(), Counters.ALL.getFirst().sink().asItem(), ModBlocks.PENDANT_LAMP_ITEM, Tableware.WOODEN.getFirst().tray().asItem(), ModBlocks.FRIDGE_ITEM, ModBlocks.FURNITURE_WORKBENCH_ITEM)) {
			show(context, book -> book.book().pageOf(item));
			context.takeScreenshot("guidebook_" + BuiltInRegistries.ITEM.getKey(item).getPath());
		}

		show(context, book -> book.book().pageOf(Tableware.WOODEN.getFirst().tray().asItem()) + 1);
		context.takeScreenshot("guidebook_countertops");
		show(context, book -> book.book().pageOf(Tableware.WOODEN.getFirst().tray().asItem()) + 2);
		context.takeScreenshot("guidebook_tableware");

		context.setScreen(() -> null);
	}

	/** The chapter about windows. */
	static void windows(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("item replace entity @p weapon.mainhand with jehomestead:guidebook");
		context.waitTicks(10);
		open(context);
		context.runOnClient(minecraft -> Windows.ALL.forEach(window ->
				check(book(minecraft).book().pageOf(window.block().asItem()) > 0, window.block() + " has no page")));

		for (WindowDesign design : List.of(WindowDesign.GRID, WindowDesign.ROSE)) {
			show(context, book -> book.book().pageOf(Windows.of(design).getFirst().block().asItem()));
			context.takeScreenshot("guidebook_windows_" + design.getSerializedName());
		}

		context.setScreen(() -> null);
	}

	static void open(ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(GuidebookScreen.class);
		context.waitTicks(3);
	}

	static void show(ClientGameTestContext context, ToIntFunction<GuidebookScreen> page) {
		context.runOnClient(minecraft -> book(minecraft).showPage(page.applyAsInt(book(minecraft))));
		context.waitTick();
	}

	/** Clicks a point measured from the top left of the book. */
	private static void click(ClientGameTestContext context, int x, int y) {
		double[] cursor = context.computeOnClient(minecraft -> {
			double scale = minecraft.getWindow().getGuiScale();
			int left = (minecraft.getWindow().getGuiScaledWidth() - 192) / 2;
			return new double[] {(left + x) * scale, (2 + y) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static GuidebookScreen book(Minecraft minecraft) {
		return (GuidebookScreen) minecraft.gui.screen();
	}

	static void check(boolean right, String problem) {
		if (!right) {
			throw new AssertionError(problem);
		}
	}
}
