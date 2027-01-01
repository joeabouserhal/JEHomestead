package com.jehomestead.block;

import java.util.function.BiFunction;
import java.util.function.Function;

import com.jehomestead.JEHomestead;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Registers blocks, and items of the same name. */
public final class Registering {
	private Registering() {
	}

	public static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, JEHomestead.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static Item item(Block block) {
		return item(block, new Item.Properties());
	}

	static Item item(Block block, Item.Properties properties) {
		return item(block, BlockItem::new, properties);
	}

	static Item item(Block block, BiFunction<Block, Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(block, properties.setId(key).useBlockDescriptionPrefix()));
	}

	/** One of several items for the same block, with a name of its own. */
	static Item item(String name, Block block, BiFunction<Block, Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, JEHomestead.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(block, new Item.Properties().setId(key)));
	}
}
