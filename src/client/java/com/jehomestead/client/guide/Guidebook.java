package com.jehomestead.client.guide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.stream.Stream;

import com.jehomestead.block.Chests;
import com.jehomestead.block.Counters;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.plant.Vegetable.Rarity;
import com.jehomestead.recipe.BatchRecipe;
import com.jehomestead.recipe.BlendingRecipe;
import com.jehomestead.recipe.CuttingRecipe;

import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Writes the guidebook from the recipes and biome tags of the world, so it is right
 * for every new food and plant, and for data packs that change them.
 */
public final class Guidebook {
	static final int BLACK = 0xFF000000;
	static final int GRAY = 0xFF6B5D49;
	static final int LINK = 0xFF7A3B0E;

	private static final int ROW = 31;
	private static final int TITLE = 19;
	private static final int ICONS_PER_ROW = GuidebookPage.WIDTH / GuidebookPage.SLOT;
	private static final String KEY = "jehomestead.guidebook.";

	/** A plant in a biome, and how likely it is there. */
	private record Growth(Item food, Component chance, float order) {
	}

	private final Font font;
	private final Registry<Biome> biomes;
	private final ContextMap context;
	private final List<GuidebookPage> pages = new ArrayList<>();
	private final Map<Item, Integer> pageOfItem = new HashMap<>();
	private final Map<Holder<Biome>, List<Growth>> growths = new HashMap<>();
	private final Map<Holder<Biome>, Integer> pageOfBiome = new HashMap<>();

	public Guidebook(Font font, Level level, List<RecipeHolder<?>> recipes) {
		this.font = font;
		biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
		context = SlotDisplayContext.fromLevel(level);
		Map<String, Integer> chapters = new LinkedHashMap<>();
		GuidebookPage contents = newPage();

		chapter(chapters, "crafting", () -> crafting(results(recipes, CraftingRecipe.class)));
		chapter(chapters, "cooking", () -> cooking(results(recipes, AbstractCookingRecipe.class)));
		chapter(chapters, "cutting", () -> cutting(results(recipes, CuttingRecipe.class)));
		chapter(chapters, "blending", () -> blending(results(recipes, BlendingRecipe.class)));
		chapter(chapters, "baking", () -> baking(results(recipes, BatchRecipe.class).stream().filter(entry -> entry.getKey().kind() == BatchRecipe.Kind.BAKING).toList()));
		chapter(chapters, "furniture", this::furniture);
		chapter(chapters, "storage", this::storage);
		chapter(chapters, "windows", this::windows);
		chapter(chapters, "vegetables", () -> ModPlants.VEGETABLES.forEach(this::vegetable));
		chapter(chapters, "fruit", () -> ModPlants.FRUITS.forEach(this::fruit));
		chapter(chapters, "biomes", this::biomes);

		contents.text(Component.translatable(KEY + "title"), 0, 0, BLACK);
		int y = 12;

		for (Map.Entry<String, Integer> chapter : chapters.entrySet()) {
			contents.link(Component.translatable(KEY + chapter.getKey()), 0, y, LINK, chapter::getValue);
			y += GuidebookPage.LINE;
		}

		paragraph(contents, Component.translatable(KEY + "hint"), y + 1);
	}

	public List<GuidebookPage> pages() {
		return pages;
	}

	/** The page with an item's recipe or plant, or -1. */
	public int pageOf(Item item) {
		return pageOfItem.getOrDefault(item, -1);
	}

	/** Chapters without anything in them are left out. */
	private void chapter(Map<String, Integer> chapters, String name, Runnable writer) {
		int start = pages.size();
		writer.run();

		if (pages.size() > start) {
			chapters.put(name, start);
		}
	}

	private GuidebookPage newPage() {
		GuidebookPage page = new GuidebookPage();
		pages.add(page);
		return page;
	}

	private void remember(Item item) {
		pageOfItem.putIfAbsent(item, pages.size() - 1);
	}

