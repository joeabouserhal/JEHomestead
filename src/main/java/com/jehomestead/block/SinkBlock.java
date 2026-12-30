package com.jehomestead.block;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A counter with a basin in its top. Its tap never runs dry. */
public class SinkBlock extends CounterBlock {
	private static final VoxelShape BASIN = Block.box(4, 10, 4, 12, 16, 12);
	private static final Map<Direction, VoxelShape> TAPS = Shapes.rotateHorizontal(Shapes.or(
			Block.box(7, 16, 13, 9, 19, 15), Block.box(7, 19, 8, 9, 21, 15)));

	private final Function<BlockState, VoxelShape> shapes;

	public SinkBlock(Properties properties) {
		super(properties);
		shapes = getShapeForEachState(state -> Shapes.or(getOcclusionShape(state), TAPS.get(state.getValue(FACING))), Countertop.PROPERTY);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.apply(state);
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState state) {
		return Shapes.join(outline(state), BASIN, BooleanOp.ONLY_FIRST);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.is(Items.BUCKET)) {
			return exchange(stack, level, pos, player, hand, new ItemStack(Items.WATER_BUCKET), SoundEvents.BUCKET_FILL, true);
		} else if (stack.is(Items.GLASS_BOTTLE)) {
			return exchange(stack, level, pos, player, hand, PotionContents.createItemStack(Items.POTION, Potions.WATER), SoundEvents.BOTTLE_FILL, true);
		} else if (stack.is(Items.WATER_BUCKET)) {
			return exchange(stack, level, pos, player, hand, new ItemStack(Items.BUCKET), SoundEvents.BUCKET_EMPTY, false);
		}

		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	private static InteractionResult exchange(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack result, SoundEvent sound, boolean fills) {
		if (level instanceof ServerLevel server) {
			player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, result));
			level.playSound(null, pos, sound, SoundSource.BLOCKS);
			level.gameEvent(null, fills ? GameEvent.FLUID_PICKUP : GameEvent.FLUID_PLACE, pos);
			server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.12, 0, 0.12, 0);
		}

		return InteractionResult.SUCCESS;
	}
}
