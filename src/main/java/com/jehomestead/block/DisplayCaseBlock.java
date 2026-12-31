package com.jehomestead.block;

import java.util.Map;

import com.jehomestead.item.Sliceable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A glass case with two shelves, each with two places for a stack of food. Food goes in where the player points, and an
 * empty hand takes it out. Cases of the same wood side by side become one long case.
 */
public class DisplayCaseBlock extends BaseEntityBlock {
	/** The side with the front glass. */
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	/** Whether the case goes on there, seen from the front. */
	public static final BooleanProperty LEFT = TrayBlock.LEFT;
	public static final BooleanProperty RIGHT = TrayBlock.RIGHT;
	/** Upper left, upper right, lower left, lower right. */
	public static final int PLACES = 4;
	/** The height of the upper shelf in pixels. */
	private static final double SHELF = 10;

	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 1, 16, 15, 16), Block.box(0, 15, 0, 16, 16, 16)));

	public DisplayCaseBlock(Properties properties) {
		super(properties.noOcclusion());
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, false).setValue(RIGHT, false));
	}

	/** Anything to eat or drink, also in bowls and jars. */
	private static boolean canHold(ItemStack stack) {
		return FoodHolderBlock.isEdible(stack) || Sliceable.of(stack) != null || stack.is(PlateBlock.PLATE_FOODS);
	}

	/** The place behind the point that was clicked. The top belongs to the upper shelf. */
	private static int place(BlockState state, BlockPos pos, BlockHitResult hit) {
		Vec3 point = hit.getLocation().subtract(Vec3.atCenterOf(pos));
		Direction right = state.getValue(FACING).getCounterClockWise();
		boolean isRight = point.x * right.getStepX() + point.z * right.getStepZ() > 0;
		return (point.y + 0.5 > SHELF / 16 ? 0 : 2) + (isRight ? 1 : 0);
	}

	/** Fills up the place, or swaps what is in there with the food in the hand. */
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

			if (ItemStack.isSameItemSameComponents(shown, stack)) {
				int added = Math.min(stack.getCount(), shown.getMaxStackSize() - shown.getCount());

				if (added == 0) {
					return InteractionResult.CONSUME;
				}

				display.setItem(place, shown.copyWithCount(shown.getCount() + added));
				stack.consume(added, player);
			} else {
				display.setItem(place, stack.consumeAndReturn(stack.getCount(), player));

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
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());

		for (Direction side : Direction.Plane.HORIZONTAL) {
			state = joined(state, side, context.getLevel().getBlockState(context.getClickedPos().relative(side)));
		}

		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return joined(super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random), side, neighbor);
	}

	private BlockState joined(BlockState state, Direction side, BlockState neighbor) {
		Direction facing = state.getValue(FACING);

		if (side.getAxis().isVertical() || side.getAxis() == facing.getAxis()) {
			return state;
		}

		return state.setValue(side == facing.getClockWise() ? LEFT : RIGHT, neighbor.is(this) && neighbor.getValue(FACING) == facing);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DisplayBlockEntity(ModBlocks.DISPLAY_CASE_ENTITY, pos, state, PLACES, Item.ABSOLUTE_MAX_STACK_SIZE, DisplayCaseBlock::canHold);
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
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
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
		return mirror == Mirror.NONE ? state : state.rotate(mirror.getRotation(state.getValue(FACING)))
				.setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LEFT, RIGHT);
	}
}
