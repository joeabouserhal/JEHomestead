package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A chair to sit on. Chairs of the same wood side by side become a bench. Wool makes a cushion, and shears take it off. */
public class ChairBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
	/** Whether the bench goes on there, seen by someone who sits on it. */
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");
	public static final EnumProperty<Cushion> CUSHION = EnumProperty.create("cushion", Cushion.class);
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private static final Map<Direction, VoxelShape> SINGLE = shape(2, 14);
	private static final Map<Direction, VoxelShape> LEFT_END = shape(2, 16);
	private static final Map<Direction, VoxelShape> RIGHT_END = shape(0, 14);
	private static final Map<Direction, VoxelShape> MIDDLE = shape(0, 16);

	public ChairBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, false).setValue(RIGHT, false).setValue(CUSHION, Cushion.NONE)
				.setValue(WATERLOGGED, false));
	}

	private static Map<Direction, VoxelShape> shape(double west, double east) {
		return Shapes.rotateHorizontal(Shapes.or(Block.box(west, 0, 2, east, 8, 14), Block.box(west, 8, 12, east, 16, 14)));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Map<Direction, VoxelShape> shapes = state.getValue(LEFT) ? state.getValue(RIGHT) ? MIDDLE : RIGHT_END : state.getValue(RIGHT) ? LEFT_END : SINGLE;
		return shapes.get(state.getValue(FACING));
	}

	/** Faces a table next to it, or else the player. Sneaking keeps it apart from other chairs, as with chests. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction looking = context.getHorizontalDirection();
		Direction facing = looking.getOpposite();

		for (Direction side : new Direction[] {looking, looking.getClockWise(), looking.getCounterClockWise(), looking.getOpposite()}) {
			if (level.getBlockState(pos.relative(side)).getBlock() instanceof TableBlock) {
				facing = side;
				break;
			}
		}

		BlockState state = defaultBlockState().setValue(FACING, facing).setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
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
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		Direction facing = state.getValue(FACING);

		if (side == facing.getCounterClockWise()) {
			return state.setValue(LEFT, fits(state, neighbor) && neighbor.getValue(RIGHT));
		}

		return side == facing.getClockWise() ? state.setValue(RIGHT, fits(state, neighbor) && neighbor.getValue(LEFT)) : state;
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!player.mayBuild()) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		Cushion old = state.getValue(CUSHION);
		Cushion cushion = Cushion.of(stack);

		if (cushion != Cushion.NONE && cushion != old) {
			if (level instanceof ServerLevel server) {
				change(server, pos, state, player, cushion);
				level.playSound(null, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS);
				player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
				stack.consume(1, player);
			}

			return InteractionResult.SUCCESS;
		}

		if (stack.is(Items.SHEARS) && old != Cushion.NONE) {
			if (level instanceof ServerLevel server) {
				change(server, pos, state, player, Cushion.NONE);
				level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS);
				player.awardStat(Stats.ITEM_USED.get(Items.SHEARS));
				stack.hurtAndBreak(1, player, hand);
			}

			return InteractionResult.SUCCESS;
		}

		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	/** Drops the old cushion. */
	private static void change(ServerLevel level, BlockPos pos, BlockState state, Player player, Cushion cushion) {
		if (state.getValue(CUSHION) != Cushion.NONE && !player.hasInfiniteMaterials()) {
			popResource(level, pos, new ItemStack(state.getValue(CUSHION).wool()));
		}

		level.setBlockAndUpdate(pos, state.setValue(CUSHION, cushion));
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		// Not with a wall right above the chair, where the player would suffocate.
		if (player.isSecondaryUseActive() || player.isPassenger() || level.getBlockState(pos.above()).isSuffocating(level, pos.above())) {
			return InteractionResult.PASS;
		}

		if (level instanceof ServerLevel server && !SeatEntity.sit(server, pos, state, player)) {
			return InteractionResult.PASS;
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return mirror == Mirror.NONE ? state : super.mirror(state, mirror).setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LEFT, RIGHT, CUSHION, WATERLOGGED);
	}
}
