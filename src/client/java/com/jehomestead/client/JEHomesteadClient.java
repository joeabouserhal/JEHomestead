package com.jehomestead.client;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.BlenderMenu;
import com.jehomestead.block.CookingStationMenu;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.DisplayBlockEntity;
import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.FurnitureWorkbenchMenu;
import com.jehomestead.block.GlassCutterMenu;
import com.jehomestead.block.LiddedBlockEntity;
import com.jehomestead.block.SeatEntity;
import com.jehomestead.block.StorageMenu;
import com.jehomestead.block.BakersOvenBlockEntity;
import com.jehomestead.block.BakersOvenMenu;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.block.StoveMenu;
import com.jehomestead.client.picture.PictureFrameRenderer;
import com.jehomestead.client.picture.Photos;
import com.jehomestead.client.picture.PictureFrameScreen;
import com.jehomestead.client.render.BlenderRenderState;
import com.jehomestead.client.render.BlenderRenderer;
import com.jehomestead.client.render.DisplayRenderState;
import com.jehomestead.client.render.DisplayRenderer;
import com.jehomestead.client.render.FoodRenderState;
import com.jehomestead.client.render.FoodRenderer;
import com.jehomestead.client.render.FreezerRenderState;
import com.jehomestead.client.render.FreezerRenderer;
import com.jehomestead.client.render.ChestTrimModel;
import com.jehomestead.client.render.ChestTrimRenderer;
import com.jehomestead.client.render.CountertopModel;
import com.jehomestead.client.render.SmallIconsModel;
import com.jehomestead.client.render.BakersOvenRenderState;
import com.jehomestead.client.render.BakersOvenRenderer;
import com.jehomestead.client.render.StoveRenderState;
import com.jehomestead.client.render.StoveRenderer;
import com.jehomestead.client.render.TableclothModel;
import com.jehomestead.client.render.TierChestRenderer;
import com.jehomestead.client.render.WindowItemModel;
import com.jehomestead.client.render.WindowModel;
import com.jehomestead.client.screen.BlenderScreen;
import com.jehomestead.client.screen.CookingStationScreen;
import com.jehomestead.client.screen.FurnitureWorkbenchScreen;
import com.jehomestead.client.screen.GlassCutterScreen;
import com.jehomestead.client.screen.StorageScreen;
import com.jehomestead.client.screen.BakersOvenScreen;
import com.jehomestead.client.screen.StoveScreen;
import com.jehomestead.picture.FramePackets;
import com.jehomestead.picture.PictureFrameEntity;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class JEHomesteadClient implements ClientModInitializer {
	private static final MenuScreens.ScreenConstructor<BlenderMenu, BlenderScreen> BLENDER_SCREEN = BlenderScreen::new;
	private static final MenuScreens.ScreenConstructor<BakersOvenMenu, BakersOvenScreen> BAKERS_OVEN_SCREEN = BakersOvenScreen::new;
	private static final MenuScreens.ScreenConstructor<CookingStationMenu, CookingStationScreen> COOKING_STATION_SCREEN = CookingStationScreen::new;
	private static final MenuScreens.ScreenConstructor<StoveMenu, StoveScreen> STOVE_SCREEN = StoveScreen::new;
	private static final MenuScreens.ScreenConstructor<GlassCutterMenu, GlassCutterScreen> GLASS_CUTTER_SCREEN = GlassCutterScreen::new;
	private static final MenuScreens.ScreenConstructor<FurnitureWorkbenchMenu, FurnitureWorkbenchScreen> FURNITURE_WORKBENCH_SCREEN = FurnitureWorkbenchScreen::new;
	private static final MenuScreens.ScreenConstructor<StorageMenu, StorageScreen> STORAGE_SCREEN = StorageScreen::new;
	/** The colors that the models of counters and curtains are tinted with: none, in the shade, and in a gap. */
	public static final int[] COUNTER_SHADES = {0xFFFFFFFF, 0xFFB4B4B4, 0xFF6A6A6A};

	@Override
	public void onInitializeClient() {
		ItemTooltipCallback.EVENT.register(FoodTooltips::add);
		foodRenderer("plate", "plated", 1);
		// The board is as high as the plate's hollow, so the same models fit on both.
		foodRenderer("cutting_board", "plated", 1);
		foodRenderer("placed_food", "placed", 0);
		displayRenderer("display_case", DisplayRenderer.Kind.CASE);
		displayRenderer("bread_basket", DisplayRenderer.Kind.BASKET);
		displayRenderer("drinks_rack", DisplayRenderer.Kind.DRINKS);
		displayRenderer("utensil_rail", DisplayRenderer.Kind.UTENSILS);
		BlockEntityRendererProvider<BlenderBlockEntity, BlenderRenderState> blender = BlenderRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id("blender"), blender);
		BlockEntityRendererProvider<StoveBlockEntity, StoveRenderState> stove = StoveRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id("stove"), stove);
		BlockEntityRendererProvider<BakersOvenBlockEntity, BakersOvenRenderState> oven = BakersOvenRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id("bakers_oven"), oven);
		BlockEntityRendererProvider<LiddedBlockEntity, FreezerRenderState> freezer = FreezerRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id("chest_freezer"), freezer);
		BlockEntityRendererProvider<LiddedBlockEntity, ChestRenderState> chest = TierChestRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id("chest"), chest);
		Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, JEHomestead.id("chest_trim"), ChestTrimRenderer.Unbaked.CODEC);
		ChestTrimModel.register();
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("blender"), BLENDER_SCREEN);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("stove"), STOVE_SCREEN);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("bakers_oven"), BAKERS_OVEN_SCREEN);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("cooking_station"), COOKING_STATION_SCREEN);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("glass_cutter"), GLASS_CUTTER_SCREEN);
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("furniture_workbench"), FURNITURE_WORKBENCH_SCREEN);
		EntityRendererProvider<SeatEntity> seat = NoopRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, JEHomestead.id("seat"), seat);
		EntityRendererProvider<PictureFrameEntity> frame = PictureFrameRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, JEHomestead.id("picture_frame"), frame);
		Photos.initialize();
		ClientPlayNetworking.registerGlobalReceiver(FramePackets.Open.TYPE, (packet, context) -> PictureFrameScreen.open(context.client(), packet));
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, JEHomestead.id("storage"), STORAGE_SCREEN);
		BlockColorRegistry.register(Arrays.stream(COUNTER_SHADES).mapToObj(BlockTintSources::constant).toList(), Stream.of(Counters.blocks(), Counters.wallCabinets(), Counters.displayCases(), Counters.pantries(), Counters.drinksRacks(), Curtains.blocks()).flatMap(Function.identity()).toArray(Block[]::new));
		leafColors();
		CustomUnbakedBlockStateModel.register(CountertopModel.Unbaked.ID, CountertopModel.Unbaked.CODEC);
		CustomUnbakedBlockStateModel.register(TableclothModel.Unbaked.ID, TableclothModel.Unbaked.CODEC);
		CustomUnbakedBlockStateModel.register(SmallIconsModel.Unbaked.ID, SmallIconsModel.Unbaked.CODEC);
		CustomUnbakedBlockStateModel.register(WindowModel.Unbaked.ID, WindowModel.Unbaked.CODEC);
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, JEHomestead.id("window"), WindowItemModel.Unbaked.CODEC);
	}

	/** Renderers are looked up by the id of their block entity type. */
	private static void foodRenderer(String blockEntity, String folder, float surface) {
		BlockEntityRendererProvider<FoodBlockEntity, FoodRenderState> renderer = context -> new FoodRenderer(context, folder, surface);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id(blockEntity), renderer);
	}

	private static void displayRenderer(String blockEntity, DisplayRenderer.Kind kind) {
		BlockEntityRendererProvider<DisplayBlockEntity, DisplayRenderState> renderer = context -> new DisplayRenderer(context, kind);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, JEHomestead.id(blockEntity), renderer);
	}

	/** The same colors as the vanilla leaves that the fruit grows on. Cherry leaves have none. */
	private static void leafColors() {
		for (Fruit fruit : ModPlants.FRUITS) {
			if (fruit.treeLeaves() == Blocks.BIRCH_LEAVES) {
				BlockColorRegistry.register(List.of(BlockTintSources.constant(-8345771)), fruit.leaves());
			} else if (fruit.treeLeaves() != Blocks.CHERRY_LEAVES) {
				BlockColorRegistry.register(List.of(BlockTintSources.foliage()), fruit.leaves());
			}
		}
	}
}
