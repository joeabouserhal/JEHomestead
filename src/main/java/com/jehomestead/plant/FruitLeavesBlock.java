package com.jehomestead.plant;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FallingParticlesLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Leaves that bear fruit. Right-clicking ripe ones drops the fruit, after which they
 * flower and ripen again. Fruit only grows on leaves that are close enough to a log to
 * stay alive, so leaves placed on their own never produce any.
 */
public class FruitLeavesBlock extends FallingParticlesLeavesBlock implements BonemealableBlock {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
	public static final int BARE = 0;
	public static final int FLOWERING = 1;
	public static final int RIPE = 2;
	/** A block gets a random tick about every 68 seconds, so each of the two steps takes about 10 minutes. */
	private static final int GROWTH_ODDS = 9;

	private final ResourceKey<LootTable> harvest;
	private final Optional<ParticleOptions> fallingLeaf;

	/**
	 * @param harvest what is picked from ripe leaves
	 * @param fallingLeaf the leaf that drifts down, or empty for one in the color of the foliage
	 */
	public FruitLeavesBlock(ResourceKey<LootTable> harvest, float fallingLeafChance, Optional<ParticleOptions> fallingLeaf, BlockBehaviour.Properties properties) {
		super(fallingLeafChance, Optional.empty(), properties);
		this.harvest = harvest;
		this.fallingLeaf = fallingLeaf;
		registerDefaultState(defaultBlockState().setValue(AGE, BARE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AGE);
	}

	/** Turns a tree's leaves into these, mostly ripe. */
	public BlockState bearingFruit(BlockState leaves, RandomSource random) {
		int roll = random.nextInt(10);
		return withPropertiesOf(leaves).setValue(AGE, roll < 7 ? RIPE : roll < 9 ? FLOWERING : BARE);
	}

	private static boolean canGrow(BlockState state) {
		return state.getValue(AGE) < RIPE && state.getValue(DISTANCE) < DECAY_DISTANCE;
	}

	private static void setAge(ServerLevel level, BlockPos pos, BlockState state, int age) {
		BlockState changed = state.setValue(AGE, age);
		level.setBlock(pos, changed, UPDATE_CLIENTS);
		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(changed));
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return super.isRandomlyTicking(state) || canGrow(state);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		super.randomTick(state, level, pos, random);
		if (canGrow(state) && random.nextInt(GROWTH_ODDS) == 0) {
			setAge(level, pos, state, state.getValue(AGE) + 1);
		}
	}

	/** Lets bone meal through while there is still something to grow. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (state.getValue(AGE) < RIPE && stack.is(Items.BONE_MEAL)) {
			return InteractionResult.PASS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (state.getValue(AGE) < RIPE) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel serverLevel) {
			// Out of the side that was clicked, so the fruit does not get stuck in the leaves.
			dropFromBlockInteractLootTable(serverLevel, harvest, pos, state, null, null, player,
					(dropLevel, drop) -> popResourceFromFace(dropLevel, pos, hit.getDirection(), drop));
			serverLevel.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8F + serverLevel.getRandom().nextFloat() * 0.4F);
			setAge(serverLevel, pos, state, BARE);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
		return canGrow(state);
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		setAge(level, pos, state, state.getValue(AGE) + 1);
	}

	@Override
	protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
		ParticleUtils.spawnParticleBelow(level, pos, random,
				fallingLeaf.orElseGet(() -> ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, level.getClientLeafTintColor(pos))));
	}
}
