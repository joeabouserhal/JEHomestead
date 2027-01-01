package com.jehomestead.client.jei;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.BlenderMenu;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.block.StoveMenu;
import com.jehomestead.block.Windows;
import com.jehomestead.client.screen.BakersOvenScreen;
import com.jehomestead.client.screen.BlenderScreen;
import com.jehomestead.client.screen.StorageScreen;
import com.jehomestead.client.screen.StoveScreen;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BatchRecipe;
import com.jehomestead.recipe.BlendingRecipe;
import com.jehomestead.recipe.CuttingRecipe;
import com.jehomestead.recipe.ModRecipes;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IRecipesGui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;

import org.jspecify.annotations.Nullable;

/** Shows the cutting board, the blender, the baker's oven, the cooking station, the glass cutter and the furniture workbench in Just Enough Items. Only JEI loads this class, so the mod works without it. */
public class JeiPages implements IModPlugin {
	static final IRecipeHolderType<CuttingRecipe> CUTTING = IRecipeHolderType.create(ModRecipes.CUTTING);
	static final IRecipeHolderType<BatchRecipe> BAKING = IRecipeHolderType.create(ModRecipes.BAKING);
	static final IRecipeHolderType<BatchRecipe> COOKING = IRecipeHolderType.create(ModRecipes.COOKING);
	static final IRecipeHolderType<BlendingRecipe> BLENDING = IRecipeHolderType.create(ModRecipes.BLENDING);

	/** Not from recipes: the glass cutter and the furniture workbench know by themselves what they make. */
	static final IRecipeType<GlassCuttingPage.Cut> GLASS_CUTTING = IRecipeType.create(JEHomestead.id("glass_cutting"), GlassCuttingPage.Cut.class);
	static final IRecipeType<Furniture.Piece> FURNITURE = IRecipeType.create(JEHomestead.id("furniture"), Furniture.Piece.class);

	private static final int PLAYER_SLOTS = 36;

	@Override
	public Identifier getPluginUid() {
		return JEHomestead.id("pages");
	}

	/** Counters with other tops are the same item, and so are windows with other trims. */
	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		Counters.blocks().forEach(counter -> registration.registerFromDataComponentTypes(counter.asItem(), DataComponents.BLOCK_STATE));
		Windows.ALL.forEach(window -> registration.registerFromDataComponentTypes(window.block().asItem(), DataComponents.BLOCK_STATE));
		registration.registerFromDataComponentTypes(ModBlocks.PENDANT_LAMP_ITEM, DataComponents.BLOCK_STATE);
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(new CuttingPage(helper), new BlendingPage(helper), new BatchPage(helper, BAKING, BatchRecipe.Kind.BAKING, ModBlocks.BAKERS_OVEN_ITEM),
				new BatchPage(helper, COOKING, BatchRecipe.Kind.COOKING, ModBlocks.COOKING_STATION_ITEM), new GlassCuttingPage(helper), new FurniturePage(helper, registration.getJeiHelpers().getIngredientManager()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		Comparator<RecipeHolder<?>> byName = Comparator.comparing(recipe -> recipe.id().identifier().toString());
		registration.addRecipes(CUTTING, recipes(ModRecipes.CUTTING).stream().sorted(byName).toList());
		// The mix of any fruit comes last, because it is only used when no other recipe fits.
		registration.addRecipes(BLENDING, recipes(ModRecipes.BLENDING).stream()
				.sorted(Comparator.<RecipeHolder<BlendingRecipe>, Boolean>comparing(recipe -> recipe.value().fallback()).thenComparing(byName))
				.toList());
		registration.addRecipes(BAKING, batches(BatchRecipe.Kind.BAKING));
		registration.addRecipes(COOKING, batches(BatchRecipe.Kind.COOKING));
		registration.addRecipes(GLASS_CUTTING, GlassCuttingPage.Cut.all());
		registration.addRecipes(FURNITURE, Furniture.PIECES.stream().flatMap(piece -> Stream.concat(Stream.of(piece), piece.withStoneTop())).toList());
	}

	private static List<RecipeHolder<BatchRecipe>> batches(BatchRecipe.Kind kind) {
		ClientLevel level = Minecraft.getInstance().level;
		return level == null ? List.of() : BatchRecipe.all(level, kind);
	}

	/** The server sends these, see {@link ModRecipes#initialize}. Servers without this mod don't. */
	private static <I extends RecipeInput, T extends Recipe<I>> List<RecipeHolder<T>> recipes(RecipeType<T> type) {
		ClientLevel level = Minecraft.getInstance().level;
		return level == null ? List.of() : List.copyOf(level.recipeAccess().getSynchronizedRecipes().getAllOfType(type));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addCraftingStation(CUTTING, ModBlocks.CUTTING_BOARD_ITEM, ModItems.KNIFE);
		registration.addCraftingStation(BLENDING, ModBlocks.BLENDER_ITEM);
		registration.addCraftingStation(BAKING, ModBlocks.BAKERS_OVEN_ITEM);
		registration.addCraftingStation(COOKING, ModBlocks.COOKING_STATION_ITEM);
		registration.addCraftingStation(RecipeTypes.SMOKING, ModBlocks.STOVE_ITEM);
		registration.addCraftingStation(GLASS_CUTTING, ModBlocks.GLASS_CUTTER_ITEM);
		registration.addCraftingStation(FURNITURE, ModBlocks.FURNITURE_WORKBENCH_ITEM);
	}

	/** Lets JEI's + button put the fruit and the bottle in an open blender. */
	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
		registration.addRecipeTransferHandler(BlenderMenu.class, ModBlocks.BLENDER_MENU, BLENDING,
				0, BlenderBlockEntity.RESULT, BlenderBlockEntity.SLOTS, PLAYER_SLOTS);
	}

