package com.jehomestead.block;

import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A chest freezer. Everything but its look and its screen comes from vanilla's chest: joining, the lid, hoppers and comparators. */
public class FreezerBlock extends ChestBlock {
	public static final String LARGE_TITLE_KEY = "container.jehomestead.large_chest_freezer";
	/** Without gaps at the sides, unlike a chest, to stand between counters. */
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 1, 16, 14, 16));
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

	public FreezerBlock(Properties properties) {
		super(() -> ModBlocks.FREEZER_ENTITY, SoundEvents.COPPER_CHEST_OPEN, SoundEvents.COPPER_CHEST_CLOSE, properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FreezerBlockEntity(pos, state);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return combine(state, level, pos, false).apply(MENU).orElse(null);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	/** Two joined freezers in one screen. */
	private record LargeMenu(ChestBlockEntity first, ChestBlockEntity second) implements ExtendedMenuProvider<StorageMenu.Data> {
		@Override
		public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
			if (!first.canOpen(player) || !second.canOpen(player)) {
				return null;
			}

			first.unpackLootTable(player);
			second.unpackLootTable(player);
			return new StorageMenu(containerId, inventory, new CompoundContainer(first, second), data());
		}

		@Override
		public Component getDisplayName() {
			return first.hasCustomName() ? first.getDisplayName() : second.hasCustomName() ? second.getDisplayName() : Component.translatable(LARGE_TITLE_KEY);
		}

		@Override
		public StorageMenu.Data getScreenOpeningData(ServerPlayer player) {
			return data();
		}

		private StorageMenu.Data data() {
			return new StorageMenu.Data(first.getBlockState().getBlock(), StorageLayout.LARGE_FREEZER);
		}
	}
}
