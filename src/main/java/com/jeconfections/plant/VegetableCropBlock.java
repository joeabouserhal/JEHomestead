package com.jeconfections.plant;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** A vegetable on farmland. Grows, takes bone meal and is trampled exactly like vanilla's crops. */
public class VegetableCropBlock extends CropBlock {
	public VegetableCropBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** The seeds are this block's item. */
	@Override
	protected ItemLike getBaseSeedId() {
		return asItem();
	}
}
