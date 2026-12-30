package com.jehomestead.block;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Says which stone the top is made of. */
class CounterItem extends BlockItem {
	CounterItem(Block block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Countertop top = Countertop.of(stack);

		if (top != Countertop.WOOD) {
			lines.accept(Component.translatable(Counters.TOP_KEY, top.stone().getName()).withStyle(ChatFormatting.GRAY));
		}
	}
}
