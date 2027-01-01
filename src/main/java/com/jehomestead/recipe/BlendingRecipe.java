package com.jehomestead.recipe;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Turns three fruits or scoops of ice cream, in any order, and a glass bottle into a drink.
 *
 * @param fallback whether this is only used when no other recipe fits the fruit
 */
public record BlendingRecipe(List<Ingredient> ingredients, ItemStackTemplate result, boolean fallback) implements Recipe<BlendingInput> {
	public static final int FRUITS = 3;

	public static final MapCodec<BlendingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Ingredient.CODEC.listOf(FRUITS, FRUITS).fieldOf("ingredients").forGetter(BlendingRecipe::ingredients),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(BlendingRecipe::result),
			Codec.BOOL.optionalFieldOf("fallback", false).forGetter(BlendingRecipe::fallback)
	).apply(instance, BlendingRecipe::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, BlendingRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(FRUITS)), BlendingRecipe::ingredients,
			ItemStackTemplate.STREAM_CODEC, BlendingRecipe::result,
			ByteBufCodecs.BOOL, BlendingRecipe::fallback,
			BlendingRecipe::new);

	public static Optional<BlendingRecipe> find(ServerLevel level, BlendingInput input) {
		return level.recipeAccess().getAllMatches(ModRecipes.BLENDING, input, level)
				.map(RecipeHolder::value)
				.min(Comparator.comparing(BlendingRecipe::fallback));
	}

	@Override
	public boolean matches(BlendingInput input, Level level) {
		return input.size() == ingredients.size() && matches(input, 0, 0);
	}

	/** Finds a different ingredient for this fruit and each one after it. The bits of {@code used} are ingredients that are taken. */
	private boolean matches(BlendingInput input, int fruit, int used) {
		if (fruit == input.size()) {
			return true;
		}

		for (int i = 0; i < ingredients.size(); i++) {
			if ((used & 1 << i) == 0 && ingredients.get(i).test(input.getItem(fruit)) && matches(input, fruit + 1, used | 1 << i)) {
				return true;
			}
		}

		return false;
	}

	@Override
	public ItemStack assemble(BlendingInput input) {
		return result.create();
	}

	/** Keeps it out of the recipe book, which has no page for blenders. */
	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public RecipeSerializer<BlendingRecipe> getSerializer() {
		return ModRecipes.BLENDING_SERIALIZER;
	}

	@Override
	public RecipeType<BlendingRecipe> getType() {
		return ModRecipes.BLENDING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(ingredients);
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_MISC;
	}
}
