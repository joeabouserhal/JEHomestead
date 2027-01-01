package com.jehomestead.gametest;

import java.util.List;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.PlacedFoodBlock;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.SharedTags;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.recipe.BatchRecipe;
import com.jehomestead.recipe.CuttingRecipe;
import com.jehomestead.worldgen.Habitat;
import com.jehomestead.worldgen.ModWorldGen;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** How the mod gets along with others. The biomes for these tests are in the resources, and are tagged like those of other mods. */
public class SharingGameTests {
	/** Recipes use these tags in place of items, so without other mods they must not let in anything else. */
	@GameTest
	public void sharedTagsHoldOneItem(GameTestHelper helper) {
		Stream.of(SharedTags.ours(), SharedTags.vanilla()).forEach(tags -> tags.forEach((item, tag) -> {
			List<Item> items = StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(tag).spliterator(), false).filter(holder -> !SharedTags.isForeign(holder)).map(Holder::value).toList();
			helper.assertValueEqual(items, List.of(item), "items in " + tag.location());
			helper.assertValueEqual(SharedTags.item(tag), item, "item of " + tag.location());
		}));
		helper.succeed();
	}

	/** Other mods may have recipes of their own for their tomatoes in a furnace, or for one alone on a crafting table. */
	@GameTest
	public void recipesWithOneItemAreExact(GameTestHelper helper) {
		int found = 0;

		for (RecipeHolder<?> recipe : helper.getLevel().recipeAccess().getRecipes()) {
			List<Ingredient> ingredients = recipe.value().placementInfo().ingredients();

			if (recipe.id().identifier().getNamespace().equals(JEHomestead.MOD_ID) && ingredients.size() == 1 && isVanillaType(recipe.value())) {
				found++;
				boolean shared = ingredients.getFirst().display() instanceof SlotDisplay.TagSlotDisplay(HolderSet<Item> items)
						&& items instanceof HolderSet.Named<Item> tag && SharedTags.item(tag.key()) != null;
				helper.assertFalse(shared, recipe.id().identifier() + " should only take the item itself");
			}
		}

		helper.assertTrue(found > 50, "only " + found + " recipes");
		helper.succeed();
	}

	/** Another mod's tomatoes go into dishes, but what is left over is ours. */
	@GameTest
	public void dishesTakeItemsOfOtherMods(GameTestHelper helper) {
		Item tomato = OtherMod.item("tomato");
		int found = 0;

		for (RecipeHolder<BatchRecipe> recipe : BatchRecipe.all(helper.getLevel(), BatchRecipe.Kind.COOKING)) {
			for (BatchRecipe.Portion portion : recipe.value().ingredients()) {
				boolean takes = portion.ingredient().test(new ItemStack(tomato)) || portion.substitutes().stream().anyMatch(substitute -> substitute.ingredient().test(new ItemStack(tomato)));
				boolean takesOurs = portion.ingredient().test(new ItemStack(ModItems.TOMATO)) || portion.substitutes().stream().anyMatch(substitute -> substitute.ingredient().test(new ItemStack(ModItems.TOMATO)));
				helper.assertValueEqual(takes, takesOurs, "takes another tomato in " + recipe.id().identifier());
				helper.assertFalse(portion.stacks().getFirst().is(tomato), "our items should come first in " + recipe.id().identifier());
				found += takes ? 1 : 0;
			}
		}

		helper.assertTrue(found > 5, "only " + found + " dishes with tomatoes");
		helper.assertTrue(CuttingRecipe.find(helper.getLevel(), new ItemStack(tomato)).orElseThrow().value().assemble(new SingleRecipeInput(new ItemStack(tomato))).is(ModItems.TOMATO_SLICES), "another tomato is cut into slices");
		helper.succeed();
	}

	/** Food of another mod that is a block already places that block, even while sneaking. */
	@GameTest
	public void otherFoodBlocksPlaceThemselves(GameTestHelper helper) {
		BlockPos floor = new BlockPos(2, 1, 2);
		helper.setBlock(floor, Blocks.OAK_PLANKS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherMod.item("stew")));
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(floor)).add(0, 0.5, 0), Direction.UP, helper.absolutePos(floor), false);
		helper.assertValueEqual(PlacedFoodBlock.place(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit), InteractionResult.PASS, "what we do with it");
		helper.assertBlockPresent(Blocks.AIR, floor.above());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSHROOM_STEW));
		helper.assertTrue(PlacedFoodBlock.place(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit).consumesAction(), "vanilla's stew is still placed");
		helper.succeed();
	}

	private static boolean isVanillaType(Recipe<?> recipe) {
		return recipe instanceof AbstractCookingRecipe || recipe instanceof ShapelessRecipe;
	}

	@GameTest
	public void plantsGrowInBiomesOfOtherMods(GameTestHelper helper) {
		Registry<Biome> biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Holder<Biome> savanna = biomes.getOrThrow(Biomes.SAVANNA);
		Holder<Biome> bushland = biomes.getOrThrow(biome("bushland"));
		Holder<Biome> snowy = biomes.getOrThrow(biome("snowy_bushland"));
		int grown = 0;

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
				boolean grows = has(savanna, vegetable.patch(rarity));
				grown += grows ? 1 : 0;
				helper.assertValueEqual(has(bushland, vegetable.patch(rarity)), grows, vegetable.name() + " " + rarity);
				helper.assertFalse(has(snowy, vegetable.patch(rarity)), vegetable.name() + " in the snow");
			}
		}

		helper.assertTrue(grown > 3, "only " + grown + " kinds grow");
		helper.assertTrue(has(bushland, ModWorldGen.PLACED_FRUIT_TREES) && !has(snowy, ModWorldGen.PLACED_FRUIT_TREES), "fruit trees");
		helper.assertValueEqual(Habitat.of(savanna, helper.getLevel().registryAccess()), savanna, "vanilla's biomes stay as they are");
		helper.succeed();
	}

	private static ResourceKey<Biome> biome(String name) {
		return ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(OtherMod.ID, name));
	}

	private static boolean has(Holder<Biome> biome, ResourceKey<PlacedFeature> feature) {
		return biome.value().getGenerationSettings().features().stream().anyMatch(step -> step.stream().anyMatch(placed -> placed.is(feature)));
	}
}