	/** @return where the next line goes */
	private int paragraph(GuidebookPage page, Component text, int y) {
		for (FormattedCharSequence line : font.split(text, GuidebookPage.WIDTH)) {
			page.lines().add(new GuidebookPage.Line(line, 0, y, GRAY, null));
			y += GuidebookPage.LINE;
		}

		return y;
	}

	// --- Recipes ---

	/** The recipes of one kind with what they make, in the order of the creative tab. */
	private <T extends Recipe<?>> List<Map.Entry<T, ItemStack>> results(List<RecipeHolder<?>> recipes, Class<T> kind) {
		return recipes.stream()
				.filter(recipe -> kind.isInstance(recipe.value()))
				.sorted(Comparator.comparing(recipe -> recipe.id().identifier().toString()))
				.map(recipe -> Map.entry(kind.cast(recipe.value()), result(recipe.value())))
				.filter(entry -> !entry.getValue().isEmpty())
				.sorted(Comparator.comparingInt(entry -> {
					int index = ModItems.ALL.indexOf(entry.getValue().getItem());
					return index < 0 ? ModItems.ALL.size() : index;
				}))
				.toList();
	}

	private ItemStack result(Recipe<?> recipe) {
		return switch (recipe) {
			case BlendingRecipe blending -> blending.result().create();
			case BatchRecipe baking -> baking.result().create();
			case CuttingRecipe cutting -> cutting.assemble(new SingleRecipeInput(ItemStack.EMPTY));
			default -> recipe.display().isEmpty() ? ItemStack.EMPTY : recipe.display().getFirst().result().resolveForFirstStack(context);
		};
	}

	/** Pages with a picture of everything, then two recipes on each page. */
	private void crafting(List<Map.Entry<CraftingRecipe, ItemStack>> recipes) {
		List<ItemStack> made = recipes.stream().map(Map.Entry::getValue).toList();
		int rows = (GuidebookPage.HEIGHT - 12) / GuidebookPage.SLOT;
		GuidebookPage page = null;

		for (int i = 0; i < made.size(); i++) {
			int place = i % (rows * ICONS_PER_ROW);

			if (place == 0) {
				page = newPage();
				page.text(Component.translatable(KEY + "crafting"), 0, 0, BLACK);
			}

			page.icon(made.get(i).copyWithCount(1), place % ICONS_PER_ROW * GuidebookPage.SLOT, 13 + place / ICONS_PER_ROW * GuidebookPage.SLOT);
		}

		for (int i = 0; i < recipes.size(); i++) {
			if (i % 2 == 0) {
				page = newPage();
			}

			craftingGrid(page, recipes.get(i).getKey(), recipes.get(i).getValue(), i % 2 * 65);
		}
	}

	/** One row for each piece, with the woods in turn, and one counter with a stone top for all of them. */
	private void furniture() {
		List<Furniture.Piece> pieces = new ArrayList<>(Furniture.PIECES);
		List<Furniture.Piece> counters = pieces.stream().filter(Furniture.Piece::hasTops).toList();
		pieces.addAll(pieces.indexOf(counters.getLast()) + 1, counters.getFirst().withStoneTop().toList());
		namedRows(pieces, piece -> Component.translatable(piece.translationKey()), (page, y, piece) -> {
			List<List<ItemStack>> costs = piece.costSlots();

			for (int i = 0; i < costs.size(); i++) {
				page.slot(costs.get(i), i * GuidebookPage.SLOT, y);
			}

			page.arrow(58, y + 4);
			page.slot(piece.makes().stream().map(Furniture.Make::result).toList(), 78, y);
			page.icon(new ItemStack(ModBlocks.FURNITURE_WORKBENCH_ITEM), 100, y + 1);
			piece.makes().forEach(make -> remember(make.item().asItem()));
		});
		GuidebookPage page = newPage();
		paragraph(page, Component.translatable(KEY + "countertops"), 0);
		int below = paragraph(page, Component.translatable(KEY + "sinks"), 2 * ROW);
		paragraph(page, Component.translatable(KEY + "stove"), below + 5);
		page = newPage();
		int next = paragraph(page, Component.translatable(KEY + "cushions"), paragraph(page, Component.translatable(KEY + "tableware"), 0) + 5);
		paragraph(page, Component.translatable(KEY + "curtains"), next + 5);
		page = newPage();
		paragraph(page, Component.translatable(KEY + "range_hood"), paragraph(page, Component.translatable(KEY + "racks"), 0) + 5);
	}

