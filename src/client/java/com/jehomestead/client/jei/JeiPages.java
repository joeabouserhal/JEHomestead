package com.jehomestead.client.jei;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.BlenderMenu;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.block.StoveMenu;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.client.screen.BakersOvenScreen;
import com.jehomestead.client.screen.BlenderScreen;
import com.jehomestead.client.screen.StorageScreen;
import com.jehomestead.client.screen.StoveScreen;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BakingRecipe;
import com.jehomestead.recipe.BlendingRecipe;
import com.jehomestead.recipe.CuttingRecipe;
import com.jehomestead.recipe.ModRecipes;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;

/** Shows the cutting board, the blender, the baker's oven, the glass cutter and the furniture workbench in Just Enough Items. Only JEI loads this class, so the mod works without it. */
public class JeiPages implements IModPlugin {
	static final IRecipeHolderType<CuttingRecipe> CUTTING = IRecipeHolderType.create(ModRecipes.CUTTING);
	static final IRecipeHolderType<BakingRecipe> BAKING = IRecipeHolderType.create(ModRecipes.BAKING);
	static final IRecipeHolderType<BlendingRecipe> BLENDING = IRecipeHolderType.create(ModRecipes.BLENDING);

	/** Not from recipes: the glass cutter and the furniture workbench know by themselves what they make. */
	static final IRecipeType<WindowDesign> GLASS_CUTTING = IRecipeType.create(JEHomestead.id("glass_cutting"), WindowDesign.class);
	static final IRecipeType<Furniture.Piece> FURNITURE = IRecipeType.create(JEHomestead.id("furniture"), Furniture.Piece.class);

	private static final int PLAYER_SLOTS = 36;

	@Override
	public Identifier getPluginUid() {
		return JEHomestead.id("pages");
	}

	/** Counters with other tops are the same item. */
	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		Counters.blocks().forEach(counter -> registration.registerFromDataComponentTypes(counter.asItem(), DataComponents.BLOCK_STATE));
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(new CuttingPage(helper), new BlendingPage(helper), new BakingPage(helper), new GlassCuttingPage(helper), new FurniturePage(helper));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		Comparator<RecipeHolder<?>> byName = Comparator.comparing(recipe -> recipe.id().identifier().toString());
		registration.addRecipes(CUTTING, recipes(ModRecipes.CUTTING).stream().sorted(byName).toList());
		// The mix of any fruit comes last, because it is only used when no other recipe fits.
		registration.addRecipes(BLENDING, recipes(ModRecipes.BLENDING).stream()
				.sorted(Comparator.<RecipeHolder<BlendingRecipe>, Boolean>comparing(recipe -> recipe.value().fallback()).thenComparing(byName))
				.toList());
		registration.addRecipes(BAKING, Minecraft.getInstance().level == null ? List.of() : BakingRecipe.all(Minecraft.getInstance().level));
		registration.addRecipes(GLASS_CUTTING, List.of(WindowDesign.values()));
		registration.addRecipes(FURNITURE, Furniture.PIECES.stream().flatMap(piece -> Stream.concat(Stream.of(piece), piece.withStoneTop())).toList());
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
		registration.addRecipeClickArea(BakersOvenScreen.class, BakersOvenScreen.ARROW_X, BakersOvenScreen.ARROW_Y,
				BakersOvenScreen.ARROW_WIDTH, BakersOvenScreen.ARROW_HEIGHT, BAKING);

		for (int burner = 0; burner < StoveBlockEntity.BURNERS; burner++) {
			registration.addRecipeClickArea(StoveScreen.class, StoveScreen.ARROWS_X + burner * StoveMenu.BURNER_DISTANCE, StoveScreen.ARROWS_Y,
					StoveScreen.ARROW_WIDTH, StoveScreen.ARROW_HEIGHT, RecipeTypes.SMOKING);
		}

		registration.addGuiContainerHandler(StorageScreen.class, new IGuiContainerHandler<>() {
			@Override
			public List<Rect2i> getGuiExtraAreas(StorageScreen screen) {
				return screen.extraAreas();
			}
		});
	}
}
