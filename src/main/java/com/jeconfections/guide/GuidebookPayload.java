package com.jeconfections.guide;

import java.util.List;

import com.jeconfections.JEConfections;
import com.jeconfections.recipe.ModRecipes;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;

/** The recipes in the guidebook, as they are on the server. A client that gets this opens the book. */
public record GuidebookPayload(List<RecipeHolder<?>> recipes) implements CustomPacketPayload {
	public static final Type<GuidebookPayload> TYPE = new Type<>(JEConfections.id("guidebook"));
	public static final StreamCodec<RegistryFriendlyByteBuf, GuidebookPayload> CODEC =
			RecipeHolder.STREAM_CODEC.apply(ByteBufCodecs.list()).map(GuidebookPayload::new, GuidebookPayload::recipes);

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	/** This mod's recipes, and what data packs add to the cutting board and the blender. */
	public static GuidebookPayload of(ServerLevel level) {
		return new GuidebookPayload(List.copyOf(level.recipeAccess().getRecipes().stream()
				.filter(recipe -> recipe.id().identifier().getNamespace().equals(JEConfections.MOD_ID)
						|| recipe.value().getType() == ModRecipes.CUTTING
						|| recipe.value().getType() == ModRecipes.BLENDING)
				.toList()));
	}

	@Override
	public Type<GuidebookPayload> type() {
		return TYPE;
	}
}
