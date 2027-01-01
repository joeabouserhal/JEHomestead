package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A high seat without a back, for counters. */
public class BarStoolBlock extends SeatBlock {
	private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

	public BarStoolBlock(Properties properties) {
		super(12, properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean belongsTo(BlockState neighbor) {
		return super.belongsTo(neighbor) || neighbor.hasProperty(Countertop.PROPERTY);
	}
}
