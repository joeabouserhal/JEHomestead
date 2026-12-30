package com.jehomestead.block;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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

/** A wooden board on two feet. Trays of the same wood side by side become one long tray. */
public class TrayBlock extends PlateBlock {
	/** How many pixels higher than on a plate the food is. */
	public static final float RAISED = 1.25F;
	/** Whether the tray goes on there, seen by the player who placed it. */
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");

	private static final Map<Direction, VoxelShape> SINGLE = shape(1, 15);
	private static final Map<Direction, VoxelShape> LEFT_JOINED = shape(0, 15);
	private static final Map<Direction, VoxelShape> RIGHT_JOINED = shape(1, 16);
	private static final Map<Direction, VoxelShape> MIDDLE = shape(0, 16);

	public TrayBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LEFT, false).setValue(RIGHT, false));
	}

	private static Map<Direction, VoxelShape> shape(double west, double east) {
		return Shapes.rotateHorizontal(Block.box(west, 0, 3, east, 1 + RAISED, 13));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Map<Direction, VoxelShape> shapes = state.getValue(LEFT) ? state.getValue(RIGHT) ? MIDDLE : LEFT_JOINED : state.getValue(RIGHT) ? RIGHT_JOINED : SINGLE;
		return shapes.get(state.getValue(FACING));
	}

	/** The end of a tray that points there, if any. */
	private static @Nullable BooleanProperty end(BlockState state, Direction direction) {
		Direction facing = state.getValue(FACING);
		return direction == facing.getCounterClockWise() ? LEFT : direction == facing.getClockWise() ? RIGHT : null;
	}

	/** Sneaking keeps it apart from other trays, as with chests. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);

		if (context.isSecondaryUseActive()) {
			return state;
		}

		for (Direction side : Direction.Plane.HORIZONTAL) {
			BooleanProperty end = end(state, side);
			BlockState neighbor = context.getLevel().getBlockState(context.getClickedPos().relative(side));

			if (end != null) {
				state = state.setValue(end, neighbor.is(this) && end(neighbor, side.getOpposite()) != null);
			}
		}

		return state;
	}

	/** Joins only trays that join back, so those that were kept apart stay apart. They may face opposite ways. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		BlockState updated = super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
		BooleanProperty end = end(state, side);

		if (end == null || !updated.is(this)) {
			return updated;
		}

		BooleanProperty other = neighbor.is(this) ? end(neighbor, side.getOpposite()) : null;
		return updated.setValue(end, other != null && neighbor.getValue(other));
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