	/** How to upgrade, and how much each chest holds. */
	private void storage() {
		GuidebookPage page = newPage();
		int y = paragraph(page, Component.translatable(KEY + "storage_upgrades"), 0);
		paragraph(page, Component.translatable(KEY + "storage_order"), y + 5);
		namedRows(Chests.ALL, chest -> chest.block().getName(), (row, top, chest) -> {
			row.slot(List.of(new ItemStack(chest.upgrade())), 0, top);
			row.arrow(22, top + 4);
			row.slot(List.of(new ItemStack(chest.block())), 40, top);
			row.text(Component.translatable(KEY + "slots", chest.tier().slots()), 63, top + 5, GRAY);
		});
		page = newPage();
		y = paragraph(page, Component.translatable(KEY + "storage_furniture"), 0);
		paragraph(page, Component.translatable(KEY + "storage_sorting"), y + 5);
	}

	/** One row for each design, with the colors in turn, each as a window and as a glass block. */
	private void windows() {
		List<WindowDesign> designs = List.of(WindowDesign.values());
		rows(designs, design -> Windows.of(design).getFirst().block().asItem(), (page, y, design) -> {
			List<Windows.Window> windows = Windows.of(design);
			page.slot(windows.stream().map(window -> new ItemStack(window.plain())).toList(), 0, y);
			page.arrow(22, y + 4);
			page.slot(windows.stream().map(window -> new ItemStack(window.block())).toList(), 40, y);
			page.icon(new ItemStack(ModBlocks.GLASS_CUTTER_ITEM), 63, y + 1);
			windows.forEach(window -> remember(window.block().asItem()));
		});
		paragraph(pages.getLast(), Component.translatable(KEY + "window_frames"), ((designs.size() - 1) % 4 + 1) * ROW + 4);
	}

	private void craftingGrid(GuidebookPage page, CraftingRecipe recipe, ItemStack result, int y) {
		page.text(result.getHoverName(), 0, y, BLACK);

		for (int slot = 0; slot < 9; slot++) {
			page.slot(ingredient(recipe.display().getFirst(), slot), slot % 3 * GuidebookPage.SLOT, y + 10 + slot / 3 * GuidebookPage.SLOT);
		}

		page.arrow(62, y + 32);
		page.slot(List.of(result), 88, y + 28);
		remember(result.getItem());
	}

	/** What fits into one of the nine slots. */
	private List<ItemStack> ingredient(RecipeDisplay display, int slot) {
		int width = display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.width() : 3;
		List<SlotDisplay> ingredients = switch (display) {
			case ShapedCraftingRecipeDisplay shaped -> shaped.ingredients();
			case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients();
			default -> List.of();
		};
		int index = slot / 3 * width + slot % 3;
		return slot % 3 < width && index < ingredients.size() ? ingredients.get(index).resolveForStacks(context) : List.of();
	}

