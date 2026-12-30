package com.jeconfections;

import com.jeconfections.block.ModBlocks;
import com.jeconfections.guide.GuidebookPayload;
import com.jeconfections.item.ModCreativeTabs;
import com.jeconfections.item.ModItems;
import com.jeconfections.plant.ModPlants;
import com.jeconfections.recipe.ModRecipes;
import com.jeconfections.worldgen.ModChestLoot;
import com.jeconfections.worldgen.ModWorldGen;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JEConfections implements ModInitializer {
	public static final String MOD_ID = "jeconfections";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModItems.initialize();
		ModBlocks.initialize();
		ModRecipes.initialize();
		ModPlants.initialize();
		ModWorldGen.initialize();
		ModChestLoot.initialize();
		ModCreativeTabs.initialize();
		GuidebookPayload.initialize();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
