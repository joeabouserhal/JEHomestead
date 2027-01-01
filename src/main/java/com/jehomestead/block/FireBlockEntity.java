package com.jehomestead.block;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The fire of the stove, the baker's oven and the cooking station, which do their own cooking. The value of fuel and the experience are vanilla's. */
abstract class FireBlockEntity extends AbstractFurnaceBlockEntity {
	/** The first numbers of the data: how long the fire still burns, and how long it did at first. */
	static final int FIRE = 0;
	static final int FIRE_AT_FIRST = 1;
	static final int FIRE_DATA = 2;

	/** What players who have the menu open need to know. */
	protected final int[] data;
	/** Depends on the fuel. */
	protected float speed = 1;
	private final int fuelSlot;
	private final String key;

	/** @param key names the data where it is saved */
	FireBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, int fuelSlot, int dataSize, String key) {
		super(type, pos, state, RecipeType.SMOKING);
		items = NonNullList.withSize(slots, ItemStack.EMPTY);
		data = new int[dataSize];
		this.fuelSlot = fuelSlot;
		this.key = key;
	}

	static boolean isFuel(ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL);
	}

	protected ContainerData menuData() {
		return new ContainerData() {
			@Override
			public int get(int index) {
				return data[index];
			}

			@Override
			public void set(int index, int value) {
				data[index] = value;
			}

			@Override
			public int getCount() {
				return data.length;
			}
		};
	}

	/** @return whether it burned until now */
	protected boolean burnDown() {
		if (data[FIRE] == 0) {
			return false;
		}

		data[FIRE]--;
		return true;
	}

	/**
	 * Uses up one piece of fuel, if there is any.
	 *
	 * @param progress where the progress of the first food is in the data, followed by the others
	 */
	protected void lightFire(ServerLevel level, BlockPos pos, int progress, int foods) {
		ItemStack fuel = items.get(fuelSlot);
		int time = fuel.isEmpty() ? 0 : getBurnDuration(level, fuel);

		if (time <= 0) {
			return;
		}

		float newSpeed = getSpeedMultiplier(level, fuel);
		newSpeed = newSpeed > 0 ? newSpeed : 1;

		// Food that is half done stays half done.
		for (int food = progress; food < progress + foods; food++) {
			data[food] = Math.round(data[food] * speed / newSpeed);
		}

		speed = newSpeed;
		data[FIRE] = time;
		data[FIRE_AT_FIRST] = time;
		ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
		fuel.shrink(1);

		if (remainder != null && fuel.isEmpty()) {
			items.set(fuelSlot, remainder.create());
		} else if (remainder != null) {
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder.create());
		}
	}

	protected static BlockState setLit(ServerLevel level, BlockPos pos, BlockState state, boolean lit) {
		if (state.getValue(AbstractFurnaceBlock.LIT) == lit) {
			return state;
		}

		BlockState changed = state.setValue(AbstractFurnaceBlock.LIT, lit);
		level.setBlock(pos, changed, Block.UPDATE_ALL);
		return changed;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		int[] saved = input.getIntArray(key).orElse(new int[0]);
		System.arraycopy(Arrays.copyOf(saved, data.length), 0, data, 0, data.length);
		speed = input.getFloatOr(key + "_speed", 1);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putIntArray(key, data);
		output.putFloat(key + "_speed", speed);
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
