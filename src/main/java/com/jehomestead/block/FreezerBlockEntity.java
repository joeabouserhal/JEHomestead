package com.jehomestead.block;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What is in a {@link FreezerBlock}, or in one half of two joined ones. */
public class FreezerBlockEntity extends ChestBlockEntity implements ExtendedMenuProvider<StorageMenu.Data> {
	public FreezerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.FREEZER_ENTITY, pos, state);
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new StorageMenu(containerId, inventory, this, data());
	}

	@Override
	public StorageMenu.Data getScreenOpeningData(ServerPlayer player) {
		return data();
	}

	private StorageMenu.Data data() {
		return new StorageMenu.Data(getBlockState().getBlock(), StorageLayout.FREEZER);
	}
}
