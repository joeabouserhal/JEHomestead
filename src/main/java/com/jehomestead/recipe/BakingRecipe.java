package com.jehomestead.recipe;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What a baker's oven bakes. Players choose it by hand and pay for it from their inventory, so it never has to match anything.
 *
 * @param time in ticks
 */
public record BakingRecipe(Tab tab, List<Portion> ingredients, ItemStackTemplate result, int time, float experience) implements Recipe<RecipeInput> {
	public static final int MAX_INGREDIENTS = 5;
	private static final int DEFAULT_TIME = 200;

	public static final MapCodec<BakingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Tab.CODEC.fieldOf("tab").forGetter(BakingRecipe::tab),
			Portion.CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(BakingRecipe::ingredients),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(BakingRecipe::result),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(BakingRecipe::time),
			Codec.FLOAT.optionalFieldOf("experience", 0F).forGetter(BakingRecipe::experience)
	).apply(instance, BakingRecipe::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, BakingRecipe> STREAM_CODEC = StreamCodec.composite(
			Tab.STREAM_CODEC, BakingRecipe::tab,
			Portion.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), BakingRecipe::ingredients,
			ItemStackTemplate.STREAM_CODEC, BakingRecipe::result,
			ByteBufCodecs.VAR_INT, BakingRecipe::time,
			ByteBufCodecs.FLOAT, BakingRecipe::experience,
			BakingRecipe::new);

	/** The pages of the oven's menu. */
	public enum Tab implements StringRepresentable {
		BREAD, PASTRIES, CAKES, PIES;

		public static final Codec<Tab> CODEC = StringRepresentable.fromEnum(Tab::values);
		public static final StreamCodec<ByteBuf, Tab> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[index], Tab::ordinal);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** Some of one ingredient. */
	public record Portion(Ingredient ingredient, int count) {
		public static final Codec<Portion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(Portion::ingredient),
				ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Portion::count)
		).apply(instance, Portion::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Portion> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, Portion::ingredient,
				ByteBufCodecs.VAR_INT, Portion::count,
				Portion::new);

		/** Every item that will do, as many as are needed. */
		public List<ItemStack> stacks() {
			return ingredient.items().map(item -> new ItemStack(item, count)).toList();
		}
	}

	/** Every recipe, tab by tab, those with few ingredients first. The order is the same on the server and on clients, so menus can use its numbers. */
	public static List<RecipeHolder<BakingRecipe>> all(Level level) {
		Stream<RecipeHolder<BakingRecipe>> recipes = level instanceof ServerLevel server
				? server.recipeAccess().getRecipes().stream().flatMap(recipe -> cast(recipe).stream())
				: level.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipes.BAKING).stream();
		return recipes.sorted(Comparator.<RecipeHolder<BakingRecipe>, Tab>comparing(recipe -> recipe.value().tab())
				.thenComparing(recipe -> recipe.value().ingredients().size())
				.thenComparing(recipe -> recipe.id().identifier().toString())).toList();
	}

	/** The same recipe if it is one of these. */
	@SuppressWarnings("unchecked")
	public static Optional<RecipeHolder<BakingRecipe>> cast(RecipeHolder<?> recipe) {
		return recipe.value() instanceof BakingRecipe ? Optional.of((RecipeHolder<BakingRecipe>) recipe) : Optional.empty();
	}

	@Override
	public boolean matches(RecipeInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(RecipeInput input) {
		return result.create();
	}

	/** Keeps it out of the recipe book, which has no page for ovens. */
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
	public RecipeSerializer<BakingRecipe> getSerializer() {
		return ModRecipes.BAKING_SERIALIZER;
	}

	@Override
	public RecipeType<BakingRecipe> getType() {
		return ModRecipes.BAKING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_MISC;
	}
}
