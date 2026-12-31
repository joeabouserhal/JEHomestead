package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block that shows one food item, which can be picked up with an empty hand.
 *
 * <p>Big baked goods are eaten slice by slice instead. A knife cuts off a slice to keep, and sneaking picks up the rest.
 */
public abstract class FoodHolderBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
	/** The direction the player was looking, which is where the top of the food points. */
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private final VoxelShape shape;

	protected FoodHolderBlock(VoxelShape shape, Properties properties) {
		super(properties);
		this.shape = shape;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
	}

	/** Whether this can be eaten. Fish buckets have food values too, but are not consumable. */
	public static boolean isEdible(ItemStack stack) {
		return stack.has(DataComponents.FOOD) && stack.has(DataComponents.CONSUMABLE);
	}

	/** Called on the server when the food has been picked up. */
	protected void onFoodTaken(Level level, BlockPos pos) {
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (level.getBlockEntity(pos) instanceof FoodBlockEntity holder && holder.getSliceable() != null) {
			return stack.is(CuttingBoardBlock.KNIVES) ? cutSlice(holder, stack, level, pos, player, hand) : InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
	}

	private InteractionResult cutSlice(FoodBlockEntity holder, ItemStack knife, Level level, BlockPos pos, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			give(player, takeSlice(holder, level, pos));
			useKnife(knife, level, pos, player, hand);
		}

		return InteractionResult.SUCCESS;
	}

	/** On the server, after something was cut off. */
	static void useKnife(ItemStack knife, Level level, BlockPos pos, Player player, InteractionHand hand) {
		level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.8F, 1.3F);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		player.awardStat(Stats.ITEM_USED.get(knife.getItem()));
		knife.hurtAndBreak(1, player, hand);
	}

	static void give(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, Prediction.SERVER_ONLY);
		}
	}

	private ItemStack takeSlice(FoodBlockEntity holder, Level level, BlockPos pos) {
		ItemStack slice = holder.takeSlice();

		if (holder.getFood().isEmpty()) {
			onFoodTaken(level, pos);
		}

		return slice;
	}

	/** Does the same as eating the slice from the hand, but at once, like cake. */
	private InteractionResult eatSlice(FoodBlockEntity holder, Level level, BlockPos pos, Player player) {
		if (!player.canEat(false)) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			ItemStack slice = takeSlice(holder, level, pos);
			slice.get(DataComponents.CONSUMABLE).onConsume(level, player, slice);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof FoodBlockEntity holder) || holder.getFood().isEmpty()) {
			return InteractionResult.PASS;
		}

		if (holder.getSliceable() != null && !player.isSecondaryUseActive()) {
			return eatSlice(holder, level, pos, player);
		}

		if (!level.isClientSide()) {
			ItemStack food = holder.getRemains();
			holder.setFood(ItemStack.EMPTY);
			give(player, food);
			onFoodTaken(level, pos);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
		return defaultBlockState()
				.setValue(FACING, context.getHorizontalDirection())
				.setValue(WATERLOGGED, fluid.is(Fluids.WATER));
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}

		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, WATERLOGGED);
	}
}
