package com.jehomestead.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Furniture that hangs on walls, side by side. It needs no wall behind it. */
public interface WallHung {
	/** Hangs on the side that was clicked. On the end of a row, it continues the row. */
	static Direction facing(BlockPlaceContext context) {
		Direction side = context.getClickedFace();
		Direction toPlayer = context.getHorizontalDirection().getOpposite();

		if (side.getAxis().isVertical()) {
			return toPlayer;
		}

		BlockState clicked = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));

		if (!(clicked.getBlock() instanceof WallHung)) {
			return side;
		}

		Direction row = clicked.getValue(HorizontalDirectionalBlock.FACING);
		return row.getAxis() == side.getAxis() ? toPlayer : row;
	}
}
