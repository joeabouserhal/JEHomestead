package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.CommonColors;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** A glass pane with a pattern. The client's WindowModel draws it. */
public class WindowBlock extends IronBarsBlock implements PatternedGlass {
	private final WindowDesign design;

	public WindowBlock(WindowDesign design, Properties properties) {
		super(properties);
		this.design = design;
		registerDefaultState(defaultBlockState().setValue(Trim.PROPERTY, Trim.BLACK));
	}

	@Override
	public WindowDesign design() {
		return design;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(Trim.PROPERTY);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return PatternedGlass.changeTrim(stack, state, level, pos, player) ? InteractionResult.SUCCESS
				: super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return Trim.pick(state, Trim.PROPERTY);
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
