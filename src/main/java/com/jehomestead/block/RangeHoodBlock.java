package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hangs on a wall above a stove or an oven and takes in its smoke. Using it turns its light off and on. */
public class RangeHoodBlock extends HorizontalDirectionalBlock implements WallHung {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** How many blocks above the fire it still works. */
	public static final int REACH = 3;
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 4, 16, 3, 16), Block.box(2, 3, 6, 14, 5, 16), Block.box(4, 5, 8, 12, 7, 16), Block.box(5, 7, 9, 11, 16, 16)));

	public RangeHoodBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, true));
	}

	/** Whether smoke from this block goes into a hood. Nothing solid may be in between. */
	public static boolean isAbove(Level level, BlockPos pos) {
		for (int up = 1; up <= REACH; up++) {
			BlockState state = level.getBlockState(pos.above(up));

			if (state.getBlock() instanceof RangeHoodBlock) {
				return true;
			}

			if (state.isSolidRender()) {
				return false;
			}
		}

		return false;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, WallHung.facing(context));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return PendantLampBlock.toggle(state, level, pos, player);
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
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}
}
