package com.jehomestead.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** There is one for each icon, and all of them are placed in the same block. */
class SmallIconItem extends BlockItem {
	SmallIconItem(Block block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
		return (context.getLevel().getBlockState(context.getClickedPos()).is(getBlock()) || super.placeBlock(context, state)) && SmallIconsBlock.add(context);
	}
}
