package com.jeconfections.client.datagen;

import com.jeconfections.block.ModBlocks;
import com.jeconfections.item.ModItems;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.world.level.block.Blocks;

public class ModModelProvider extends FabricModelProvider {
	public ModModelProvider(FabricPackOutput output) {
		super(output);
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators generators) {
		// The model itself is made in Blockbench: tools/plate.bbmodel
		generators.createNonTemplateHorizontalBlock(ModBlocks.PLATE);
		// The food is drawn by FoodRenderer. These only give the breaking particles.
		generators.createParticleOnlyBlock(ModBlocks.PLACED_BOWL, Blocks.OAK_PLANKS);
		generators.createParticleOnlyBlock(ModBlocks.PLACED_JAR, Blocks.GLASS);
	}

	@Override
	public void generateItemModels(ItemModelGenerators generators) {
		ModItems.ALL.forEach(item -> generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM));
	}
}
