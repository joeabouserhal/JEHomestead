package com.jehomestead.picture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** Hangs on walls like vanilla's paintings, and stands on top of blocks. */
public class PictureFrameItem extends Item {
	public PictureFrameItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Direction side = context.getClickedFace();
		BlockPos pos = context.getClickedPos().relative(side);
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		Level level = context.getLevel();

		if (side == Direction.DOWN || level.isOutsideBuildHeight(pos) || player != null && !player.mayUseItemAt(pos, side, stack)) {
			return InteractionResult.FAIL;
		}

		boolean standing = side == Direction.UP;
		PictureFrameEntity frame = new PictureFrameEntity(level, pos, standing ? context.getHorizontalDirection().getOpposite() : side, standing, PictureFrames.of(this));
		FrameContents contents = stack.getOrDefault(PictureFrames.CONTENTS, FrameContents.EMPTY);
		FrameSize size = standing ? FrameSize.SMALL_SQUARE : contents.size();
		BlockPos room = frame.findRoom(size);

		if (room == null) {
			// It may have been larger on the wall that it comes from.
			size = FrameSize.SMALL_SQUARE;
			room = frame.findRoom(size);

			if (room == null) {
				return InteractionResult.CONSUME;
			}
		}

		frame.resize(size, room);
		frame.setPhoto(contents.photo());

		if (player != null) {
			frame.setOwner(player);
		}

		EntityType.<PictureFrameEntity>createDefaultStackConfig(level, stack, player).apply(frame);

		if (!level.isClientSide()) {
			frame.playPlacementSound();
			level.gameEvent(player, GameEvent.ENTITY_PLACE, frame.position());
			level.addFreshEntity(frame);
		}

		stack.shrink(1);
		return InteractionResult.SUCCESS;
	}
}
