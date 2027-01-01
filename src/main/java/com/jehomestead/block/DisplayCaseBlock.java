package com.jehomestead.block;

import java.util.Map;

import com.jehomestead.item.Sliceable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A glass case with two shelves, each with two places for a stack of food. Cases of the same wood side by side become one long case. */
public class DisplayCaseBlock extends DisplayBlock {
	/** Whether the case goes on there, seen from the front. */
	public static final BooleanProperty LEFT = TrayBlock.LEFT;
	public static final BooleanProperty RIGHT = TrayBlock.RIGHT;
	/** Upper left, upper right, lower left, lower right. */
	public static final int PLACES = 4;
	/** The height of the upper shelf in pixels. The top belongs to it too. */
	private static final int SHELF = 10;

	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 1, 16, 15, 16), Block.box(0, 15, 0, 16, 16, 16)));

	public DisplayCaseBlock(Properties properties) {
		super(PLACES / 2, SHELF, Item.ABSOLUTE_MAX_STACK_SIZE, properties);
		registerDefaultState(defaultBlockState().setValue(LEFT, false).setValue(RIGHT, false));
	}

	/** Anything to eat or drink, also in bowls and jars. */
	@Override
	protected boolean canHold(ItemStack stack) {
		return FoodHolderBlock.isEdible(stack) || Sliceable.of(stack) != null || stack.is(PlateBlock.PLATE_FOODS);
	}

	@Override
	protected BlockEntityType<DisplayBlockEntity> entityType() {
		return ModBlocks.DISPLAY_CASE_ENTITY;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);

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
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return mirror == Mirror.NONE ? state : super.mirror(state, mirror).setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LEFT, RIGHT);
	}
}
