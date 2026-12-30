package com.jeconfections.client;

import com.jeconfections.JEConfections;
import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.client.render.FoodRenderState;
import com.jeconfections.client.render.FoodRenderer;

import net.fabricmc.api.ClientModInitializer;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;

public class JEConfectionsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Renderers are looked up by the id of their block entity type.
		BlockEntityRendererProvider<FoodBlockEntity, FoodRenderState> plateRenderer = context -> new FoodRenderer(context, "plated", 1);
		BlockEntityRendererProvider<FoodBlockEntity, FoodRenderState> placedRenderer = context -> new FoodRenderer(context, "placed", 0);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEConfections.id("plate"), plateRenderer);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEConfections.id("placed_food"), placedRenderer);
	}
}
