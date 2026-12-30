package com.jehomestead.client.render;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.FreezerBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

/** Draws the lid, which swings like a chest's. The rest of the freezer is an ordinary block model. */
public class FreezerRenderer implements BlockEntityRenderer<FreezerBlockEntity, FreezerRenderState> {
	private static final Identifier LID = JEHomestead.id("chest_freezer_lid");
	private static final float HINGE_HEIGHT = 11 / 16.0F;
	private static final float HINGE_DEPTH = 14 / 16.0F;
	private static final float OPEN_DEGREES = 78;

	private final ItemModelResolver itemModelResolver;

	public FreezerRenderer(BlockEntityRendererProvider.Context context) {
		itemModelResolver = context.itemModelResolver();
	}

	@Override
	public FreezerRenderState createRenderState() {
		return new FreezerRenderState();
	}

	@Override
	public void extractRenderState(FreezerBlockEntity freezer, FreezerRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(freezer, state, partialTick, cameraPos, crumbling);
		BlockState block = freezer.getBlockState();
		ChestType type = block.getValue(ChestBlock.TYPE);
		state.facing = block.getValue(ChestBlock.FACING);

		// Both halves move together, and are equally bright.
		var halves = ModBlocks.FREEZER.combine(block, freezer.getLevel(), freezer.getBlockPos(), true);
		float closed = 1 - halves.apply(ChestBlock.opennessCombiner(freezer)).get(partialTick);
		state.open = 1 - closed * closed * closed;

		if (type != ChestType.SINGLE) {
			state.lightCoords = halves.apply(new BrightnessCombiner<>()).applyAsInt(state.lightCoords);
		}

		ItemStack lid = new ItemStack(ModBlocks.FREEZER_ITEM);
		lid.set(DataComponents.ITEM_MODEL, type == ChestType.SINGLE ? LID : LID.withSuffix("_" + type.getSerializedName()));
		itemModelResolver.updateForTopItem(state.lid, lid, ItemDisplayContext.NONE, freezer.getLevel(), null, 0);
	}

	@Override
	public void submit(FreezerRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.5F, 0.5F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.facing.toYRot());
		poseStack.translate(0, HINGE_HEIGHT - 0.5F, HINGE_DEPTH - 0.5F);
		poseStack.rotateDegrees(Axis.XP, state.open * OPEN_DEGREES);
		poseStack.translate(0, 0.5F - HINGE_HEIGHT, 0.5F - HINGE_DEPTH);
		state.lid.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	/** Seen from further away than a chest, because the rest of the freezer doesn't disappear. */
	@Override
	public int getViewDistance() {
		return 256;
	}
}
