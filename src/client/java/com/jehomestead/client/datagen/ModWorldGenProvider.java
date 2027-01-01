package com.jehomestead.client.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.RiceBlock;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.worldgen.FruitTreesFeature;
import com.jehomestead.worldgen.GrownFruitTreeFeature;
import com.jehomestead.worldgen.ModWorldGen;
import com.jehomestead.worldgen.VanillaOrchidsFeature;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BlockStateProviders;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.OffsetPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

public class ModWorldGenProvider extends FabricDynamicRegistryProvider {
	/** Some tries hit water, trees or an earlier plant, which leaves about 3 to 8 plants. */
	private static final int TRIES_PER_PATCH = 8;
	/** The strip of shallow water along a shore is narrow. Leaves about 3 to 5 plants. */
	private static final int TRIES_PER_WATER_PATCH = 32;

	public ModWorldGenProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	/** Features have to exist before placed features can refer to them, so both are made ahead of the files. */
	public static void build(RegistrySetBuilder registries) {
		registries.add(Registries.FEATURE, ModWorldGenProvider::features);
		registries.add(Registries.PLACED_FEATURE, ModWorldGenProvider::placedFeatures);
	}

	@Override
	protected void configure(HolderLookup.Provider registries, Entries entries) {
		entries.addAll(registries.lookupOrThrow(Registries.FEATURE));
		entries.addAll(registries.lookupOrThrow(Registries.PLACED_FEATURE));
	}

	private static void features(BootstrapContext<Feature> context) {
		ModPlants.VEGETABLES.forEach(vegetable ->
				context.register(vegetable.feature(), new SimpleBlockFeature(BlockStateProvider.of(
						vegetable.wild() instanceof RiceBlock rice ? rice.inWater() : vegetable.wild().defaultBlockState()))));

		HolderGetter<Feature> vanilla = context.lookup(Registries.FEATURE);
		tree(context, "apple", vanilla.getOrThrow(TreeFeatures.OAK));
		tree(context, "pear", vanilla.getOrThrow(TreeFeatures.BIRCH));
		tree(context, "sweet_cherry", vanilla.getOrThrow(TreeFeatures.CHERRY));
		tree(context, "plum", Holder.direct(smallDarkOak(context)));
		tree(context, "orange", vanilla.getOrThrow(TreeFeatures.ACACIA));
		tree(context, "lemon", vanilla.getOrThrow(TreeFeatures.ACACIA));
		tree(context, "banana", vanilla.getOrThrow(TreeFeatures.JUNGLE_TREE_NO_VINE));

		List<FruitTreesFeature.Entry> trees = ModPlants.FRUITS.stream()
				.map(fruit -> new FruitTreesFeature.Entry(ModWorldGen.tree(fruit), fruit.commonBiomes(), fruit.uncommonBiomes()))
				.toList();
		context.register(ModWorldGen.FRUIT_TREES, new FruitTreesFeature(trees, 1F / Fruit.COMMON_TREES, 1F / Fruit.UNCOMMON_TREES));
		context.register(ModWorldGen.VANILLA_ORCHIDS, new VanillaOrchidsFeature(1F / ModWorldGen.ORCHID_TREES));
	}

