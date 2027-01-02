package com.jehomestead.item;

import java.util.Arrays;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Chests;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.Dining;
import com.jehomestead.block.Icons;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.TrayBlock;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.picture.PictureFrames;
import com.jehomestead.plant.ModPlants;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	/** Foods and plants. */
	public static final String TITLE_KEY = "itemGroup.jehomestead.foods";
	public static final ResourceKey<CreativeModeTab> FOODS =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, JEHomestead.id("foods"));
	/** Furniture, tools and decoration. */
	public static final String FURNITURE_TITLE_KEY = "itemGroup.jehomestead.furniture";
	public static final ResourceKey<CreativeModeTab> FURNITURE =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, JEHomestead.id("furniture"));
	/** The glass cutter, and windows and glass blocks in every design and color. */
	public static final String WINDOWS_TITLE_KEY = "itemGroup.jehomestead.windows";
	public static final ResourceKey<CreativeModeTab> WINDOWS =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, JEHomestead.id("windows"));

	private ModCreativeTabs() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FOODS, FabricCreativeModeTab.builder()
				.title(Component.translatable(TITLE_KEY))
				.icon(() -> new ItemStack(ModItems.FRIED_EGG_SANDWICH))
				.displayItems((parameters, output) -> {
					ModItems.ALL.forEach(output::accept);
					ModPlants.VEGETABLES.forEach(vegetable -> output.accept(vegetable.seeds()));
					output.accept(ModPlants.VANILLA_BEANS);
					ModPlants.FRUITS.forEach(fruit -> output.accept(fruit.sapling()));
					ModPlants.FRUITS.forEach(fruit -> output.accept(fruit.leaves()));
				})
				.build());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FURNITURE, FabricCreativeModeTab.builder()
				.title(Component.translatable(FURNITURE_TITLE_KEY))
				.icon(() -> new ItemStack(Counters.ALL.getFirst().drawers()))
				.displayItems((parameters, output) -> {
					output.accept(ModBlocks.FURNITURE_WORKBENCH_ITEM);
					output.accept(ModItems.KNIFE);
					output.accept(ModBlocks.CUTTING_BOARD_ITEM);
					output.accept(ModBlocks.BLENDER_ITEM);
					output.accept(ModBlocks.STOVE_ITEM);
					output.accept(ModBlocks.BAKERS_OVEN_ITEM);
					output.accept(ModBlocks.COOKING_STATION_ITEM);
					output.accept(ModBlocks.FRIDGE_ITEM);
					output.accept(ModBlocks.FREEZER_ITEM);
					output.accept(ModBlocks.RANGE_HOOD_ITEM);
					output.accept(ModBlocks.UTENSIL_RAIL_ITEM);
					Dining.blocks().forEach(output::accept);
					Counters.blocks().forEach(output::accept);
					Counters.wallCabinets().forEach(output::accept);
					Counters.pantries().forEach(output::accept);
					Counters.drinksRacks().forEach(output::accept);
					Counters.displayCases().forEach(output::accept);
					Arrays.stream(Trim.values()).forEach(trim -> output.accept(trim.on(new ItemStack(ModBlocks.PENDANT_LAMP_ITEM), PendantLampBlock.TRIM)));
					Curtains.blocks().forEach(output::accept);
					PictureFrames.ALL.forEach(frame -> output.accept(frame.item()));
					Icons.blocks().forEach(output::accept);
					Icons.ALL.forEach(icon -> output.accept(icon.small()));
					output.accept(ModBlocks.CHURCH_CANDLE_ITEM);
					output.accept(ModBlocks.CAKE_STAND_ITEM);
					output.accept(ModBlocks.BREAD_BASKET_ITEM);
					Chests.blocks().forEach(output::accept);
					Chests.ALL.forEach(chest -> output.accept(chest.upgrade()));
					Tableware.WOODEN.forEach(wooden -> output.accept(wooden.tray()));
					Tableware.blocks().filter(block -> !(block instanceof TrayBlock)).forEach(output::accept);
					// Every stone once. The workbench is free in creative mode and makes all others.
					Countertop.stones().forEach(top -> output.accept(top.on(new ItemStack(Counters.ALL.getFirst().plain()))));
				})
				.build());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, WINDOWS, FabricCreativeModeTab.builder()
				.title(Component.translatable(WINDOWS_TITLE_KEY))
				.icon(() -> new ItemStack(Windows.ALL.getFirst().block()))
				.displayItems((parameters, output) -> {
					output.accept(ModBlocks.GLASS_CUTTER_ITEM);

					for (Windows.Shape shape : Windows.Shape.values()) {
						Windows.ALL.stream().filter(window -> window.shape() == shape).forEach(window -> output.accept(window.block()));
					}

					// Every other trim once in each design. The cutter needs no nuggets in creative mode and makes all others.
					for (Windows.Shape shape : Windows.Shape.values()) {
						for (Trim trim : Trim.values()) {
							if (trim != Trim.BLACK) {
								Arrays.stream(WindowDesign.values()).forEach(design -> output.accept(Windows.of(shape, design).getFirst().with(trim)));
							}
						}
					}
				})
				.build());
	}
}
