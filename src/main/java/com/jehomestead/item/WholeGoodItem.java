package com.jehomestead.item;

import com.jehomestead.block.PlacedFoodBlock;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;

/** Too big to eat from the hand: it is put down like a cake. */
public class WholeGoodItem extends Item {
	public WholeGoodItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		return PlacedFoodBlock.place(new BlockPlaceContext(context));
	}
}
