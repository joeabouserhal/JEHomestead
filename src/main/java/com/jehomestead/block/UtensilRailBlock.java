package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hangs on a wall, with four hooks for one item each. */
public class UtensilRailBlock extends DisplayBlock implements WallHung {
	public static final int PLACES = 4;
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 2, 12, 16, 14, 16));

	public UtensilRailBlock(Properties properties) {
		super(PLACES, ONE_ROW, 1, properties);
	}

	@Override
	protected boolean canHold(ItemStack stack) {
		return true;
	}

	@Override
	protected BlockEntityType<DisplayBlockEntity> entityType() {
		return ModBlocks.UTENSIL_RAIL_ENTITY;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}
}
