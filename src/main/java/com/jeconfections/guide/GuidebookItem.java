package com.jeconfections.guide;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Opens a book with every recipe and the biomes of every plant. */
public class GuidebookItem extends Item {
	public GuidebookItem(Properties properties) {
		super(properties);
	}

	/** Players don't know the recipes by themselves, so the server sends them, which opens the book. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer reader && ServerPlayNetworking.canSend(reader, GuidebookPayload.TYPE)) {
			ServerPlayNetworking.send(reader, GuidebookPayload.of(reader.level()));
		}

		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}
}