	/** The cooking station, then every row. Furnaces, smokers and campfires often cook the same things, so these share one. */
	private void cooking(List<Map.Entry<AbstractCookingRecipe, ItemStack>> recipes) {
		record Cooked(Item result, Ingredient input) {
		}

		if (!recipes.isEmpty()) {
			GuidebookPage page = titledPage(ModBlocks.COOKING_STATION_ITEM);
			paragraph(page, Component.translatable(KEY + "cooking_station"), TITLE);
		}

		Map<Cooked, List<ItemStack>> stations = new LinkedHashMap<>();
		recipes.forEach(entry -> stations.computeIfAbsent(new Cooked(entry.getValue().getItem(), entry.getKey().input()), key -> new ArrayList<>())
				.add(entry.getKey().display().getFirst().craftingStation().resolveForFirstStack(context)));
		rows(stations.entrySet().stream().toList(), entry -> entry.getKey().result(), (page, y, entry) -> {
			page.slot(stacks(entry.getKey().input()), 0, y);
			page.arrow(22, y + 4);
			page.slot(List.of(new ItemStack(entry.getKey().result())), 40, y);

			for (int i = 0; i < entry.getValue().size(); i++) {
				ItemStack station = entry.getValue().get(i);
				// A stove cooks everything that a smoker does.
				List<ItemStack> shown = station.is(Items.SMOKER) ? List.of(station, new ItemStack(ModBlocks.STOVE_ITEM)) : List.of(station);
				page.icons().add(new GuidebookPage.Icon(shown, 63 + i * 17, y + 1, false));
			}
		});
	}

	private void cutting(List<Map.Entry<CuttingRecipe, ItemStack>> recipes) {
		List<ItemStack> knives = BuiltInRegistries.ITEM.get(CuttingBoardBlock.KNIVES)
				.map(items -> items.stream().map(ItemStack::new).toList()).orElse(List.of());
		rows(recipes, entry -> entry.getValue().getItem(), (page, y, entry) -> {
			page.slot(stacks(entry.getKey().input()), 0, y);
			page.icons().add(new GuidebookPage.Icon(knives, 22, y + 1, false));
			page.arrow(43, y + 4);
			page.slot(List.of(entry.getValue()), 62, y);
		});
	}

	private void blending(List<Map.Entry<BlendingRecipe, ItemStack>> recipes) {
		// The mix of any fruit comes last, because it is only used when no other recipe fits.
		List<Map.Entry<BlendingRecipe, ItemStack>> sorted = recipes.stream().sorted(Comparator.comparing(entry -> entry.getKey().fallback())).toList();
		rows(sorted, entry -> entry.getValue().getItem(), (page, y, entry) -> {
			for (int i = 0; i < BlendingRecipe.FRUITS; i++) {
				page.slot(stacks(entry.getKey().ingredients().get(i)), i * GuidebookPage.SLOT, y);
			}

			page.slot(List.of(new ItemStack(Items.GLASS_BOTTLE)), 56, y);
			page.arrow(78, y + 4);
			page.slot(List.of(entry.getValue()), 96, y);

			if (entry.getKey().fallback()) {
				page.text(Component.translatable("jehomestead.jei.any_other_mix"), 0, y + 20, GRAY);
			}
		});
	}

	/** The oven, how whole goods are eaten and where to show them, then the recipes tab by tab, as in the oven. */
	private void baking(List<Map.Entry<BatchRecipe, ItemStack>> recipes) {
		if (recipes.isEmpty()) {
			return;
		}

		GuidebookPage page = titledPage(ModBlocks.BAKERS_OVEN_ITEM);
		page.icon(new ItemStack(ModItems.FLOUR), GuidebookPage.WIDTH - GuidebookPage.SLOT, 0);
		int below = paragraph(page, Component.translatable(KEY + "oven"), TITLE);
		paragraph(page, Component.translatable(KEY + "oven_fuel"), below + 5);
		page = newPage();
		below = paragraph(page, Component.translatable(KEY + "whole_goods"), 0);
		paragraph(page, Component.translatable(KEY + "slices"), below + 5);
		page = newPage();
		List<Item> shown = List.of(Counters.ALL.getFirst().displayCase().asItem(), ModBlocks.CAKE_STAND_ITEM, ModBlocks.BREAD_BASKET_ITEM);

		for (int i = 0; i < shown.size(); i++) {
			page.icon(new ItemStack(shown.get(i)), i * GuidebookPage.SLOT, 0);
		}

		below = paragraph(page, Component.translatable(KEY + "display_case"), TITLE);
		paragraph(page, Component.translatable(KEY + "cake_stand"), below + 5);
		List<Map.Entry<BatchRecipe, ItemStack>> sorted = recipes.stream().sorted(Comparator.comparing(entry -> entry.getKey().tab())).toList();
		rows(sorted, entry -> entry.getValue().getItem(), (recipePage, y, entry) -> {
			List<BatchRecipe.Portion> portions = entry.getKey().ingredients();

			for (int i = 0; i < portions.size(); i++) {
				recipePage.slot(portions.get(i).stacks(), i * GuidebookPage.SLOT, y);
			}

			// Five ingredients leave no room for the arrow.
			if (portions.size() < BatchRecipe.Kind.BAKING.maxIngredients) {
				recipePage.arrow(76, y + 4);
			}

			recipePage.slot(List.of(entry.getValue()), 98, y);
		});
	}

