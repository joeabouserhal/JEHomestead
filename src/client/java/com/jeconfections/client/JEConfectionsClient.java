package com.jeconfections.client;

import java.util.Arrays;
import java.util.List;

import com.jeconfections.JEConfections;
import com.jeconfections.block.BlenderBlockEntity;
import com.jeconfections.block.BlenderMenu;
import com.jeconfections.block.Counters;
import com.jeconfections.block.StorageMenu;
import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.client.guide.Guidebook;
import com.jeconfections.client.guide.GuidebookScreen;
import com.jeconfections.client.render.BlenderRenderState;
import com.jeconfections.client.render.BlenderRenderer;
import com.jeconfections.client.render.FoodRenderState;
import com.jeconfections.client.render.FoodRenderer;
import com.jeconfections.client.screen.BlenderScreen;
import com.jeconfections.client.screen.StorageScreen;
import com.jeconfections.guide.GuidebookPayload;
import com.jeconfections.plant.Fruit;
import com.jeconfections.plant.ModPlants;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class JEConfectionsClient implements ClientModInitializer {
	private static final MenuScreens.ScreenConstructor<BlenderMenu, BlenderScreen> BLENDER_SCREEN = BlenderScreen::new;
	private static final MenuScreens.ScreenConstructor<StorageMenu, StorageScreen> STORAGE_SCREEN = StorageScreen::new;
	/** The colors that the counters' models are tinted with: none, in the shade, and in a gap. */
	public static final int[] COUNTER_SHADES = {0xFFFFFFFF, 0xFFB4B4B4, 0xFF6A6A6A};

	@Override
	public void onInitializeClient() {
		foodRenderer("plate", "plated", 1);
		// The board is as high as the plate's hollow, so the same models fit on both.
		foodRenderer("cutting_board", "plated", 1);
		foodRenderer("placed_food", "placed", 0);
		BlockEntityRendererProvider<BlenderBlockEntity, BlenderRenderState> blender = BlenderRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEConfections.id("blender"), blender);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEConfections.id("blender"), BLENDER_SCREEN);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEConfections.id("storage"), STORAGE_SCREEN);
		BlockColorRegistry.register(Arrays.stream(COUNTER_SHADES).mapToObj(BlockTintSources::constant).toList(), Counters.blocks().toArray(Block[]::new));
		leafColors();
		ClientPlayNetworking.registerGlobalReceiver(GuidebookPayload.TYPE, (payload, context) ->
				context.client().gui.setScreen(new GuidebookScreen(new Guidebook(context.client().font, context.player().level(), payload.recipes()))));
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
