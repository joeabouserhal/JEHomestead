package com.jehomestead.block;

import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Food standing on its own: a bowl, a jar, or a whole baked good. These blocks have no items: sneak and use the food
 * itself to place it, and use an empty hand to pick it up. The whole item is kept, so a suspicious stew keeps its effects.
 */
public class PlacedFoodBlock extends FoodHolderBlock {
	public PlacedFoodBlock(VoxelShape shape, Properties properties) {
		super(shape, properties);
	}

	/** The block for a whole baked good, or for a food that leaves an empty bowl or bottle behind when eaten. Null for other items. */
	@Nullable
	public static Block forItem(ItemStack stack) {
		// Blocks such as vanilla's cake know how to place themselves.
		if (Sliceable.of(stack) != null) {
			return stack.getItem() instanceof BlockItem ? null : ModBlocks.PLACED_GOOD;
		}

		UseRemainder remainder = stack.get(DataComponents.USE_REMAINDER);

		if (remainder == null || !isEdible(stack)) {
			return null;
		}

		Item container = remainder.convertInto().item().value();
		return container == Items.BOWL ? ModBlocks.PLACED_BOWL : container == Items.GLASS_BOTTLE ? ModBlocks.PLACED_JAR : null;
	}

	/** Runs when a player uses any item on any block. Without sneaking, food is eaten as usual. */
	public static InteractionResult place(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		return player.isSecondaryUseActive() && !player.isSpectator() ? place(new BlockPlaceContext(player, hand, stack, hit)) : InteractionResult.PASS;
	}

	public static InteractionResult place(BlockPlaceContext context) {
		Player player = context.getPlayer();
		Level level = context.getLevel();
		ItemStack stack = context.getItemInHand();
		Block block = forItem(stack);

		// Other mods can have food in bowls that is a block of its own.
		if (block == null || player == null || stack.getItem() instanceof BlockItem) {
			return InteractionResult.PASS;
		}

		BlockPos pos = context.getClickedPos();
		BlockState state = block.getStateForPlacement(context);

		if (!context.canPlace() || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), stack)
				|| !state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, CollisionContext.placementContext(player))
				|| !level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE)) {
			return InteractionResult.PASS;
		}

		if (player instanceof ServerPlayer serverPlayer) {
			CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, pos, stack);
			player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
		}

		if (level.getBlockEntity(pos) instanceof FoodBlockEntity holder) {
			holder.setFood(stack.consumeAndReturn(1, player));
		}

		BlockSoundSet sounds = state.getSounds(level);
		sounds.placeSound().ifPresent(sound ->
				level.playSound(player, pos, sound, SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8F));
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
		return InteractionResult.SUCCESS;
	}

	/** Runs when a player uses a knife on vanilla's cake, also with a candle on it, and cuts off a slice. */
	public static InteractionResult cutCake(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack knife = player.getItemInHand(hand);
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		boolean candle = state.getBlock() instanceof CandleCakeBlock;

		if (!knife.is(CuttingBoardBlock.KNIVES) || !candle && !state.is(Blocks.CAKE) || player.isSecondaryUseActive() || player.isSpectator()
				|| !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), knife)) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			BlockState cake = candle ? Blocks.CAKE.defaultBlockState() : state;
			int bites = cake.getValue(CakeBlock.BITES);

			if (candle) {
				dropResources(state, level, pos);
			}

			if (bites < CakeBlock.MAX_BITES) {
				level.setBlockAndUpdate(pos, cake.setValue(CakeBlock.BITES, bites + 1));
			} else {
				level.removeBlock(pos, false);
			}

			give(player, new ItemStack(ModItems.CAKE_SLICE));
			useKnife(knife, level, pos, player, hand);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onFoodTaken(Level level, BlockPos pos) {
		level.removeBlock(pos, false);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// Like other blocks, it drops nothing when broken in creative mode.
		if (!level.isClientSide() && player.preventsBlockDrops() && level.getBlockEntity(pos) instanceof FoodBlockEntity holder) {
			holder.setFood(ItemStack.EMPTY);
		}

		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return level.getBlockEntity(pos) instanceof FoodBlockEntity holder ? holder.getRemains().copyWithCount(1) : ItemStack.EMPTY;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FoodBlockEntity(ModBlocks.PLACED_FOOD_ENTITY, pos, state);
	}
}