	private interface RowWriter<T> {
		void write(GuidebookPage page, int y, T entry);
	}

	/** Four short recipes on each page, with their names above them. */
	private <T> void rows(List<T> entries, Function<T, Item> result, RowWriter<T> writer) {
		namedRows(entries, entry -> new ItemStack(result.apply(entry)).getHoverName(), (page, y, entry) -> {
			writer.write(page, y, entry);
			remember(result.apply(entry));
		});
	}

	private <T> void namedRows(List<T> entries, Function<T, Component> name, RowWriter<T> writer) {
		GuidebookPage page = null;

		for (int i = 0; i < entries.size(); i++) {
			if (i % 4 == 0) {
				page = newPage();
			}

			page.text(name.apply(entries.get(i)), 0, i % 4 * ROW, BLACK);
			writer.write(page, i % 4 * ROW + 10, entries.get(i));
		}
	}

	private static List<ItemStack> stacks(Ingredient ingredient) {
		return ingredient.items().map(ItemStack::new).toList();
	}

	// --- Plants ---

	private void vegetable(Vegetable vegetable) {
		for (Rarity rarity : Rarity.ALL) {
			grows(vegetable.food(), vegetable.biomes(rarity), patches(rarity), 1F / shownChunks(rarity));
		}

		plant(vegetable.food(), Component.translatable(KEY + (vegetable.growsInWater() ? "water_vegetable" : "vegetable")));
		remember(vegetable.seeds());
	}

	private void fruit(Fruit fruit) {
		grows(fruit.food(), fruit.commonBiomes(), trees(Fruit.COMMON_TREES), 1F / Fruit.COMMON_TREES);
		grows(fruit.food(), fruit.uncommonBiomes(), trees(Fruit.UNCOMMON_TREES), 1F / Fruit.UNCOMMON_TREES);
		plant(fruit.food(), Component.translatable(KEY + "fruit_tree", fruit.treeLeaves().getName()));
		remember(fruit.sapling().asItem());
		remember(fruit.leaves().asItem());
	}

	private static Component patches(Rarity rarity) {
		return Component.translatable(KEY + "chunks", shownChunks(rarity));
	}

	/** Most tries on a riverbank fail, so the patches that are really there are as rare as common ones. */
	private static int shownChunks(Rarity rarity) {
		return rarity == Rarity.RIVERBANK ? Rarity.COMMON.chunksPerPatch() : rarity.chunksPerPatch();
	}

	private static Component trees(int trees) {
		return Component.translatable(KEY + "trees", trees);
	}

