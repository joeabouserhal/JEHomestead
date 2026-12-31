package com.jehomestead.block;

import com.jehomestead.JEHomestead;
import com.jehomestead.item.Sliceable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** A plate for food. Use food on it to serve it; use an empty hand to take it back. */
public class PlateBlock extends FoodHolderBlock {
	/** Things that belong on a plate but aren't directly edible items, such as cake. */
	public static final TagKey<Item> PLATE_FOODS = TagKey.create(Registries.ITEM, JEHomestead.id("plate_foods"));

	public PlateBlock(Properties properties) {
		super(Block.box(1, 0, 1, 15, 1.5, 15), properties);
	}

	/** Anything edible and whole baked goods, but not what comes in its own bowl or jar. */
	public static boolean canHold(ItemStack stack) {
		return isEdible(stack) && PlacedFoodBlock.forItem(stack) == null || Sliceable.of(stack) != null || stack.is(PLATE_FOODS);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!canHold(stack) || !(level.getBlockEntity(pos) instanceof FoodBlockEntity plate) || !plate.getFood().isEmpty()) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		if (!level.isClientSide()) {
			plate.setFood(stack.consumeAndReturn(1, player));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FoodBlockEntity(ModBlocks.PLATE_ENTITY, pos, state);
	}
}
