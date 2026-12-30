package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A cabinet that hangs on a wall. In corners it bends like a {@link CounterBlock}, and has one door on each side. */
public class WallCabinetBlock extends CabinetBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 8, 16, 16, 16));
	/** With fronts to the north and west, turned. */
	private static final Map<Direction, VoxelShape> OUTER_SHAPES = Shapes.rotateHorizontal(Block.box(8, 0, 8, 16, 16, 16));
	/** With fronts to the south and east, turned. */
	private static final Map<Direction, VoxelShape> INNER_SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 0, 16, 16, 8), Block.box(0, 0, 8, 8, 16, 16)));

	public WallCabinetBlock(StorageLayout layout, SoundEvent openSound, SoundEvent closeSound, Properties properties) {
		super(layout, openSound, closeSound, properties);
		registerDefaultState(defaultBlockState().setValue(CounterBlock.SHAPE, StairsShape.STRAIGHT));
	}

	/** Hangs on the side that was clicked. On the end of a row, it continues the row. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		Direction side = context.getClickedFace();

		if (side.getAxis().isHorizontal()) {
			BlockState clicked = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));

			if (!isWallCabinet(clicked)) {
				state = state.setValue(FACING, side);
			} else if (clicked.getValue(FACING).getAxis() != side.getAxis()) {
				state = state.setValue(FACING, clicked.getValue(FACING));
			}
		}

		return shaped(state, context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return side.getAxis().isHorizontal() ? shaped(state, level, pos) : super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	private static BlockState shaped(BlockState state, LevelReader level, BlockPos pos) {
		return CounterBlock.shaped(state, level, pos, WallCabinetBlock::isWallCabinet);
	}

	private static boolean isWallCabinet(BlockState state) {
		return state.getBlock() instanceof WallCabinetBlock;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		StairsShape shape = state.getValue(CounterBlock.SHAPE);
		Map<Direction, VoxelShape> shapes = switch (shape) {
			case STRAIGHT -> SHAPES;
			case OUTER_LEFT, OUTER_RIGHT -> OUTER_SHAPES;
			case INNER_LEFT, INNER_RIGHT -> INNER_SHAPES;
		};
		return shapes.get(CounterBlock.cornerDirection(state.getValue(FACING), shape));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return CounterBlock.mirrorShape(super.mirror(state, mirror), mirror);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(CounterBlock.SHAPE);
	}
}
