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
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Says which trim it has. */
class TrimItem extends BlockItem {
	private final EnumProperty<Trim> property;

	TrimItem(EnumProperty<Trim> property, Block block, Item.Properties properties) {
		super(block, properties);
		this.property = property;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Trim.of(stack, property).title().copy().withStyle(ChatFormatting.GRAY));
	}
}
