package com.jeconfections.item;

import com.jeconfections.JEConfections;
import com.jeconfections.block.Counters;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.plant.ModPlants;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	public static final String TITLE_KEY = "itemGroup.jeconfections.foods";
	public static final ResourceKey<CreativeModeTab> FOODS =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, JEConfections.id("foods"));
	public static final String FURNITURE_TITLE_KEY = "itemGroup.jeconfections.furniture";
	public static final ResourceKey<CreativeModeTab> FURNITURE =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, JEConfections.id("furniture"));

	private ModCreativeTabs() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FOODS, FabricCreativeModeTab.builder()
				.title(Component.translatable(TITLE_KEY))
				.icon(() -> new ItemStack(ModItems.FRIED_EGG_SANDWICH))
				.displayItems((parameters, output) -> {
					output.accept(ModItems.GUIDEBOOK);
					ModItems.ALL.forEach(output::accept);
					output.accept(ModBlocks.PLATE_ITEM);
					output.accept(ModBlocks.CUTTING_BOARD_ITEM);
					output.accept(ModItems.KNIFE);
					output.accept(ModBlocks.BLENDER_ITEM);
					ModPlants.VEGETABLES.forEach(vegetable -> output.accept(vegetable.seeds()));
					ModPlants.FRUITS.forEach(fruit -> output.accept(fruit.sapling()));
					ModPlants.FRUITS.forEach(fruit -> output.accept(fruit.leaves()));
				})
				.build());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FURNITURE, FabricCreativeModeTab.builder()
				.title(Component.translatable(FURNITURE_TITLE_KEY))
				.icon(() -> new ItemStack(Counters.ALL.getFirst().drawers()))
				.displayItems((parameters, output) -> Counters.blocks().forEach(output::accept))
				.build());
	}
}
