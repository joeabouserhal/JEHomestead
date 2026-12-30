package com.jehomestead.block;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What is in a {@link LiddedBlock}, or in one half of two joined ones. */
public class LiddedBlockEntity extends ChestBlockEntity implements UpgradeableStorage, ExtendedMenuProvider<StorageMenu.Data> {
	/** That of the block, or a higher one if it was upgraded. */
	private StorageTier tier;

	public LiddedBlockEntity(BlockEntityType<LiddedBlockEntity> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		tier = block().tier();
		// Vanilla's chest starts with a list of 27.
		setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
	}

	@Override
	public StorageTier getTier() {
		return tier;
	}

	@Override
	public int getContainerSize() {
		return block().layout(false).slots() + tier.extraSlots();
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
		return new StorageMenu.Data(getBlockState(), block().layout(false).upgraded(tier), tier, getContainerSize());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		// Vanilla makes the list of items as large as it has to be now.
		tier = input.read(TIER_KEY, StorageTier.CODEC).orElse(block().tier());
		super.loadAdditional(input);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);

		if (tier != block().tier()) {
			output.store(TIER_KEY, StorageTier.CODEC, tier);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		tier = components.getOrDefault(ModBlocks.STORAGE_TIER, block().tier());
		setItems(NonNullList.withSize(getContainerSize(), ItemStack.EMPTY));
		super.applyImplicitComponents(components);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);

		if (tier != block().tier()) {
			components.set(ModBlocks.STORAGE_TIER, tier);
		}
	}

	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard(TIER_KEY);
	}
}
