package com.jehomestead.block;

import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** What is in a {@link StorageBlock}. It stays open while a player looks inside, like vanilla's barrel. */
public class CabinetBlockEntity extends RandomizableContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<StorageMenu.Data> {
	private NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
	private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
			setOpen(level, state, true);
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
			setOpen(level, state, false);
		}

		@Override
		protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
		}

		@Override
		public boolean isOwnContainer(Player player) {
			return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == CabinetBlockEntity.this;
		}
	};

	public CabinetBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.CABINET_ENTITY, pos, state);
	}

	private void setOpen(Level level, BlockState state, boolean open) {
		Vec3 front = Vec3.atCenterOf(worldPosition).relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING), 0.5);
		level.playSound(null, front.x, front.y, front.z, ((StorageBlock) state.getBlock()).sound(open), SoundSource.BLOCKS,
				0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
		level.setBlockAndUpdate(worldPosition, state.setValue(BlockStateProperties.OPEN, open));
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator()) {
			openers.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator()) {
			openers.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState());
		}
	}

	@Override
	public List<ContainerUser> getEntitiesWithContainerOpen() {
		return openers.getEntitiesWithContainerOpen(level, worldPosition);
	}

	public void recheckOpen() {
		if (!remove) {
			openers.recheckOpeners(level, worldPosition, getBlockState());
		}
	}

	@Override
	public int getContainerSize() {
		return ((StorageBlock) getBlockState().getBlock()).layout().slots();
	}

	/** Hoppers reach everything from every side. The fridge's upper half needs this to pass them on. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return IntStream.range(0, getContainerSize()).toArray();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return true;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	/** Comparators also read the fridge's upper half. */
	@Override
	public void setChanged() {
		super.setChanged();

		if (level != null && getBlockState().hasProperty(FridgeBlock.HALF)) {
			level.updateNeighbourForOutputSignal(worldPosition.above(), getBlockState().getBlock());
		}
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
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
		return new StorageMenu.Data(getBlockState(), ((StorageBlock) getBlockState().getBlock()).layout(), StorageTier.NONE, getContainerSize());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);

		if (!tryLoadLootTable(input)) {
			ContainerHelper.loadAllItems(input, items);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);

		if (!trySaveLootTable(output)) {
			ContainerHelper.saveAllItems(output, items);
		}
	}
}
