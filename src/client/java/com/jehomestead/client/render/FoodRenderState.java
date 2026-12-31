package com.jehomestead.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

public class FoodRenderState extends BlockEntityRenderState {
	/** Fits a 16 pixel sprite into the plate's 10 pixel wide hollow. */
	private static final float SPRITE_SCALE = 10 / 16.0F;
	/** Sprites are 1 pixel thick before scaling. The rest avoids flickering. */
	private static final float SPRITE_HEIGHT = SPRITE_SCALE / 2 / 16.0F + 0.001F;

	public final ItemStackRenderState food = new ItemStackRenderState();
	/** Whether the food has its own 3D model, rather than being shown as its flat sprite. */
	public boolean hasModel;
	/** How many pixels above the bottom of the block the model starts. */
	public float base;
	public Direction facing = Direction.NORTH;
	/** How many pixels higher than on a plate it is. */
	public float raised;
	public int count;
	/** Whether it is on a cake stand, and whether it is a big baked good. */
	public boolean onStand;
	public boolean whole;

	/** The scale, or a smaller one if the food would need more space than these pixels. */
	float fit(float scale, float width, float height, float depth) {
		if (!hasModel) {
			return Math.min(scale, Math.min(width, depth) / 16 / SPRITE_SCALE);
		}

		AABB size = food.getModelBoundingBox();
		return (float) Math.min(scale, Math.min(width / 16 / size.getXsize(), Math.min(height / 16 / size.getYsize(), depth / 16 / size.getZsize())));
	}

	/**
	 * Draws the food standing on a point given in pixels. Its front is towards positive z.
	 *
	 * @param scale compared with its size on a plate
	 */
	void submit(PoseStack poseStack, SubmitNodeCollector collector, float x, float y, float z, float scale) {
		poseStack.pushPose();
		poseStack.translate(x / 16, y / 16, z / 16);
		poseStack.scale(scale, scale, scale);

		if (hasModel) {
			// Item models are drawn around their center.
			poseStack.translate(0, 0.5F - base / 16, 0);
		} else {
			poseStack.translate(0, SPRITE_HEIGHT, 0);
			poseStack.rotateDegrees(Axis.YP, 180);
			poseStack.rotateDegrees(Axis.XP, 90);
			poseStack.scale(SPRITE_SCALE, SPRITE_SCALE, SPRITE_SCALE);
		}

		food.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
}
