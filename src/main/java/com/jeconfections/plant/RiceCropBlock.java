package com.jeconfections.plant;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;

import org.jspecify.annotations.Nullable;

/** Planted under water. Has the same eight ages as vanilla's crops, and grows out of the water at the third. */
public class RiceCropBlock extends RiceBlock implements BonemealableBlock {
	public static final IntegerProperty AGE = CropBlock.AGE;
	private static final int TALL_AGE = 2;
	/** Makes it about as fast as a full field of wheat on wet farmland. */
	private static final int TICKS_PER_AGE = 6;

	public RiceCropBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AGE, 0));
	}

	@Override
	protected boolean isTall(BlockState state) {
		return state.getValue(AGE) >= TALL_AGE;
	}

	@Override
	protected int heightAboveWater(BlockState state) {
		return Math.min(15, 3 + state.getValue(AGE) * 2);
	}

	private static boolean isRipe(BlockState state) {
		return state.getValue(AGE) == CropBlock.MAX_AGE;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER));
	}

	/** The upper half comes later. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
	}

	/** Needs as much light as vanilla's crops, measured above the water. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return super.canSurvive(state, level, pos) && (!isLower(state) || level.getRawBrightness(pos.above(), 0) >= 8);
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return isLower(state) && !isRipe(state);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getRawBrightness(pos.above(), 0) >= 9 && random.nextInt(TICKS_PER_AGE) == 0 && canGrow(level, pos, state, 1)) {
			grow(level, pos, state, 1);
		}
	}

	private boolean canGrow(LevelReader level, BlockPos lower, BlockState state, int ages) {
		BlockState above = level.getBlockState(lower.above());
		return !isRipe(state) && state.getValue(WATERLOGGED) && (state.getValue(AGE) + ages < TALL_AGE || above.isAir() || above.is(this));
	}

	private void grow(ServerLevel level, BlockPos lower, BlockState state, int ages) {
		BlockState grown = state.setValue(AGE, Math.min(CropBlock.MAX_AGE, state.getValue(AGE) + ages));

		if (isTall(grown)) {
			level.setBlock(lower.above(), grown.setValue(HALF, DoubleBlockHalf.UPPER).setValue(WATERLOGGED, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}

		level.setBlock(lower, grown, Block.UPDATE_CLIENTS);
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
		BlockPos lower = isLower(state) ? pos : pos.below();
		BlockState lowerState = level.getBlockState(lower);
		return lowerState.is(this) && canGrow(level, lower, lowerState, TALL_AGE);
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		BlockPos lower = isLower(state) ? pos : pos.below();
		grow(level, lower, level.getBlockState(lower), Mth.nextInt(random, 2, 5));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AGE);
	}
}
