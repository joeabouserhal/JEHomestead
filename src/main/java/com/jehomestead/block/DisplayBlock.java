package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Shows what is in it, in one or two rows. Items go in where the player points, and an empty hand takes them out. */
public abstract class DisplayBlock extends BaseEntityBlock {
	/** The side to look at. */
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	/** For those with only one row. */
	protected static final int ONE_ROW = -1;

	private final int columns;
	private final int upperRow;
	private final int limit;

	/**
	 * @param columns from left to right, seen from the front
	 * @param upperRow above which height in pixels the upper row is meant, and not the lower one
	 * @param limit how many items fit in each place
	 */
	protected DisplayBlock(int columns, int upperRow, int limit, Properties properties) {
		super(properties.noOcclusion());
		this.columns = columns;
		this.upperRow = upperRow;
		this.limit = limit;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	protected abstract boolean canHold(ItemStack stack);

	protected abstract BlockEntityType<DisplayBlockEntity> entityType();

	/** The place behind the point that was clicked. The upper row comes first. */
	private int place(BlockState state, BlockPos pos, BlockHitResult hit) {
		Vec3 point = hit.getLocation().subtract(Vec3.atCenterOf(pos));
		Direction right = state.getValue(FACING).getCounterClockWise();
		int column = Mth.floor((point.x * right.getStepX() + point.z * right.getStepZ() + 0.5) * columns);
		return Math.clamp(column, 0, columns - 1) + (point.y + 0.5 > upperRow / 16.0 ? 0 : columns);
	}

	/** Fills up the place, or swaps what is in there with the item in the hand. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		if (!canHold(stack) || !(level.getBlockEntity(pos) instanceof DisplayBlockEntity display)) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			int place = place(state, pos, hit);
			ItemStack shown = display.getItem(place);
			int most = Math.min(limit, stack.getMaxStackSize());

			if (ItemStack.isSameItemSameComponents(shown, stack)) {
				int added = Math.min(stack.getCount(), most - shown.getCount());

				if (added <= 0) {
					return InteractionResult.CONSUME;
				}

				display.setItem(place, shown.copyWithCount(shown.getCount() + added));
				stack.consume(added, player);
			} else {
				display.setItem(place, stack.consumeAndReturn(Math.min(stack.getCount(), most), player));

				if (!shown.isEmpty() && player.getItemInHand(hand).isEmpty()) {
					player.setItemInHand(hand, shown);
				} else if (!shown.isEmpty()) {
					FoodHolderBlock.give(player, shown);
				}
			}

			changed(level, pos, player, SoundEvents.SHELF_PLACE_ITEM);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof DisplayBlockEntity display) || display.getItem(place(state, pos, hit)).isEmpty()) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			FoodHolderBlock.give(player, display.removeItem(place(state, pos, hit), Integer.MAX_VALUE));
			changed(level, pos, player, SoundEvents.SHELF_TAKE_ITEM);
		}

		return InteractionResult.SUCCESS;
	}

	private static void changed(Level level, BlockPos pos, Player player, SoundEvent sound) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, this instanceof WallHung ? WallHung.facing(context) : context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DisplayBlockEntity(entityType(), pos, state, upperRow == ONE_ROW ? columns : 2 * columns, limit, this::canHold);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}
}
