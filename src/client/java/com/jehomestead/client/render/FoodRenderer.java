package com.jehomestead.client.render;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.CakeStandBlock;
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
	/** On a cake stand, big goods are larger, and several small ones lie side by side. */
	private static final float STAND_SCALE = 1.2F;
	private static final float PILE_SCALE = 0.6F;
	private static final float PILE_DISTANCE = 2.5F;
	/** The space under the dome in pixels. */
	private static final float DOME_WIDTH = 9.8F;
	private static final float DOME_HEIGHT = 6.4F;

	private final ItemModelResolver itemModelResolver;
	private final String folder;
	private final float surface;

	/**
	 * @param folder where the item models are
	 * @param surface how many pixels above the ground flat sprites lie
	 */
	public FoodRenderer(BlockEntityRendererProvider.Context context, String folder, float surface) {
		this.folder = folder;
		this.surface = surface;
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
		state.base = surface;
		state.onStand = plate.getBlockState().getBlock() instanceof CakeStandBlock;
		state.raised = state.onStand ? CakeStandBlock.RAISED : plate.getBlockState().getBlock() instanceof TrayBlock ? TrayBlock.RAISED : 0;
		state.count = plate.getFood().getCount();
		state.whole = plate.getSliceable() != null;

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
		poseStack.translate(0.5F, 0, 0.5F);
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.facing.toYRot());
		float y = state.base + state.raised;

		if (!state.onStand || state.count == 1) {
			state.submit(poseStack, collector, 0, y, 0, state.onStand ? state.fit(state.whole ? STAND_SCALE : 1, DOME_WIDTH, DOME_HEIGHT, DOME_WIDTH) : 1);
		} else {
			float scale = state.fit(PILE_SCALE, DOME_WIDTH / 2, DOME_HEIGHT, DOME_WIDTH / 2);

			for (int i = 0; i < state.count; i++) {
				// The third of three lies behind the other two.
				float x = state.count == 3 && i == 2 ? 0 : i % 2 * 2 - 1;
				float z = state.count == 2 ? 0 : i < 2 ? 1 : -1;
				state.submit(poseStack, collector, x * PILE_DISTANCE, y, z * PILE_DISTANCE, scale);
			}
		}

		poseStack.popPose();
	}
}
