package com.jehomestead.client.render;

import com.jehomestead.block.BakersOvenBlock;
import com.jehomestead.block.BakersOvenBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Draws what bakes behind the window and what cools on the worktop. The oven itself is an ordinary block model. */
public class BakersOvenRenderer implements BlockEntityRenderer<BakersOvenBlockEntity, BakersOvenRenderState> {
	/** Fits foods from plates onto the baking tray. */
	private static final float SCALE = 0.5F;
	/** Those models start one pixel above the ground, and are drawn around their center. */
	private static final float MODEL_HEIGHT = 7 * SCALE;
	private static final float SPRITE_SCALE = 6 / 16.0F;
	private static final float SPRITE_HEIGHT = SPRITE_SCALE / 2 + 0.02F;
	/** In pixels, for an oven that faces north: the middle of the baking tray and of each place on the worktop. */
	private static final Vec3 TRAY = new Vec3(8, 3.5, 5.5);
	private static final Vec3[] PLACES = {new Vec3(11.75, 16, 3.5), new Vec3(4.25, 16, 3.5), new Vec3(11.75, 16, 8.75), new Vec3(4.25, 16, 8.75)};

	private final ItemModelResolver itemModelResolver;

	public BakersOvenRenderer(BlockEntityRendererProvider.Context context) {
		itemModelResolver = context.itemModelResolver();
	}

	@Override
	public BakersOvenRenderState createRenderState() {
		return new BakersOvenRenderState();
	}

	@Override
	public void extractRenderState(BakersOvenBlockEntity oven, BakersOvenRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(oven, state, partialTick, cameraPos, crumbling);
		state.facing = oven.getBlockState().getValue(BakersOvenBlock.FACING);

		if (oven.getLevel() != null) {
			state.covered = !oven.getLevel().getBlockState(oven.getBlockPos().above()).isAir();
			state.lightAbove = LightCoordsUtil.getLightCoords(oven.getLevel(), oven.getBlockPos().above());
		}

		FoodRenderer.extractFood(itemModelResolver, state.baking, oven.getGood(), "plated", oven, BakersOvenBlockEntity.COOLING_PLACES);

		for (int place = 0; place < BakersOvenBlockEntity.COOLING_PLACES; place++) {
			FoodRenderer.extractFood(itemModelResolver, state.cooling.get(place), oven.getCooling(place), "plated", oven, place);
		}
	}

	@Override
	public void submit(BakersOvenRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		submit(state, state.baking, TRAY, state.lightCoords, poseStack, collector);

		for (int place = 0; place < PLACES.length && !state.covered; place++) {
			submit(state, state.cooling.get(place), PLACES[place], state.lightAbove, poseStack, collector);
		}
	}

	private static void submit(BakersOvenRenderState state, FoodRenderState food, Vec3 place, int light, PoseStack poseStack, SubmitNodeCollector collector) {
		if (food.food.isEmpty()) {
			return;
		}

		poseStack.pushPose();
		poseStack.translate(0.5F, 0, 0.5F);
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.facing.toYRot());
		poseStack.translate((place.x - 8) / 16, (place.y + (food.hasModel ? MODEL_HEIGHT : SPRITE_HEIGHT)) / 16, (place.z - 8) / 16);

		if (food.hasModel) {
			poseStack.scale(SCALE, SCALE, SCALE);
		} else {
			poseStack.rotateDegrees(Axis.YP, 180);
			poseStack.rotateDegrees(Axis.XP, 90);
			poseStack.scale(SPRITE_SCALE, SPRITE_SCALE, SPRITE_SCALE);
		}

		food.food.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
}
