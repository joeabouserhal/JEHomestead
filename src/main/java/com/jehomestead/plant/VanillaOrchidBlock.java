package com.jehomestead.plant;

import java.util.Map;

import com.jehomestead.JEHomestead;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Climbs the side of a log and grows like cocoa: leaves, then flowers, then pods. Right-clicking ripe ones picks the pods, after which they grow again. */
public class VanillaOrchidBlock extends CocoaBlock {
	public static final ResourceKey<LootTable> HARVEST = ResourceKey.create(Registries.LOOT_TABLE, JEHomestead.id("harvest/vanilla_orchid"));
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(1, 0, 0, 15, 16, 5));

	public VanillaOrchidBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** Any log will do, while cocoa needs one from the jungle. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.relative(state.getValue(FACING))).is(BlockTags.LOGS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	/** Lets bone meal through while there is still something to grow. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (state.getValue(AGE) < MAX_AGE && stack.is(Items.BONE_MEAL)) {
			return InteractionResult.PASS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (state.getValue(AGE) < MAX_AGE) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel serverLevel) {
			// Away from the log, so the pods do not get stuck in it.
			dropFromBlockInteractLootTable(serverLevel, HARVEST, pos, state, null, null, player,
					(dropLevel, drop) -> popResourceFromFace(dropLevel, pos, state.getValue(FACING).getOpposite(), drop));
			serverLevel.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8F + serverLevel.getRandom().nextFloat() * 0.4F);
			BlockState picked = state.setValue(AGE, 0);
			serverLevel.setBlock(pos, picked, UPDATE_CLIENTS);
			serverLevel.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
		}
		return InteractionResult.SUCCESS;
	}
}
