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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hangs on a wall, or stands on a surface and leans back. */
public class IconBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
	public static final BooleanProperty STANDING = BooleanProperty.create("standing");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private final Map<Direction, VoxelShape> hanging;
	private final Map<Direction, VoxelShape> standing;

	public IconBlock(double width, Properties properties) {
		super(properties);
		double left = 8 - width / 2;
		double right = 8 + width / 2;
		hanging = Shapes.rotateHorizontal(Block.box(left, 0, 14.5, right, 16, 16));
		standing = Shapes.rotateHorizontal(Block.box(left, 0, 4, right, 15, 12));
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STANDING, false).setValue(WATERLOGGED, false));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (state.getValue(STANDING) ? standing : hanging).get(state.getValue(FACING));
	}

	/** Hangs on the side that was clicked, if it can, and otherwise stands facing the player. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		LevelReader level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));

		if (context.getClickedFace().getAxis().isHorizontal()) {
			BlockState hanging = state.setValue(FACING, context.getClickedFace());

			if (hanging.canSurvive(level, pos)) {
				return hanging;
			}
		}

		BlockState standing = state.setValue(STANDING, true).setValue(FACING, context.getHorizontalDirection().getOpposite());
		return standing.canSurvive(level, pos) ? standing : null;
	}

	/** The side that it stands or hangs on. */
	private static Direction support(BlockState state) {
		return state.getValue(STANDING) ? Direction.DOWN : state.getValue(FACING).getOpposite();
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction support = support(state);
		return canSupportCenter(level, pos.relative(support), support.getOpposite());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		return side == support(state) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, STANDING, WATERLOGGED);
	}
}
