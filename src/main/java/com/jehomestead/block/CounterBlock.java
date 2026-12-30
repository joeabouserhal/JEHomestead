package com.jehomestead.block;

import java.util.Map;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A counter without storage. Its top runs around bends, as stairs do, and it has two fronts where a row turns outwards. */
public class CounterBlock extends HorizontalDirectionalBlock {
	/** The top sticks out over the front of the cabinet. */
	static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 1, 16, 14, 16), Block.box(0, 14, 0, 16, 16, 16)));
	/** With fronts to the north and west, turned. */
	private static final Map<Direction, VoxelShape> CORNER_SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(1, 0, 1, 16, 14, 16), Block.box(0, 14, 0, 16, 16, 16)));
	/** Outer where a row turns outwards, and inner where it turns inwards. Left and right are seen from inside the counter. */
	public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;

	public CounterBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHAPE, StairsShape.STRAIGHT)
				.setValue(Countertop.PROPERTY, Countertop.WOOD));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return outline(state);
	}

	static VoxelShape outline(BlockState state) {
		StairsShape shape = state.getValue(SHAPE);
		Direction facing = state.getValue(FACING);
		return shape == StairsShape.OUTER_LEFT || shape == StairsShape.OUTER_RIGHT ? CORNER_SHAPES.get(cornerDirection(facing, shape)) : SHAPES.get(facing);
	}

	/** Which of the two outer sides of a corner has the other one to its left. */
	public static Direction cornerDirection(Direction facing, StairsShape shape) {
		return switch (shape) {
			case STRAIGHT, OUTER_LEFT -> facing;
			case OUTER_RIGHT -> facing.getClockWise();
			case INNER_LEFT -> facing.getOpposite();
			case INNER_RIGHT -> facing.getCounterClockWise();
		};
	}

	/** Compares a counter with its neighbors to find out whether a row bends here. */
	static BlockState shaped(BlockState state, LevelReader level, BlockPos pos) {
		return shaped(state, level, pos, CounterBlock::isCounter);
	}

	/** @param joins which blocks belong to the row */
	static BlockState shaped(BlockState state, LevelReader level, BlockPos pos, Predicate<BlockState> joins) {
		Direction facing = state.getValue(FACING);
		StairsShape shape = StairsShape.STRAIGHT;
		Direction behind = sideways(level, pos.relative(facing.getOpposite()), facing, joins);
		Direction before = sideways(level, pos.relative(facing), facing, joins);

		if (behind != null && !joins.test(level.getBlockState(pos.relative(behind)))) {
			shape = behind == facing.getClockWise() ? StairsShape.OUTER_RIGHT : StairsShape.OUTER_LEFT;
		} else if (before != null) {
			BlockState beside = level.getBlockState(pos.relative(before));

			if (joins.test(beside) && beside.getValue(FACING) == facing) {
				shape = before == facing.getClockWise() ? StairsShape.INNER_RIGHT : StairsShape.INNER_LEFT;
			}
		}

		return state.setValue(SHAPE, shape);
	}

	/** Where a neighbor faces, if it is part of a row at a right angle to this one. */
	private static @Nullable Direction sideways(LevelReader level, BlockPos pos, Direction facing, Predicate<BlockState> joins) {
		BlockState neighbor = level.getBlockState(pos);
		return joins.test(neighbor) && neighbor.getValue(FACING).getAxis() != facing.getAxis() ? neighbor.getValue(FACING) : null;
	}

	private static boolean isCounter(BlockState state) {
		return state.getBlock() instanceof CounterBlock || state.getBlock() instanceof StorageCounterBlock;
	}

	static BlockState mirrorShape(BlockState state, Mirror mirror) {
		return mirror == Mirror.NONE ? state : state.setValue(SHAPE, switch (state.getValue(SHAPE)) {
			case STRAIGHT -> StairsShape.STRAIGHT;
			case INNER_LEFT -> StairsShape.INNER_RIGHT;
			case INNER_RIGHT -> StairsShape.INNER_LEFT;
			case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
			case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
		});
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return side.getAxis().isHorizontal() ? shaped(state, level, pos) : super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return mirrorShape(super.mirror(state, mirror), mirror);
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return shaped(defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return Countertop.pick(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, SHAPE, Countertop.PROPERTY);
	}
}
