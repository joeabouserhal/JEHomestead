package com.jehomestead.gametest;

import static com.jehomestead.gametest.BakingGameTests.choose;
import static com.jehomestead.gametest.BakingGameTests.count;
import static com.jehomestead.gametest.BakingGameTests.creative;
import static com.jehomestead.gametest.BakingGameTests.some;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.jehomestead.block.CookingStationMenu;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BatchRecipe;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The cooking station makes everything at once, from ready, whole and raw food. */
public class CookingStationGameTests {
	private static final BlockPos STATION = BakingGameTests.OVEN;

	private static List<BatchRecipe> dishes(GameTestHelper helper) {
		return BatchRecipe.all(helper.getLevel(), BatchRecipe.Kind.COOKING).stream().map(RecipeHolder::value).toList();
	}

	private static Item result(BatchRecipe dish) {
		return dish.result().create().getItem();
	}

	private static CookingStationMenu open(GameTestHelper helper, Player player) {
		helper.setBlock(STATION, ModBlocks.COOKING_STATION);
		BlockPos pos = helper.absolutePos(STATION);
		return (CookingStationMenu) helper.getBlockState(STATION).getMenuProvider(helper.getLevel(), pos).createMenu(1, player.getInventory(), player);
	}

	private static void give(Player player, ItemStack... stacks) {
		List.of(stacks).forEach(stack -> player.getInventory().add(stack.copy()));
	}

	/** The crafting grid makes the same dishes from the same ingredients, and as many. Grilled cheese, falafel and cooked food come from the smoker instead. */
	@GameTest
	public void dishesCanStillBeCrafted(GameTestHelper helper) {
		helper.assertValueEqual(dishes(helper).size(), 142, "dishes");
		List<CraftingRecipe> crafting = helper.getLevel().recipeAccess().getRecipes().stream()
				.filter(recipe -> recipe.value() instanceof CraftingRecipe && !recipe.value().isSpecial()).map(recipe -> (CraftingRecipe) recipe.value()).toList();

		for (BatchRecipe dish : dishes(helper)) {
			if (result(dish) == ModItems.GRILLED_CHEESE || result(dish) == ModItems.FALAFEL) {
				continue;
			}

			if (dish.tab() == BatchRecipe.Tab.SIDES || dish.tab() == BatchRecipe.Tab.MEATS) {
				// The same food as in a smoker, from everything that it takes.
				for (ItemStack raw : dish.ingredients().getFirst().stacks()) {
					ItemStack smoked = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(raw), helper.getLevel())
							.orElseThrow(() -> helper.assertionException("a smoker can't cook " + raw)).value().assemble(new SingleRecipeInput(raw));
					helper.assertTrue(ItemStack.matches(smoked, dish.result().create()), raw + " becomes " + smoked + " instead of " + result(dish));
				}

				continue;
			}

			List<Item> items = dish.ingredients().stream().flatMap(portion -> IntStream.range(0, portion.count())
					.mapToObj(i -> portion.stacks().getFirst().getItem())).toList();
			boolean same = crafting.stream().anyMatch(recipe -> fits(recipe.placementInfo().ingredients(), items)
					&& ItemStack.matches(recipe.assemble(CraftingInput.EMPTY), dish.result().create()));
			helper.assertTrue(same, "no crafting recipe for " + result(dish) + " from " + items);
		}

