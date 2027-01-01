package com.jehomestead.block;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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

/** Something to sit on. It turns to a table, wool makes a cushion, and shears take it off. */
public abstract class SeatBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
	public static final EnumProperty<Cushion> CUSHION = EnumProperty.create("cushion", Cushion.class);
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final double CUSHION_HEIGHT = 1.5;

	private final double seat;

	/** @param seat how high it is without a cushion, in pixels */
	protected SeatBlock(double seat, Properties properties) {
		super(properties);
		this.seat = seat;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CUSHION, Cushion.NONE).setValue(WATERLOGGED, false));
	}

	/** Where someone sits, in blocks. */
	double seatHeight(BlockState state) {
		return (seat + (state.getValue(CUSHION) == Cushion.NONE ? 0 : CUSHION_HEIGHT)) / 16;
	}

	/** Whether it turns to this block. */
	protected boolean belongsTo(BlockState neighbor) {
		return neighbor.getBlock() instanceof TableBlock;
	}

	/** Faces a table next to it, or else the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction looking = context.getHorizontalDirection();
		Direction facing = looking.getOpposite();

		for (Direction side : new Direction[] {looking, looking.getClockWise(), looking.getCounterClockWise(), looking.getOpposite()}) {
			if (belongsTo(level.getBlockState(pos.relative(side)))) {
				facing = side;
				break;
			}
		}

		return defaultBlockState().setValue(FACING, facing).setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		return super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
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
		// Not with a wall right above it, where the player would suffocate.
		if (player.isSecondaryUseActive() || player.isPassenger() || level.getBlockState(pos.above()).isSuffocating(level, pos.above())) {
			return InteractionResult.PASS;
		}

		if (level instanceof ServerLevel server && !SeatEntity.sit(server, pos, state, this, player)) {
			return InteractionResult.PASS;
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, CUSHION, WATERLOGGED);
	}
}
