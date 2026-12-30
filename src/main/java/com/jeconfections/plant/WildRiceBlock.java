package com.jeconfections.plant;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Ripe rice found at the edge of shallow water. Like {@link WildPlantBlock}, it has no item of its own. */
public class WildRiceBlock extends RiceBlock {
	private final Block crop;

	public WildRiceBlock(Block crop, BlockBehaviour.Properties properties) {
		super(properties);
		this.crop = crop;
	}

	@Override
	protected boolean isTall(BlockState state) {
		return true;
	}

	@Override
	protected int heightAboveWater(BlockState state) {
		return 15;
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(crop);
	}
}
