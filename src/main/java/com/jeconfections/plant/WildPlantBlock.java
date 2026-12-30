package com.jeconfections.plant;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A ripe vegetable plant found in the wild. Has no item of its own: it drops the vegetable and its seeds. */
public class WildPlantBlock extends VegetationBlock {
	private static final VoxelShape SHAPE = Block.column(12, 0, 13);

	private final Block crop;

	public WildPlantBlock(Block crop, BlockBehaviour.Properties properties) {
		super(properties);
		this.crop = crop;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE.move(state.getOffset(pos));
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(crop);
	}
}
