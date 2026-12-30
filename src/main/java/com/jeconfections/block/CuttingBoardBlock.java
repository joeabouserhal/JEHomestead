package com.jeconfections.block;

import java.util.Map;

import com.jeconfections.JEConfections;
import com.jeconfections.recipe.CuttingRecipe;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Put something on it, then use a knife to cut it. Use an empty hand to take it back. */
public class CuttingBoardBlock extends FoodHolderBlock {
	public static final TagKey<Item> KNIVES = TagKey.create(Registries.ITEM, JEConfections.id("knives"));

	private static final VoxelShape NORTH = Shapes.or(Block.box(2, 0, 3, 14, 1, 13), Block.box(14, 0, 6, 16, 1, 10));
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(NORTH);

	public CuttingBoardBlock(Properties properties) {
		super(NORTH, properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof FoodBlockEntity board)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		if (board.getFood().isEmpty()) {
			return CuttingRecipe.find(level, stack).isPresent()
					? place(board, stack, level, pos, player)
					: super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		if (stack.is(KNIVES)) {
			return cut(board, stack, level, pos, player, hand);
		}

		if (hand == InteractionHand.MAIN_HAND && CuttingRecipe.find(level, stack).isPresent()) {
			// Holding more meat: cut with a knife in the other hand, and never take a bite of the raw meat by accident.
			ItemStack other = player.getOffhandItem();

			if (!other.is(KNIVES)) {
				return InteractionResult.CONSUME;
			}

			// The game only counts the meat as used, but the advancement for cutting looks for the knife.
			if (player instanceof ServerPlayer serverPlayer) {
				CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, other);
			}

			return cut(board, other, level, pos, player, InteractionHand.OFF_HAND);
		}

		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	private static InteractionResult place(FoodBlockEntity board, ItemStack stack, Level level, BlockPos pos, Player player) {
		if (!level.isClientSide()) {
			board.setFood(stack.consumeAndReturn(1, player));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	private static InteractionResult cut(FoodBlockEntity board, ItemStack knife, Level level, BlockPos pos, Player player, InteractionHand hand) {
		ItemStack food = board.getFood();
		var recipe = CuttingRecipe.find(level, food);

		if (recipe.isEmpty()) {
			return InteractionResult.PASS;
		}

		if (level instanceof ServerLevel server) {
			ItemStack pieces = recipe.get().value().assemble(new SingleRecipeInput(food));
			server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.getItem()),
					pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 8, 0.15, 0.05, 0.15, 0.05);
			board.setFood(ItemStack.EMPTY);
			Block.popResource(level, pos, pieces);
			level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.8F, 1.3F);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
			player.awardStat(Stats.ITEM_USED.get(knife.getItem()));
			knife.hurtAndBreak(1, player, hand);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FoodBlockEntity(ModBlocks.CUTTING_BOARD_ENTITY, pos, state);
	}
}