	private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
		HolderGetter<Feature> features = context.lookup(Registries.FEATURE);
		ModPlants.VEGETABLES.forEach(vegetable -> patches(context, vegetable, features.getOrThrow(vegetable.feature())));
		// These run once per chunk and look for the trees themselves.
		context.register(ModWorldGen.PLACED_FRUIT_TREES, new PlacedFeature(features.getOrThrow(ModWorldGen.FRUIT_TREES), List.of()));
		context.register(ModWorldGen.PLACED_VANILLA_ORCHIDS, new PlacedFeature(features.getOrThrow(ModWorldGen.VANILLA_ORCHIDS), List.of()));
	}

	private static void patches(BootstrapContext<PlacedFeature> context, Vegetable vegetable, Holder<Feature> plant) {
		// The heightmap is the first block above the ground or the water.
		List<PlacementModifier> spot = vegetable.growsInWater()
				? List.of(OffsetPlacement.of(Direction.DOWN), BlockPredicateFilter.forPredicate(waterEdge()))
				: List.of(BlockPredicateFilter.forPredicate(openGround()));

		for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
			List<PlacementModifier> placement = new ArrayList<>(List.of(
					RarityFilter.onAverageOnceEvery(vegetable.growsInWater() ? chunksPerWaterPatch(rarity) : rarity.chunksPerPatch()),
					InSquarePlacement.spread(),
					// Looks through leaves, or patches would hardly ever grow in jungles and taigas.
					HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
					BiomeFilter.biome(),
					CountPlacement.of(vegetable.growsInWater() ? TRIES_PER_WATER_PATCH : TRIES_PER_PATCH),
					OffsetPlacement.ofTriangle(5, 0),
					// Each plant finds its own ground, so patches also grow on slopes and along the water.
					HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)));
			placement.addAll(spot);
			context.register(vegetable.patch(rarity), new PlacedFeature(plant, placement));
		}
	}

	/**
	 * Most patches miss the shore: about 2 of 3 in swamps, 6 of 7 at rivers and 9 of 10 elsewhere.
	 * Trying that much more often leaves as many as the rarity promises.
	 */
	private static int chunksPerWaterPatch(Vegetable.Rarity rarity) {
		return switch (rarity) {
			case RIVERBANK -> 2;
			case COMMON -> 5;
			case UNCOMMON -> 4;
			case RARE -> 12;
		};
	}

	private static BlockPredicate openGround() {
		return BlockPredicate.allOf(
				BlockPredicate.anyOf(BlockPredicate.ONLY_IN_AIR_PREDICATE, BlockPredicate.matchesBlocks(Blocks.SHORT_GRASS, Blocks.FERN)),
				// The ground of mangrove swamps is mud.
				BlockPredicate.matchesBlocks(Direction.DOWN, Blocks.GRASS_BLOCK, Blocks.MUD));
	}

	/** Open water no more than two blocks from the shore. The plant itself checks that it is one block deep, with dirt below. */
	private static BlockPredicate waterEdge() {
		List<BlockPredicate> shore = Direction.Plane.HORIZONTAL.stream()
				.flatMap(direction -> Stream.of(1, 2).map(distance ->
						BlockPredicate.matchesTag(Vec3i.ZERO.relative(direction, distance), BlockTags.SUPPORTS_VEGETATION)))
				.toList();
		return BlockPredicate.allOf(BlockPredicate.matchesBlocks(Blocks.WATER, Blocks.SEAGRASS), BlockPredicate.anyOf(shore));
	}

	private static void tree(BootstrapContext<Feature> context, String name, Holder<Feature> grown) {
		Fruit fruit = ModPlants.FRUITS.stream().filter(entry -> entry.name().equals(name)).findFirst().orElseThrow();
		context.register(fruit.tree(), new GrownFruitTreeFeature(grown, ModWorldGen.tree(fruit)));
	}

	/** Vanilla's dark oaks need four saplings. This one has the shape of a small oak, so one is enough. */
	private static TreeFeature smallDarkOak(BootstrapContext<Feature> context) {
		return new TreeFeature.Builder(
				BlockStateProvider.of(Blocks.DARK_OAK_LOG), new StraightTrunkPlacer(4, 2, 0),
				BlockStateProvider.of(Blocks.DARK_OAK_LEAVES), new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 3),
				new TwoLayersFeatureSize(1, 0, 1),
				context.lookup(Registries.BLOCK_STATE_PROVIDER).getOrThrow(BlockStateProviders.SOIL_BENEATH_TREE)
		).ignoreVines().build();
	}

	@Override
	public String getName() {
		return "JEHomestead world generation";
	}
}
