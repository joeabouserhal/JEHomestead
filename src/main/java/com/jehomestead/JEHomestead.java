package com.jehomestead;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.guide.GuidebookPayload;
import com.jehomestead.item.ModCreativeTabs;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.recipe.ModRecipes;
import com.jehomestead.worldgen.ModChestLoot;
import com.jehomestead.worldgen.ModWorldGen;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JEHomestead implements ModInitializer {
	public static final String MOD_ID = "jehomestead";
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
		OldName.initialize();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
