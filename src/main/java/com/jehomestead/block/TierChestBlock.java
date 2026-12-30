package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A bigger chest. It only joins with chests of the same tier. */
public class TierChestBlock extends LiddedBlock {
	public static final String LARGE_TITLE_KEY = "container.jehomestead.large_chest";

	private final StorageTier tier;

	public TierChestBlock(StorageTier tier, Properties properties) {
		super(() -> ModBlocks.CHEST_ENTITY, SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE, properties);
		this.tier = tier;
	}

	@Override
	public StorageLayout layout(boolean joined) {
		return StorageLayout.CHEST;
	}

	@Override
	public StorageTier tier() {
		return tier;
	}

	@Override
	protected Component largeTitle() {
		return Component.translatable(LARGE_TITLE_KEY, getName());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LiddedBlockEntity(ModBlocks.CHEST_ENTITY, pos, state);
	}
}
