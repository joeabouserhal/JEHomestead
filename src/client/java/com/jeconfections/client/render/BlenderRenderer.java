package com.jeconfections.client.render;

import com.jeconfections.block.BlenderBlock;
import com.jeconfections.block.BlenderBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws the fruit in the jar, which whirls around while the blender runs. The blender itself is an ordinary block model. */
public class BlenderRenderer implements BlockEntityRenderer<BlenderBlockEntity, BlenderRenderState> {
	/** Shrinks the models of foods on plates until three fit in the jar. */
	private static final float MODEL_SCALE = 0.38F;
	private static final float SPRITE_SCALE = 0.25F;
	/** How far above the ground the middle of those models is, compared with the middle of the block. */
	private static final float MODEL_MIDDLE = -5 / 16.0F;
	private static final float DISTANCE = 1.9F / 16;
	private static final float RESTING_HEIGHT = 7.6F / 16;
	private static final float RUNNING_HEIGHT = 8.8F / 16;
	private static final float DEGREES_PER_TICK = 31;

	private final ItemModelResolver itemModelResolver;

	public BlenderRenderer(BlockEntityRendererProvider.Context context) {
		itemModelResolver = context.itemModelResolver();
	}

	@Override
	public BlenderRenderState createRenderState() {
		return new BlenderRenderState();
	}

	@Override
	public void extractRenderState(BlenderBlockEntity blender, BlenderRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(blender, state, partialTick, cameraPos, crumbling);
		state.facing = blender.getBlockState().getValue(BlenderBlock.FACING);
		state.running = blender.getBlockState().getValue(BlenderBlock.LIT);
		// Starts over every minute, a whole number of turns, to stay precise in old worlds.
		state.time = blender.getLevel() == null ? 0 : blender.getLevel().getGameTime() % 1440 + partialTick;

		for (int slot = 0; slot < BlenderBlockEntity.FRUITS; slot++) {
			FoodRenderer.extractFood(itemModelResolver, state.fruit.get(slot), blender.getFruit().get(slot), "plated", blender, slot);
		}
	}

	@Override
	public void submit(BlenderRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		float turn = state.running ? state.time * DEGREES_PER_TICK : 0;

		for (int slot = 0; slot < state.fruit.size(); slot++) {
			FoodRenderState fruit = state.fruit.get(slot);

			if (fruit.food.isEmpty()) {
				continue;
			}

			float bob = state.running ? Mth.sin(state.time * 0.6F + slot * 2.1F) * 1.2F / 16 : 0;
			poseStack.pushPose();
			poseStack.translate(0.5F, (state.running ? RUNNING_HEIGHT : RESTING_HEIGHT) + bob, 0.5F);
			poseStack.rotateDegrees(Axis.YP, 180.0F - state.facing.toYRot() + slot * 120 - turn);
			poseStack.translate(0, 0, -DISTANCE);
			poseStack.rotateDegrees(Axis.XP, state.running ? 35 : 15);

			if (fruit.hasModel) {
				poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
				poseStack.translate(0, -MODEL_MIDDLE, 0);
			} else {
				poseStack.scale(SPRITE_SCALE, SPRITE_SCALE, SPRITE_SCALE);
			}

			fruit.food.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
	}
}