		helper.succeed();
	}

	private static boolean fits(List<Ingredient> ingredients, List<Item> items) {
		List<Ingredient> left = new ArrayList<>(ingredients);
		return ingredients.size() == items.size() && items.stream().allMatch(item -> left.stream()
				.filter(ingredient -> ingredient.test(new ItemStack(item))).findFirst().map(left::remove).orElse(false));
	}

	/** With every ingredient ready, and again with every one replaced by each of its substitutes. One item less is never enough. */
	@GameTest
	public void everyDishIsMadeAtOnce(GameTestHelper helper) {
		for (BatchRecipe dish : dishes(helper)) {
			int ways = 1 + dish.ingredients().stream().mapToInt(portion -> portion.substitutes().size()).max().orElse(0);

			for (int way = 0; way < ways; way++) {
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				CookingStationMenu menu = open(helper, player);
				choose(helper, menu, player, result(dish));
				String name = result(dish) + " in way " + way;
				List<ItemStack> given = new ArrayList<>();
				Map<Item, Integer> back = new HashMap<>();

				for (BatchRecipe.Portion portion : dish.ingredients()) {
					int substitutes = portion.substitutes().size();

					if (way == 0 || substitutes == 0) {
						given.add(portion.stacks().getFirst().copy());
					} else {
						BatchRecipe.Substitute substitute = portion.substitutes().get(Math.min(way, substitutes) - 1);
						int needed = substitute.needed(portion.count());
						given.add(new ItemStack(substitute.ingredient().items().findFirst().orElseThrow(), needed));
						int extra = needed * substitute.pieces() - portion.count();

						if (extra > 0) {
							back.merge(portion.stacks().getFirst().getItem(), extra, Integer::sum);
						}
					}
				}

				for (int missing = 0; missing < given.size(); missing++) {
					for (int i = 0; i < given.size(); i++) {
						ItemStack stack = given.get(i).copy();
						stack.shrink(i == missing ? 1 : 0);
						player.getInventory().add(stack);
					}

					helper.assertTrue(!menu.canMake() && !menu.clickMenuButton(player, CookingStationMenu.MAKE), name + " without enough " + given.get(missing));
					player.getInventory().clearContent();
				}

				given.forEach(stack -> player.getInventory().add(stack.copy()));
				helper.assertTrue(menu.canMake() && menu.clickMenuButton(player, CookingStationMenu.MAKE), name + " should be made");
				back.merge(result(dish), dish.result().create().getCount(), Integer::sum);
				given.stream().map(ItemStack::getItem).filter(item -> item == Items.MILK_BUCKET || item == Items.HONEY_BOTTLE || item == ModItems.PLUM_JAM
						|| item == ModItems.SWEET_BERRY_JAM || item == ModItems.NETHER_WART_JAM || item == ModItems.CHOCOLATE_SAUCE || item == ModItems.VANILLA_EXTRACT)
						.forEach(item -> back.merge(item == Items.MILK_BUCKET ? Items.BUCKET : Items.GLASS_BOTTLE, 1, Integer::sum));
				helper.assertValueEqual(count(player), back, "what comes from " + name);
			}
		}

		helper.succeed();
	}

	/** Ready food goes first, then what is raw or whole, and only as much as is missing. */
	@GameTest
	public void readyFoodIsUsedFirst(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		give(player, some(ModItems.CHICKEN_STRIP, 1), some(Items.CHICKEN, 4), some(ModItems.LETTUCE, 3), some(Items.BREAD, 1), some(ModItems.TOAST, 1),
				some(ModItems.CHEESE, 3), some(Items.BOWL, 3));
		CookingStationMenu menu = open(helper, player);
		choose(helper, menu, player, ModItems.CHICKEN_CAESAR_SALAD);
		menu.clickMenuButton(player, CookingStationMenu.MAKE);
		// One of the two strips was there, and a chicken is cut into three.
		helper.assertValueEqual(count(player), Map.of(ModItems.CHICKEN_CAESAR_SALAD, 1, ModItems.CHICKEN_STRIP, 2, Items.CHICKEN, 3, ModItems.LETTUCE, 2, Items.BREAD, 1,
				ModItems.CHEESE, 2, Items.BOWL, 2), "after one salad");
		menu.clickMenuButton(player, CookingStationMenu.MAKE);
		helper.assertValueEqual(count(player), Map.of(ModItems.CHICKEN_CAESAR_SALAD, 2, Items.CHICKEN, 3, ModItems.LETTUCE, 1, ModItems.TOAST, 1,
				ModItems.CHEESE, 1, Items.BOWL, 1), "after two salads");
		helper.succeed();
	}

	/** Shift makes a full stack, or eight of what doesn't stack, and everything counts as crafted. */
	@GameTest
	public void makesFullStacks(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		IntStream.range(0, 5).forEach(i -> give(player, some(Items.EGG, 16)));
		CookingStationMenu menu = open(helper, player);
		choose(helper, menu, player, ModItems.FRIED_EGG);
		menu.clickMenuButton(player, CookingStationMenu.MAKE_ALL);
		helper.assertValueEqual(count(player), Map.of(ModItems.FRIED_EGG, 64, Items.EGG, 16), "after a stack");
		helper.assertValueEqual(player.getStats().getValue(Stats.ITEM_CRAFTED.get(ModItems.FRIED_EGG)), 64, "crafted eggs");
		menu.clickMenuButton(player, CookingStationMenu.MAKE_ALL);
		helper.assertValueEqual(count(player), Map.of(ModItems.FRIED_EGG, 80), "after the rest");
		player.discard();

		Player creative = creative(helper);
		menu = open(helper, creative);
		choose(helper, menu, creative, ModItems.CAESAR_SALAD);
		menu.clickMenuButton(creative, CookingStationMenu.MAKE_ALL);
		helper.assertValueEqual(count(creative), Map.of(ModItems.CAESAR_SALAD, 8), "free salads, and nothing else");
		helper.succeed();
	}

	/** Many at once stop when the inventory is full, and nothing is lost or dropped. */
	@GameTest
	public void stopsWhenTheInventoryIsFull(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Inventory inventory = player.getInventory();
		IntStream.range(0, 36).forEach(slot -> inventory.setItem(slot, some(Items.COBBLESTONE, 64)));
		inventory.setItem(0, some(ModItems.BREAD_SLICE, 64));
		inventory.setItem(1, some(ModItems.CHEESE, 64));
		inventory.setItem(2, some(ModItems.CHEESE_SANDWICH, 59));
		CookingStationMenu menu = open(helper, player);
		choose(helper, menu, player, ModItems.CHEESE_SANDWICH);
		menu.clickMenuButton(player, CookingStationMenu.MAKE_ALL);
		helper.assertValueEqual(inventory.countItem(ModItems.CHEESE_SANDWICH), 64, "sandwiches");
		BatchRecipe recipe = menu.getRecipes().get(menu.getChosen()).value();
		helper.assertValueEqual(inventory.countItem(ModItems.BREAD_SLICE) + inventory.countItem(ModItems.CHEESE),
				128 - 5 * recipe.ingredients().stream().mapToInt(BatchRecipe.Portion::count).sum(), "slices left");
		helper.assertItemEntityNotPresent(ModItems.CHEESE_SANDWICH);
		helper.succeed();
	}

	/** Shift-clicking moves items between the inventory and the hotbar, and the menu closes when the station is gone. */
	@GameTest
	public void menuWorksLikeVanillas(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(STATION)));
		CookingStationMenu menu = open(helper, player);
		player.getInventory().setItem(0, some(Items.EGG, 5));
		menu.quickMoveStack(player, 27);
		helper.assertTrue(player.getInventory().getItem(9).is(Items.EGG) && player.getInventory().getItem(0).isEmpty(), "the eggs should be in the inventory");
		menu.quickMoveStack(player, 0);
		helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 5, "eggs in the hotbar");
		helper.assertTrue(menu.stillValid(player), "the menu should stay open");
		helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
		helper.assertTrue(!menu.stillValid(player), "the menu should close");
		BakingGameTests.assertDropped(helper, ModBlocks.COOKING_STATION_ITEM, 1);
		helper.succeed();
	}

	/** Each block only makes its own things. */
	@GameTest
	public void ovenAndStationKeepTheirRecipesApart(GameTestHelper helper) {
		Set<Item> dishes = dishes(helper).stream().map(CookingStationGameTests::result).collect(Collectors.toSet());
		helper.assertValueEqual(dishes.size(), 142, "different dishes");
		BatchRecipe.all(helper.getLevel(), BatchRecipe.Kind.BAKING).forEach(baked -> helper.assertTrue(!dishes.contains(result(baked.value())), "made in both: " + result(baked.value())));
		RecipeGameTests.craft(helper, ModBlocks.COOKING_STATION_ITEM, 1, List.of(), Items.DIAMOND, ModBlocks.CUTTING_BOARD_ITEM, Items.DIAMOND,
				Items.COPPER_BLOCK.weathering().unaffected(), ModBlocks.STOVE_ITEM, Items.COPPER_BLOCK.waxed().unaffected(),
				Items.COPPER_BLOCK.weathering().unaffected(), Items.NETHERITE_INGOT, Items.COPPER_BLOCK.weathering().unaffected());
		helper.succeed();
	}
}
