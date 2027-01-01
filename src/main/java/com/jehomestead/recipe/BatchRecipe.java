package com.jehomestead.recipe;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import com.jehomestead.item.SharedTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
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
 * What a baker's oven or a cooking station makes. Players choose it by hand and pay for it from their inventory, so it never has to match anything.
 *
 * @param time in ticks. The cooking station needs none.
 */
public record BatchRecipe(Tab tab, List<Portion> ingredients, ItemStackTemplate result, int time, float experience) implements Recipe<RecipeInput> {
	public static final StreamCodec<RegistryFriendlyByteBuf, BatchRecipe> STREAM_CODEC = StreamCodec.composite(
			Tab.STREAM_CODEC, BatchRecipe::tab,
			Portion.STREAM_CODEC.apply(ByteBufCodecs.list()), BatchRecipe::ingredients,
			ItemStackTemplate.STREAM_CODEC, BatchRecipe::result,
			ByteBufCodecs.VAR_INT, BatchRecipe::time,
			ByteBufCodecs.FLOAT, BatchRecipe::experience,
			BatchRecipe::new);

	/** Which block it is for. */
	public enum Kind {
		BAKING("bakers_oven", 200, 5),
		COOKING("cooking_station", 0, 6);

		/** The name of the block, which its screen and its texts share. */
		public final String block;
		public final int defaultTime;
		/** As many as fit on the screen. */
		public final int maxIngredients;

		Kind(String block, int defaultTime, int maxIngredients) {
			this.block = block;
			this.defaultTime = defaultTime;
			this.maxIngredients = maxIngredients;
		}

		MapCodec<BatchRecipe> codec() {
			return RecordCodecBuilder.mapCodec(instance -> instance.group(
					Tab.CODEC.validate(tab -> tab.kind == this ? DataResult.success(tab) : DataResult.error(() -> tab.getSerializedName() + " is not a tab of the " + block))
							.fieldOf("tab").forGetter(BatchRecipe::tab),
					Portion.CODEC.listOf(1, maxIngredients).fieldOf("ingredients").forGetter(BatchRecipe::ingredients),
					ItemStackTemplate.CODEC.fieldOf("result").forGetter(BatchRecipe::result),
					ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("time", defaultTime).forGetter(BatchRecipe::time),
					Codec.FLOAT.optionalFieldOf("experience", 0F).forGetter(BatchRecipe::experience)
			).apply(instance, BatchRecipe::new));
		}

		public RecipeType<BatchRecipe> type() {
			return this == BAKING ? ModRecipes.BAKING : ModRecipes.COOKING;
		}
	}

	/** The pages of the menus. */
	public enum Tab implements StringRepresentable {
		BREAD(Kind.BAKING), PASTRIES(Kind.BAKING), CAKES(Kind.BAKING), PIES(Kind.BAKING),
		BREAKFAST(Kind.COOKING), SANDWICHES(Kind.COOKING), BOWLS(Kind.COOKING), MAINS(Kind.COOKING), RICE(Kind.COOKING),
		SIDES(Kind.COOKING), MEATS(Kind.COOKING), CREPES(Kind.COOKING), ICE_CREAM(Kind.COOKING);

		public static final Codec<Tab> CODEC = StringRepresentable.fromEnum(Tab::values);
		public static final StreamCodec<ByteBuf, Tab> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[index], Tab::ordinal);

		public final Kind kind;

		Tab(Kind kind) {
			this.kind = kind;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * Some of one ingredient.
	 *
	 * @param substitutes what will do instead, such as the same food raw or in one piece. The first ones are used up first.
	 */
	public record Portion(Ingredient ingredient, int count, List<Substitute> substitutes) {
		public static final Codec<Portion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(Portion::ingredient),
				ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Portion::count),
				Substitute.CODEC.listOf().optionalFieldOf("substitutes", List.of()).forGetter(Portion::substitutes)
		).apply(instance, Portion::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Portion> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, Portion::ingredient,
				ByteBufCodecs.VAR_INT, Portion::count,
				Substitute.STREAM_CODEC.apply(ByteBufCodecs.list()), Portion::substitutes,
				Portion::new);

		public Portion(Ingredient ingredient, int count) {
			this(ingredient, count, List.of());
		}

		/** Every item that will do as it is, as many as are needed. */
		public List<ItemStack> stacks() {
			return items(ingredient).map(item -> new ItemStack(item, count)).toList();
		}

	}

	/**
	 * @param pieces how many of the ingredient one of these is cut into
	 */
	public record Substitute(Ingredient ingredient, int pieces) {
		public static final Codec<Substitute> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(Substitute::ingredient),
				ExtraCodecs.intRange(1, 64).optionalFieldOf("pieces", 1).forGetter(Substitute::pieces)
		).apply(instance, Substitute::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Substitute> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, Substitute::ingredient,
				ByteBufCodecs.VAR_INT, Substitute::pieces,
				Substitute::new);

		/** How many of these it takes. */
		public int needed(int count) {
			return Math.ceilDiv(count, pieces);
		}

		/** Every item that will do, as many as it takes. */
		public List<ItemStack> stacks(int count) {
			return items(ingredient).map(item -> new ItemStack(item, needed(count))).toList();
		}
	}

	private static Stream<Holder<Item>> items(Ingredient ingredient) {
		return ingredient.items().sorted(Comparator.comparing(SharedTags::isForeign));
	}

	/** Every recipe for one block, tab by tab, those with few ingredients first. The order is the same on the server and on clients, so menus can use its numbers. */
	public static List<RecipeHolder<BatchRecipe>> all(Level level, Kind kind) {
		Stream<RecipeHolder<BatchRecipe>> recipes = level instanceof ServerLevel server
				? server.recipeAccess().getRecipes().stream().flatMap(recipe -> cast(recipe).stream()).filter(recipe -> recipe.value().kind() == kind)
				: level.recipeAccess().getSynchronizedRecipes().getAllOfType(kind.type()).stream();
		return recipes.sorted(Comparator.<RecipeHolder<BatchRecipe>, Tab>comparing(recipe -> recipe.value().tab())
				.thenComparing(recipe -> recipe.value().ingredients().size())
				.thenComparing(recipe -> recipe.id().identifier().toString())).toList();
	}

	/** The same recipe if it is one of these. */
	@SuppressWarnings("unchecked")
	public static Optional<RecipeHolder<BatchRecipe>> cast(RecipeHolder<?> recipe) {
		return recipe.value() instanceof BatchRecipe ? Optional.of((RecipeHolder<BatchRecipe>) recipe) : Optional.empty();
	}

	public Kind kind() {
		return tab.kind;
	}

	@Override
	public boolean matches(RecipeInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(RecipeInput input) {
		return result.create();
	}

	/** Keeps it out of the recipe book, which has no page for these blocks. */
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
	public RecipeSerializer<BatchRecipe> getSerializer() {
		return kind() == Kind.BAKING ? ModRecipes.BAKING_SERIALIZER : ModRecipes.COOKING_SERIALIZER;
	}

	@Override
	public RecipeType<BatchRecipe> getType() {
		return kind().type();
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
