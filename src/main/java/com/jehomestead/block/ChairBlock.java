package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A chair with a back. Chairs of the same wood side by side become a bench. */
public class ChairBlock extends SeatBlock {
	/** Whether the bench goes on there, seen by someone who sits on it. */
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");

	private static final Map<Direction, VoxelShape> SINGLE = shape(2, 14);
	private static final Map<Direction, VoxelShape> LEFT_END = shape(2, 16);
	private static final Map<Direction, VoxelShape> RIGHT_END = shape(0, 14);
	private static final Map<Direction, VoxelShape> MIDDLE = shape(0, 16);

	public ChairBlock(Properties properties) {
		super(8, properties);
		registerDefaultState(defaultBlockState().setValue(LEFT, false).setValue(RIGHT, false));
	}

	private static Map<Direction, VoxelShape> shape(double west, double east) {
		return Shapes.rotateHorizontal(Shapes.or(Block.box(west, 0, 2, east, 8, 14), Block.box(west, 8, 12, east, 16, 14)));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Map<Direction, VoxelShape> shapes = state.getValue(LEFT) ? state.getValue(RIGHT) ? MIDDLE : RIGHT_END : state.getValue(RIGHT) ? LEFT_END : SINGLE;
		return shapes.get(state.getValue(FACING));
	}

	/** Sneaking keeps it apart from other chairs, as with chests. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction facing = state.getValue(FACING);
		return context.isSecondaryUseActive() ? state : state
				.setValue(LEFT, fits(state, level.getBlockState(pos.relative(facing.getCounterClockWise()))))
				.setValue(RIGHT, fits(state, level.getBlockState(pos.relative(facing.getClockWise()))));
	}

	private boolean fits(BlockState state, BlockState neighbor) {
		return neighbor.is(this) && neighbor.getValue(FACING) == state.getValue(FACING);
	}

	/** Joins only chairs that join back, so those that were kept apart stay apart. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
		Direction facing = state.getValue(FACING);

		if (side == facing.getCounterClockWise()) {
			return state.setValue(LEFT, fits(state, neighbor) && neighbor.getValue(RIGHT));
		}

		return side == facing.getClockWise() ? state.setValue(RIGHT, fits(state, neighbor) && neighbor.getValue(LEFT)) : state;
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
