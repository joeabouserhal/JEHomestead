package com.jehomestead.client.render;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.FoodHolderBlock;
import com.jehomestead.block.TrayBlock;
import com.jehomestead.block.FoodBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the food on a plate, or food that was placed without one. The plate itself is an ordinary block model.
 *
 * <p>A food named {@code mod:name} is drawn with the item model {@code jehomestead:plated/mod/name}, or
 * {@code jehomestead:placed/mod/name} without a plate. {@code _3} is added when three slices are left. Their coordinates are those of the block. Foods without
 * one, such as those from other mods, are drawn as their usual sprite lying flat. Resource packs can add or
 * replace these models.
 */
public class FoodRenderer implements BlockEntityRenderer<FoodBlockEntity, FoodRenderState> {
	/** Fits a 16 pixel sprite into the plate's 10 pixel wide hollow. */
	private static final float SPRITE_SCALE = 10 / 16.0F;
	/** Sprites are 1 pixel thick before scaling. The rest avoids flickering. */
	private static final float SPRITE_HEIGHT = SPRITE_SCALE / 2 / 16.0F + 0.001F;

	private final ItemModelResolver itemModelResolver;
	private final String folder;
	private final float surface;

	/**
	 * @param folder where the item models are
	 * @param surface how many pixels above the ground flat sprites lie
	 */
	public FoodRenderer(BlockEntityRendererProvider.Context context, String folder, float surface) {
		this.folder = folder;
		this.surface = surface / 16.0F;
		itemModelResolver = context.itemModelResolver();
	}

	private static Identifier modelId(String folder, Item item, String state) {
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		return JEHomestead.id(folder + "/" + id.getNamespace() + "/" + id.getPath() + state);
	}

	@Override
	public FoodRenderState createRenderState() {
		return new FoodRenderState();
	}

	@Override
	public void extractRenderState(FoodBlockEntity plate, FoodRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(plate, state, partialTick, cameraPos, crumbling);
		state.facing = plate.getBlockState().getValue(FoodHolderBlock.FACING);
		state.raised = plate.getBlockState().getBlock() instanceof TrayBlock ? TrayBlock.RAISED / 16.0F : 0;

		String slices = plate.isSliced() ? "_" + plate.getSlicesLeft() : "";
		extractFood(itemModelResolver, state, plate.getFood(), folder, slices, plate, 0);
	}

	/** Finds the 3D model of a food, or else its sprite. */
	static void extractFood(ItemModelResolver resolver, FoodRenderState state, ItemStack shown, String folder, BlockEntity holder, int slot) {
		extractFood(resolver, state, shown, folder, "", holder, slot);
	}

	private static void extractFood(ItemModelResolver resolver, FoodRenderState state, ItemStack shown, String folder, String slices, BlockEntity holder, int slot) {
		Identifier model = modelId(folder, shown.getItem(), slices);
		state.hasModel = !shown.isEmpty()
				&& !(Minecraft.getInstance().getModelManager().getItemModel(model) instanceof MissingItemModel);

		if (state.hasModel) {
			shown = shown.copy();
			shown.set(DataComponents.ITEM_MODEL, model);
		}

		resolver.updateForTopItem(state.food, shown, state.hasModel ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED,
				holder.getLevel(), null, (int) holder.getBlockPos().asLong() + slot);
	}

	@Override
	public void submit(FoodRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.food.isEmpty()) {
			return;
		}

		poseStack.pushPose();
		poseStack.translate(0.0F, state.raised, 0.0F);

		if (state.hasModel) {
			// Item models are drawn around their center, so this puts them exactly in the block's space.
			poseStack.translate(0.5F, 0.5F, 0.5F);
			poseStack.rotateDegrees(Axis.YP, 180.0F - state.facing.toYRot());
		} else {
			poseStack.translate(0.5F, surface + SPRITE_HEIGHT, 0.5F);
			poseStack.rotateDegrees(Axis.YP, -state.facing.toYRot());
			poseStack.rotateDegrees(Axis.XP, 90.0F);
			poseStack.scale(SPRITE_SCALE, SPRITE_SCALE, SPRITE_SCALE);
		}

		state.food.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
}
