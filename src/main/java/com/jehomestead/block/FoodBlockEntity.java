package com.jehomestead.block;

import org.jspecify.annotations.Nullable;

import com.jehomestead.item.Sliceable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers the food on a plate or cutting board, in a bowl or jar, or standing on its own, and tells clients when it changes. */
public class FoodBlockEntity extends BlockEntity {
	private static final String FOOD_KEY = "food";
	private static final String TAKEN_KEY = "slices_taken";

	private ItemStack food = ItemStack.EMPTY;
	/** How many slices were taken. */
	private int taken;

	public FoodBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public ItemStack getFood() {
		return food;
	}

	/** How the food is sliced, or null if it is eaten in one go. */
	public @Nullable Sliceable getSliceable() {
		return Sliceable.of(food);
	}

	/** Whether slices are missing. */
	public boolean isSliced() {
		return taken > 0 && getSliceable() != null;
	}

	/** Only for sliceable food. */
	public int getSlicesLeft() {
		return Math.max(1, getSliceable().slices() - taken);
	}

	/** What there is to pick up: the food as it was, or the slices that are left of it. */
	public ItemStack getRemains() {
		return isSliced() ? new ItemStack(getSliceable().slice(), getSlicesLeft()) : food;
	}

	/** Only for sliceable food. The last slice leaves nothing behind. */
	public ItemStack takeSlice() {
		ItemStack slice = new ItemStack(getSliceable().slice());

		if (getSlicesLeft() == 1) {
			setFood(ItemStack.EMPTY);
		} else {
			taken++;
			changed();
		}

		return slice;
	}

	public void setFood(ItemStack food) {
		this.food = food;
		taken = 0;
		changed();
	}

	private void changed() {
		setChanged();

		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		food = input.read(FOOD_KEY, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		taken = input.getIntOr(TAKEN_KEY, 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		// Stored even when empty, so clients hear about food being taken.
		output.store(FOOD_KEY, ItemStack.OPTIONAL_CODEC, food);
		output.putInt(TAKEN_KEY, taken);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);

		if (level != null) {
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), getRemains());
		}
	}
}
