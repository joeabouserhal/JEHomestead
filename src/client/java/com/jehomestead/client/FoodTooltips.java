package com.jehomestead.client;

import java.util.ArrayList;
import java.util.List;

import com.jehomestead.JEHomestead;
import com.jehomestead.item.FoodBuffs;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;

/** Shows what this mod's foods give, like on potions. */
final class FoodTooltips {
	private FoodTooltips() {
	}

	static void add(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);

		if (consumable == null || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(JEHomestead.MOD_ID)) {
			return;
		}

		List<MobEffectInstance> buffs = FoodBuffs.of(consumable);

		if (!buffs.isEmpty()) {
			List<Component> buffLines = new ArrayList<>();
			PotionContents.addPotionTooltip(buffs, buffLines::add, 1, context.tickRate());
			// Right below the name, above the ids of the advanced tooltips.
			lines.addAll(1, buffLines);
		}
	}
}