	/** Its picture, how to get it, and the biomes for each chance. Long lists go on on the next page. */
	private void plant(Item food, Component about) {
		Map<Component, List<Holder<Biome>>> places = new LinkedHashMap<>();
		growths.entrySet().stream()
				.sorted(Comparator.comparing(entry -> name(entry.getKey()).getString()))
				.flatMap(entry -> entry.getValue().stream().filter(growth -> growth.food() == food).map(growth -> Map.entry(growth, entry.getKey())))
				.sorted(Comparator.comparing(entry -> -entry.getKey().order()))
				.forEach(entry -> places.computeIfAbsent(entry.getKey().chance(), key -> new ArrayList<>()).add(entry.getValue()));

		GuidebookPage page = titledPage(food);
		remember(food);
		int y = paragraph(page, about, TITLE) + 4;

		for (Map.Entry<Component, List<Holder<Biome>>> place : places.entrySet()) {
			if (y + 2 * GuidebookPage.LINE > GuidebookPage.HEIGHT) {
				page = titledPage(food);
				y = TITLE;
			}

			page.text(place.getKey(), 0, y, BLACK);
			y += GuidebookPage.LINE;

			for (Holder<Biome> biome : place.getValue()) {
				if (y + GuidebookPage.LINE > GuidebookPage.HEIGHT) {
					page = titledPage(food);
					y = TITLE;
				}

				page.link(name(biome), 0, y, LINK, pageOf(biome));
				y += GuidebookPage.LINE;
			}

			y += 4;
		}
	}

	private GuidebookPage titledPage(Item item) {
		GuidebookPage page = newPage();
		page.icon(new ItemStack(item), 0, 0);
		page.text(new ItemStack(item).getHoverName(), 20, 4, BLACK);
		return page;
	}

	private void grows(Item food, TagKey<Biome> tag, Component chance, float order) {
		biomes(tag).forEach(biome -> growths.computeIfAbsent(biome, key -> new ArrayList<>()).add(new Growth(food, chance, order)));
	}

	/** A list of the biomes, then what grows in each of them. */
	private void biomes() {
		List<Holder<Biome>> sorted = growths.keySet().stream().sorted(Comparator.comparing(biome -> name(biome).getString())).toList();
		int perPage = (GuidebookPage.HEIGHT - 12) / GuidebookPage.LINE;
		GuidebookPage page = null;

		for (int i = 0; i < sorted.size(); i++) {
			if (i % perPage == 0) {
				page = newPage();
				page.text(Component.translatable(KEY + "biomes"), 0, 0, BLACK);
			}

			page.link(name(sorted.get(i)), 0, 12 + i % perPage * GuidebookPage.LINE, LINK, pageOf(sorted.get(i)));
		}

		int y = GuidebookPage.HEIGHT;

		for (Holder<Biome> biome : sorted) {
			List<Growth> plants = growths.get(biome).stream().sorted(Comparator.comparing(Growth::order).reversed()).toList();

			if (y + 12 + plants.size() * 20 > GuidebookPage.HEIGHT) {
				page = newPage();
				y = 0;
			}

			pageOfBiome.put(biome, pages.size() - 1);
			page.text(name(biome), 0, y, BLACK);
			y += 12;

			for (Growth plant : plants) {
				if (y + 18 > GuidebookPage.HEIGHT) {
					page = newPage();
					page.text(name(biome), 0, 0, BLACK);
					y = 12;
				}

				page.icon(new ItemStack(plant.food()), 0, y);
				page.text(new ItemStack(plant.food()).getHoverName(), 20, y, BLACK);
				page.text(plant.chance(), 20, y + GuidebookPage.LINE, GRAY);
				y += 20;
			}

			y += 6;
		}
	}

	private IntSupplier pageOf(Holder<Biome> biome) {
		return () -> pageOfBiome.getOrDefault(biome, -1);
	}

	private List<Holder<Biome>> biomes(TagKey<Biome> tag) {
		List<Holder<Biome>> found = new ArrayList<>();
		biomes.getTagOrEmpty(tag).forEach(found::add);
		return found;
	}

	private static Component name(Holder<Biome> biome) {
		return biome.unwrapKey().map(ResourceKey::identifier)
				.<Component>map(id -> Component.translatable(id.toLanguageKey("biome")))
				.orElse(Component.empty());
	}
}
