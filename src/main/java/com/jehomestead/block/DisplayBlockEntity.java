package com.jehomestead.block;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ListBackedContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps food in several places for everyone to see: in a display case or a bread basket. Hoppers can fill and empty it. */
public class DisplayBlockEntity extends BlockEntity implements ListBackedContainer {
	private final NonNullList<ItemStack> items;
	private final int limit;
	private final Predicate<ItemStack> food;

	/**
	 * @param limit how many items fit in each place
	 * @param food what belongs in there
	 */
	public DisplayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int places, int limit, Predicate<ItemStack> food) {
		super(type, pos, state);
		items = NonNullList.withSize(places, ItemStack.EMPTY);
		this.limit = limit;
		this.food = food;
	}

	@Override
	public NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	public int getMaxStackSize() {
		return limit;
	}

	@Override
	public boolean acceptsItemType(ItemStack stack) {
		return food.test(stack);
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void setChanged() {
		super.setChanged();

		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items.clear();
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		// Stored even when empty, so clients hear about food being taken.
		ContainerHelper.saveAllItems(output, items, true);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
