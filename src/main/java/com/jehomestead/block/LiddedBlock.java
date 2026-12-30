package com.jehomestead.block;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Works like a chest, but with a screen of its own. Joining, the lid, hoppers and comparators all come from vanilla's chest. */
public abstract class LiddedBlock extends ChestBlock {
	private static final DoubleBlockCombiner.Combiner<ChestBlockEntity, Optional<MenuProvider>> MENU = new DoubleBlockCombiner.Combiner<>() {
		@Override
		public Optional<MenuProvider> acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
			return Optional.of(new LargeMenu(first, second));
		}

		@Override
		public Optional<MenuProvider> acceptSingle(ChestBlockEntity single) {
			return Optional.of(single);
		}

		@Override
		public Optional<MenuProvider> acceptNone() {
			return Optional.empty();
		}
	};

	protected LiddedBlock(Supplier<BlockEntityType<? extends ChestBlockEntity>> entity, SoundEvent openSound, SoundEvent closeSound, Properties properties) {
		super(entity, openSound, closeSound, properties);
	}

	/** Which screen to open, for one or for two that are joined. */
	public abstract StorageLayout layout(boolean joined);

	/** Without any upgrades from {@link UpgradeableStorage}. */
	public abstract StorageTier tier();

	/** The title for two that are joined. */
	protected abstract Component largeTitle();

	@Override
	protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return combine(state, level, pos, false).apply(MENU).orElse(null);
	}

	/** Two that are joined, in one screen. */
	private record LargeMenu(ChestBlockEntity first, ChestBlockEntity second) implements ExtendedMenuProvider<StorageMenu.Data> {
		@Override
		public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
			if (!first.canOpen(player) || !second.canOpen(player)) {
				if (!player.isSpectator()) {
					Direction other = getConnectedDirection(first.getBlockState());
					Vec3 middle = Vec3.atCenterOf(first.getBlockPos()).add(other.getStepX() / 2.0, 0, other.getStepZ() / 2.0);
					BaseContainerBlockEntity.sendChestLockedNotifications(middle, player, getDisplayName());
				}

				return null;
			}

			first.unpackLootTable(player);
			second.unpackLootTable(player);
			return new StorageMenu(containerId, inventory, new CompoundContainer(first, second), data());
		}

		@Override
		public Component getDisplayName() {
			return first.hasCustomName() ? first.getDisplayName() : second.hasCustomName() ? second.getDisplayName() : block().largeTitle();
		}

		@Override
		public StorageMenu.Data getScreenOpeningData(ServerPlayer player) {
			return data();
		}

		private LiddedBlock block() {
			return (LiddedBlock) first.getBlockState().getBlock();
		}

		private StorageMenu.Data data() {
			// Joined freezers may have different tiers. The better one is shown.
			StorageTier tier = Collections.max(List.of(tier(first), tier(second)));
			return new StorageMenu.Data(first.getBlockState(), block().layout(true).upgraded(tier), tier, first.getContainerSize() + second.getContainerSize());
		}

		private static StorageTier tier(ChestBlockEntity half) {
			return ((UpgradeableStorage) half).getTier();
		}
	}
}
