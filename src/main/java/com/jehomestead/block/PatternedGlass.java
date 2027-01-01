package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * What windows and glass blocks have in common. Those of the same design and trim join into one, whatever the color of their glass:
 * the pattern goes on, and only the outside gets a frame. The client's models find out where that is.
 */
public interface PatternedGlass {
	WindowDesign design();

	/** Whether two blocks next to each other look like one. Windows are thinner than glass blocks, so those two don't join. */
	static boolean joins(BlockState state, BlockState other) {
		return state.getBlock() instanceof PatternedGlass glass && other.getBlock() instanceof PatternedGlass neighbor
				&& glass.design() == neighbor.design() && state.getValue(Trim.PROPERTY) == other.getValue(Trim.PROPERTY)
				&& glass instanceof WindowBlock == neighbor instanceof WindowBlock;
	}

	/**
	 * Dye or a nugget changes the trim of the whole window.
	 *
	 * @return whether the item does that here
	 */
	static boolean changeTrim(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
		Trim trim = Trim.changedBy(stack);

		if (trim == null || trim == state.getValue(Trim.PROPERTY) || !player.mayBuild()) {
			return false;
		}

		if (!level.isClientSide()) {
			for (BlockPos part : Connected.find(level, pos, PatternedGlass::joins)) {
				level.setBlock(part, level.getBlockState(part).setValue(Trim.PROPERTY, trim), Block.UPDATE_CLIENTS);
			}

			level.playSound(null, pos, trim.nugget() == null ? SoundEvents.DYE_USE : SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
			stack.consume(1, player);
		}

		return true;
	}
}
