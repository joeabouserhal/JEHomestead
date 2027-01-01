package com.jehomestead.gametest;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Stands for another food mod, with a tomato of its own and a stew that is a block. Only for the server's tests, to keep them out of pictures and the wiki. */
public class OtherMod implements ModInitializer {
	static final String ID = "jehomestead-gametest";

	@Override
	public void onInitialize() {
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
			ResourceKey<Item> tomato = key("tomato");
			Registry.register(BuiltInRegistries.ITEM, tomato, new Item(new Item.Properties().setId(tomato).food(Foods.APPLE)));
			ResourceKey<Item> stew = key("stew");
			Registry.register(BuiltInRegistries.ITEM, stew, new BlockItem(Blocks.STONE, new Item.Properties().setId(stew).food(Foods.MUSHROOM_STEW).usingConvertsTo(Items.BOWL)));
		}
	}

	static Item item(String name) {
		return BuiltInRegistries.ITEM.getValueOrThrow(key(name));
	}

	static boolean has(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(ID);
	}

	private static ResourceKey<Item> key(String name) {
		return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ID, name));
	}
}
