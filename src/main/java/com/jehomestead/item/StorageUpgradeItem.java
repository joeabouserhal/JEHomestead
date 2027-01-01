package com.jehomestead.item;

import java.util.List;

import com.jehomestead.block.Chests;
import com.jehomestead.block.TallCabinetBlock;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.TierChestBlock;
import com.jehomestead.block.UpgradeableStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** Makes storage that is already placed larger, one tier at a time. Its contents and its name stay. */
public class StorageUpgradeItem extends Item {
	public static final String NEXT_KEY = "jehomestead.storage_upgrade.next";
	public static final String FINISHED_KEY = "jehomestead.storage_upgrade.finished";
	public static final String PAIR_KEY = "jehomestead.storage_upgrade.pair";
	/** Without any side effects: nothing drops, and halves of double chests don't come apart. */
	private static final int REPLACE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	private final StorageTier tier;

	public StorageUpgradeItem(StorageTier tier, Properties properties) {
		super(properties);
		this.tier = tier;
	}

	/** Without sneaking, storage opens instead. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos clicked = context.getClickedPos();
		BlockState state = level.getBlockState(clicked);
		BlockPos pos = state.getValueOrElse(TallCabinetBlock.HALF, DoubleBlockHalf.LOWER) == DoubleBlockHalf.UPPER ? clicked.below() : clicked;
		boolean chest = state.is(Blocks.CHEST) || state.getBlock() instanceof TierChestBlock;

		if (!(level.getBlockEntity(pos) instanceof BaseContainerBlockEntity storage) || !chest && !(storage instanceof UpgradeableStorage)) {
			return InteractionResult.PASS;
		}

		if (!(level instanceof ServerLevel server) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		StorageTier current = storage instanceof UpgradeableStorage upgradeable ? upgradeable.getTier() : StorageTier.NONE;
		boolean pair = chest && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
		List<BlockPos> halves = pair ? List.of(pos, ChestBlock.getConnectedBlockPos(pos, state)) : List.of(pos);
		ItemStack stack = context.getItemInHand();

		for (BlockPos half : halves) {
			if (!(level.getBlockEntity(half) instanceof BaseContainerBlockEntity container)) {
				return InteractionResult.FAIL;
			}

			if (!container.canOpen(player)) {
				BaseContainerBlockEntity.sendChestLockedNotifications(Vec3.atCenterOf(half), player, container.getDisplayName());
				return InteractionResult.FAIL;
			}
		}

		if (current == StorageTier.NETHERITE) {
			return refuse(player, Component.translatable(FINISHED_KEY));
		}

		if (current.next() != tier) {
			return refuse(player, Component.translatable(NEXT_KEY, Chests.of(current.next()).upgrade().getDefaultInstance().getHoverName()));
		}

		if (stack.getCount() < halves.size() && !player.hasInfiniteMaterials()) {
			return refuse(player, Component.translatable(PAIR_KEY));
		}

		closeScreens(server, halves);
		// Both halves first, and only then the neighbors, so that no one ever sees half of a double chest.
		halves.forEach(half -> replace(server, half));
		halves.forEach(half -> {
			BlockState now = level.getBlockState(half);
			level.updateNeighborsAt(half, now.getBlock());
			level.gameEvent(GameEvent.BLOCK_CHANGE, half, GameEvent.Context.of(player, now));
		});
		level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1);
		stack.consume(halves.size(), player);
		// Takes away what was said before, if it was refused at first.
		player.sendOverlayMessage(Component.empty());
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult refuse(ServerPlayer player, Component message) {
		player.sendOverlayMessage(message);
		return InteractionResult.FAIL;
	}

	/** They would still show the old number of slots. */
	private static void closeScreens(ServerLevel level, List<BlockPos> halves) {
		List<BlockEntity> storage = halves.stream().map(level::getBlockEntity).toList();

		for (ServerPlayer player : List.copyOf(level.players())) {
			if (player.containerMenu.slots.stream().anyMatch(slot -> storage.stream().anyMatch(half -> isPart(half, slot.container)))) {
				player.closeContainer();
			}
		}
	}

	private static boolean isPart(BlockEntity storage, Container container) {
		return container == storage || container instanceof CompoundContainer both && storage instanceof Container half && both.contains(half);
	}

	/**
	 * Moves everything that is saved into new storage. Furniture could also grow in place, but hoppers
	 * and other mods may remember its old slots. This way, they notice that it changed.
	 */
	private void replace(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		BlockEntity old = level.getBlockEntity(pos);
		CompoundTag saved = old.saveWithoutMetadata(level.registryAccess());

		if (old instanceof UpgradeableStorage && !(state.getBlock() instanceof TierChestBlock)) {
			saved.store(UpgradeableStorage.TIER_KEY, StorageTier.CODEC, tier);
		} else {
			level.setBlock(pos, Chests.of(tier).block().withPropertiesOf(state), REPLACE);
		}

		level.removeBlockEntity(pos);
		// Asking for it makes a new one.
		BlockEntity larger = level.getBlockEntity(pos);
		larger.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		larger.setChanged();
	}
}