	/** Clicking the arrow in a menu shows all its recipes. JEI's list keeps away from scroll bars. */
	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addRecipeClickArea(BlenderScreen.class, BlenderScreen.ARROW_X, BlenderScreen.ARROW_Y,
				BlenderScreen.ARROW_WIDTH, BlenderScreen.ARROW_HEIGHT, BLENDING);
		arrow(registration, BakersOvenScreen.class, BakersOvenScreen.ARROW_X, BakersOvenScreen.ARROW_Y,
				BakersOvenScreen.ARROW_WIDTH, BakersOvenScreen.ARROW_HEIGHT, BAKING, BakersOvenScreen::getStatus);

		for (int i = 0; i < StoveBlockEntity.BURNERS; i++) {
			int burner = i;
			arrow(registration, StoveScreen.class, StoveScreen.ARROWS_X + burner * StoveMenu.BURNER_DISTANCE, StoveScreen.ARROWS_Y,
					StoveScreen.ARROW_WIDTH, StoveScreen.ARROW_HEIGHT, RecipeTypes.SMOKING, screen -> screen.getStatus(burner));
		}

		registration.addGuiContainerHandler(StorageScreen.class, new IGuiContainerHandler<>() {
			@Override
			public List<Rect2i> getGuiExtraAreas(StorageScreen screen) {
				return screen.extraAreas();
			}
		});
	}

	/** JEI's tooltip covers ours, so it also has to say how long the food takes or what it waits for. */
	private static <T extends AbstractContainerScreen<?>> void arrow(IGuiHandlerRegistration registration, Class<T> screenClass, int x, int y, int width, int height,
			IRecipeType<?> recipes, Function<T, @Nullable Component> status) {
		IGuiClickableArea area = IGuiClickableArea.createBasic(x, y, width, height, recipes);
		registration.addGuiContainerHandler(screenClass, new IGuiContainerHandler<>() {
			@Override
			public Collection<IGuiClickableArea> getGuiClickableAreas(T screen, double mouseX, double mouseY) {
				return List.of(new IGuiClickableArea() {
					@Override
					public Rect2i getArea() {
						return area.getArea();
					}

					@Override
					public void getTooltip(ITooltipBuilder tooltip) {
						Component text = status.apply(screen);

						if (text != null) {
							tooltip.add(text);
							tooltip.add(Component.translatable("jei.tooltip.show.recipes").withStyle(ChatFormatting.GRAY));
						}
					}

					@Override
					public void onClick(IFocusFactory focuses, IRecipesGui gui) {
						area.onClick(focuses, gui);
					}
				});
			}
		});
	}
}
