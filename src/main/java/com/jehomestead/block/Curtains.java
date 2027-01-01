package com.jehomestead.block;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Curtains in all colors of wool. Drops, models and names are all made from this list. */
public final class Curtains {
	public static final List<Curtain> ALL = Arrays.stream(DyeColor.values()).map(color -> {
		// Like vanilla's carpets.
		Block block = Registering.block(color.getSerializedName() + "_curtain", CurtainBlock::new,
				BlockBehaviour.Properties.ofFullCopy(Blocks.CARPET.pick(color)).noOcclusion().pushReaction(PushReaction.POPPED));
		Registering.item(block, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOL_CARPETS));
		return new Curtain(color, block);
	}).toList();

	public record Curtain(DyeColor color, Block block) {
		public Item wool() {
			return Items.WOOL.pick(color);
		}
	}

	private Curtains() {
	}

	public static Stream<Block> blocks() {
		return ALL.stream().map(Curtain::block);
	}

	public static void initialize() {
	}
}
