package com.jehomestead.block;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.util.CommonColors;

/**
 * A glass pane with a pattern. Windows of the same design join into one, whatever the color of their glass:
 * the pattern goes on, and only the outside gets a frame. The client's WindowModel finds out where that is.
 */
public class WindowBlock extends IronBarsBlock {
	public static final BooleanProperty WHITE_FRAME = BooleanProperty.create("white_frame");
	private static final int MAX_DYED = 1024;

	private final WindowDesign design;

	public WindowBlock(WindowDesign design, Properties properties) {
		super(properties);
		this.design = design;
		registerDefaultState(defaultBlockState().setValue(WHITE_FRAME, false));
	}

	public WindowDesign design() {
		return design;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WHITE_FRAME);
	}

	/** Whether two windows next to each other look like one. */
	public static boolean joins(BlockState state, BlockState other) {
		return state.getBlock() instanceof WindowBlock window && other.getBlock() instanceof WindowBlock neighbor
				&& window.design == neighbor.design && state.getValue(WHITE_FRAME) == other.getValue(WHITE_FRAME);
	}

	/** A new part gets the same frame as the window that it is added to. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState white = super.getStateForPlacement(context).setValue(WHITE_FRAME, true);

		for (Direction direction : Direction.values()) {
			if (joins(white, context.getLevel().getBlockState(context.getClickedPos().relative(direction)))) {
				return white;
			}
		}

		return white.setValue(WHITE_FRAME, false);
	}

	/** White dye turns the frame of the whole window white, black dye turns it dark again. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		Boolean white = frameColor(stack);

		if (white == null || white == state.getValue(WHITE_FRAME) || !player.mayBuild()) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		if (!level.isClientSide()) {
			for (BlockPos part : wholeWindow(level, pos)) {
				level.setBlock(part, level.getBlockState(part).setValue(WHITE_FRAME, white), Block.UPDATE_CLIENTS);
			}

			level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
			stack.consume(1, player);
		}

		return InteractionResult.SUCCESS;
	}

	private static @Nullable Boolean frameColor(ItemStack stack) {
		return stack.is(Items.DYE.white()) ? Boolean.TRUE : stack.is(Items.DYE.black()) ? Boolean.FALSE : null;
	}

	private static Set<BlockPos> wholeWindow(BlockGetter level, BlockPos start) {
		Set<BlockPos> window = new HashSet<>(Set.of(start));
		Queue<BlockPos> next = new ArrayDeque<>(window);

		while (!next.isEmpty()) {
			BlockPos pos = next.remove();

			for (Direction direction : Direction.values()) {
				BlockPos neighbor = pos.relative(direction);

				if (window.size() < MAX_DYED && !window.contains(neighbor) && joins(level.getBlockState(pos), level.getBlockState(neighbor))) {
					window.add(neighbor);
					next.add(neighbor);
				}
			}
		}

		return window;
	}

	/** One with colored glass, which colors the beam of a beacon too. */
	public static class Stained extends WindowBlock implements BeaconBeamBlock {
		private final DyeColor color;

		public Stained(WindowDesign design, DyeColor color, Properties properties) {
			super(design, properties);
			this.color = color;
		}

		@Override
		public int getColor() {
			return CommonColors.TEXTURE_TINT_COLORS.pick(color);
		}
	}
}
