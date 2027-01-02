package com.jehomestead.client.picture;

import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrames;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.Direction;

public class PictureFrameRenderState extends EntityRenderState {
	Direction facing = Direction.NORTH;
	PictureFrames.Style style = PictureFrames.ALL.getFirst();
	FrameSize size = FrameSize.SMALL_SQUARE;
	boolean standing;
	/** Of each block that it covers, row by row from the lower left. */
	int[] light = new int[0];
}
