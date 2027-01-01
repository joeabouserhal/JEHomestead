package com.jehomestead.block;

import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Thin candles that work like vanilla's, but up to nine stand in one block. Vanilla's own block only knows four. */
public class ChurchCandleBlock extends AbstractCandleBlock implements SimpleWaterloggedBlock {
	/** In the order in which they are placed. The model and the flames are made from this list too. */
	public static final List<Candle> PLACES = List.of(
			new Candle(8, 8, 10), new Candle(4.5, 9.5, 8), new Candle(10.5, 5, 9),
			new Candle(11, 11, 7), new Candle(6, 5, 11), new Candle(7.5, 12, 9),
			new Candle(13, 8, 8), new Candle(3, 6, 7), new Candle(8.5, 2.5, 10));
	public static final IntegerProperty CANDLES = IntegerProperty.create("candles", 1, PLACES.size());
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final List<VoxelShape> SHAPES = IntStream.rangeClosed(1, PLACES.size()).mapToObj(ChurchCandleBlock::around).toList();

	/** The middle of a candle and its height without the wick, in pixels. */
	public record Candle(double x, double z, int height) {
		private Vec3 flame() {
			return new Vec3(x, height + 2, z).scale(1 / 16.0);
		}
	}

	public ChurchCandleBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(CANDLES, 1).setValue(LIT, false).setValue(WATERLOGGED, false));
	}

	/** They are thinner than vanilla's, so each gives half as much light. */
	static int light(BlockState state) {
		return state.getValue(LIT) ? (3 * state.getValue(CANDLES) + 1) / 2 : 0;
	}

	private static VoxelShape around(int candles) {
		List<Candle> placed = PLACES.subList(0, candles);
		return Block.box(placed.stream().mapToDouble(Candle::x).min().orElseThrow() - 1, 0, placed.stream().mapToDouble(Candle::z).min().orElseThrow() - 1,
				placed.stream().mapToDouble(Candle::x).max().orElseThrow() + 1, placed.stream().mapToInt(Candle::height).max().orElseThrow(),
				placed.stream().mapToDouble(Candle::z).max().orElseThrow() + 1);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CANDLES, LIT, WATERLOGGED);
	}

	@Override
	protected Iterable<Vec3> getParticleOffsets(BlockState state) {
		return PLACES.subList(0, state.getValue(CANDLES)).stream().map(Candle::flame).toList();
	}

	/** Every candle burns, but all of them together smoke and crackle only as much as one of vanilla's. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}

		Vec3 corner = Vec3.atLowerCornerOf(pos);
		int count = state.getValue(CANDLES);

		for (Candle candle : PLACES.subList(0, count)) {
			Vec3 flame = corner.add(candle.flame());
			level.addParticle(ParticleTypes.SMALL_FLAME, flame.x, flame.y, flame.z, 0, 0, 0);
		}

		if (random.nextFloat() < 0.3F) {
			Vec3 smoke = corner.add(PLACES.get(random.nextInt(count)).flame());
			level.addParticle(ParticleTypes.SMOKE, smoke.x, smoke.y, smoke.z, 0, 0, 0);
		}

		if (random.nextFloat() < 0.17F) {
			level.playLocalSound(pos, SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, 1 + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F, false);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(CANDLES) - 1);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty() && player.getAbilities().mayBuild && state.getValue(LIT)) {
			extinguish(player, state, level, pos);
			return InteractionResult.SUCCESS;
		}

		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && state.getValue(CANDLES) < PLACES.size()
				|| super.canBeReplaced(state, context);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState there = context.getClickedBlockState();
		return there.is(this) ? there.cycle(CANDLES) : defaultBlockState().setValue(WATERLOGGED, context.getClickedFluidState().isSourceOfType(Fluids.WATER));
	}

	@Override
	protected boolean canBeLit(BlockState state) {
		return !state.getValue(WATERLOGGED) && super.canBeLit(state);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP);
	}

	/** Unlike vanilla's, they fall when what they stand on is taken away. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
		if (state.getValue(WATERLOGGED) || !fluid.isSourceOfType(Fluids.WATER)) {
			return false;
		}

		BlockState wet = state.setValue(WATERLOGGED, true);

		if (state.getValue(LIT)) {
			extinguish(null, wet, level, pos);
		} else {
			level.setBlockAndUpdate(pos, wet);
		}

		level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
		return true;
	}
}
