package com.jehomestead.block;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What is in a {@link LiddedBlock}, or in one half of two joined ones. */
public class LiddedBlockEntity extends ChestBlockEntity implements ExtendedMenuProvider<StorageMenu.Data> {
	public LiddedBlockEntity(BlockEntityType<LiddedBlockEntity> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		// Vanilla's chest starts with a list of 27.
		setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
	}

	@Override
	public int getContainerSize() {
		return block().layout(false).slots() + block().tier().extraSlots();
	}

	@Override
	protected Component getDefaultName() {
		return block().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new StorageMenu(containerId, inventory, this, data());
	}

	@Override
	public StorageMenu.Data getScreenOpeningData(ServerPlayer player) {
		return data();
	}

	private LiddedBlock block() {
		return (LiddedBlock) getBlockState().getBlock();
	}

	private StorageMenu.Data data() {
		return new StorageMenu.Data(getBlockState(), block().layout(false), block().tier(), getContainerSize());
	}
}
