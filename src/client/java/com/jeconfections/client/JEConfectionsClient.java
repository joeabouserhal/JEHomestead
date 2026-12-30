package com.jeconfections.client;

import java.util.List;

import com.jeconfections.JEConfections;
import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.client.render.FoodRenderState;
import com.jeconfections.client.render.FoodRenderer;
import com.jeconfections.plant.Fruit;
import com.jeconfections.plant.ModPlants;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Blocks;

public class JEConfectionsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		foodRenderer("plate", "plated", 1);
		// The board is as high as the plate's hollow, so the same models fit on both.
		foodRenderer("cutting_board", "plated", 1);
		foodRenderer("placed_food", "placed", 0);
		leafColors();
	}

	/** Renderers are looked up by the id of their block entity type. */
	private static void foodRenderer(String blockEntity, String folder, float surface) {
		BlockEntityRendererProvider<FoodBlockEntity, FoodRenderState> renderer = context -> new FoodRenderer(context, folder, surface);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEConfections.id(blockEntity), renderer);
	}

	/** The same colors as the vanilla leaves that the fruit grows on. Cherry leaves have none. */
	private static void leafColors() {
		for (Fruit fruit : ModPlants.FRUITS) {
			if (fruit.treeLeaves() == Blocks.BIRCH_LEAVES) {
				BlockColorRegistry.register(List.of(BlockTintSources.constant(-8345771)), fruit.leaves());
			} else if (fruit.treeLeaves() != Blocks.CHERRY_LEAVES) {
				BlockColorRegistry.register(List.of(BlockTintSources.foliage()), fruit.leaves());
			}
		}
	}
}
