package com.jehomestead.block;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hangs flat against the wall. Curtains of the same color beside and below each other are one,
 * which opens and closes as a whole. Open, it is gathered at its two ends.
 */
public class CurtainBlock extends HorizontalDirectionalBlock {
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	/** Whether the curtain goes on there, seen from behind it, as with chairs. */
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");
	/** Whether the curtain goes on above, so that it needs no rod. */
	public static final BooleanProperty ABOVE = BooleanProperty.create("above");

	private static final Map<Direction, VoxelShape> CLOSED = Shapes.rotateHorizontal(Block.box(0, 0, 13, 16, 16, 16));
	private static final Map<Direction, VoxelShape> ROD = Shapes.rotateHorizontal(Block.box(0, 14, 13, 16, 16, 16));
	private static final Map<Direction, VoxelShape> LEFT_END = Shapes.rotateHorizontal(Block.box(0, 0, 13, 4, 16, 16));
	private static final Map<Direction, VoxelShape> RIGHT_END = Shapes.rotateHorizontal(Block.box(12, 0, 13, 16, 16, 16));

	public CurtainBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false)
				.setValue(LEFT, false).setValue(RIGHT, false).setValue(ABOVE, false));
	}

	/** Nothing between the ends, so that what is behind an open curtain can be used. */
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Direction facing = state.getValue(FACING);

		if (!state.getValue(OPEN)) {
			return CLOSED.get(facing);
		}

		return Shapes.or(state.getValue(ABOVE) ? Shapes.empty() : ROD.get(facing), state.getValue(LEFT) ? Shapes.empty() : LEFT_END.get(facing),
				state.getValue(RIGHT) ? Shapes.empty() : RIGHT_END.get(facing));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(OPEN) ? Shapes.empty() : super.getCollisionShape(state, level, pos, context);
	}

	/** Hangs on the side that was clicked. On the edge of another curtain, it goes on like that one. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction side = context.getClickedFace();
		BlockState clicked = level.getBlockState(pos.relative(side.getOpposite()));
		Direction facing = side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite();

		if (clicked.getBlock() instanceof CurtainBlock && clicked.getValue(FACING).getAxis() != side.getAxis()) {
			facing = clicked.getValue(FACING);
		}

		BlockState state = defaultBlockState().setValue(FACING, facing);

		for (Direction direction : directions(facing)) {
			BlockState neighbor = level.getBlockState(pos.relative(direction));
			state = joined(state, direction, neighbor);

			if (joins(state, neighbor)) {
				state = state.setValue(OPEN, neighbor.getValue(OPEN));
			}
		}

		return state;
	}

	private static boolean joins(BlockState state, BlockState neighbor) {
		return neighbor.is(state.getBlock()) && neighbor.getValue(FACING) == state.getValue(FACING);
	}

	/** Where a curtain can go on. */
	private static List<Direction> directions(Direction facing) {
		return List.of(Direction.UP, Direction.DOWN, facing.getCounterClockWise(), facing.getClockWise());
	}

	private static BlockState joined(BlockState state, Direction side, BlockState neighbor) {
		Direction facing = state.getValue(FACING);
		BooleanProperty property = side == Direction.UP ? ABOVE : side == facing.getCounterClockWise() ? LEFT : side == facing.getClockWise() ? RIGHT : null;
		return property == null ? state : state.setValue(property, joins(state, neighbor));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return joined(state, side, neighbor);
	}

	/** With another curtain in the hand, using the edge of this one makes it longer. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return Block.byItem(stack.getItem()) instanceof CurtainBlock && hit.getDirection().getAxis() != state.getValue(FACING).getAxis()
				? InteractionResult.PASS : super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			boolean open = !state.getValue(OPEN);

			for (BlockPos part : Connected.find(level, pos, directions(state.getValue(FACING)), CurtainBlock::joins)) {
				level.setBlock(part, level.getBlockState(part).setValue(OPEN, open), Block.UPDATE_CLIENTS);
			}

			level.playSound(null, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS);
			level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return mirror == Mirror.NONE ? state : super.mirror(state, mirror).setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return state.getValue(OPEN) && type != PathComputationType.WATER;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, OPEN, LEFT, RIGHT, ABOVE);
	}
}
