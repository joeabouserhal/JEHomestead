package com.jehomestead.gametest;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.jehomestead.item.ModItems;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.FruitLeavesBlock;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.RiceBlock;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.worldgen.FruitTreesFeature;
import com.jehomestead.worldgen.Habitat;
import com.jehomestead.worldgen.ModWorldGen;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluids;

/** Crops, wild plants, fruit leaves and fruit saplings. */
public class PlantGameTests {
	private static final BlockPos GROUND = new BlockPos(3, 1, 3);
	private static final BlockPos PLANT = GROUND.above();
	/** Beside the block that is the log. */
	private static final BlockPos ORCHID = GROUND.north();
	private static final int TRIES = 300;
	private static final Vegetable RICE = ModPlants.VEGETABLES.stream().filter(Vegetable::growsInWater).findFirst().orElseThrow();

	@GameTest(skyAccess = true)
	public void seedsGrowIntoRipeCrops(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			Block soil = vegetable.growsInWater() ? Blocks.DIRT : Blocks.FARMLAND;
			prepare(helper, vegetable, soil);
			plant(helper, vegetable);
			helper.assertBlockPresent(vegetable.crop(), PLANT);
			helper.assertTrue(((BonemealableBlock) vegetable.crop()).isValidBonemealTarget(level, pos, level.getBlockState(pos), BonemealSource.INTERACTION),
					vegetable.name() + " takes no bone meal");
			int ticks = 0;

			while (level.getBlockState(pos).isRandomlyTicking() && ticks++ < 2000) {
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}

			helper.assertBlockProperty(PLANT, CropBlock.AGE, CropBlock.MAX_AGE);
			helper.assertBlockPresent(soil, GROUND);
		}

		helper.succeed();
	}

	@GameTest
	public void cropsDropVegetablesOnlyWhenRipe(GameTestHelper helper) {
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			BlockState crop = vegetable.crop().defaultBlockState();

			for (int age = 0; age < CropBlock.MAX_AGE; age++) {
				BlockState state = crop.setValue(CropBlock.AGE, age);
				assertDrops(helper, state, vegetable.food(), 0, 0);
				assertDrops(helper, state, vegetable.seeds(), 1, 1);
			}

			BlockState ripe = crop.setValue(CropBlock.AGE, CropBlock.MAX_AGE);
			assertDrops(helper, ripe, vegetable.food(), 1, 2);
			assertDrops(helper, ripe, vegetable.seeds(), 1, 4);
		}

		helper.succeed();
	}

	@GameTest
	public void wildPlantsDropSeedsAndNeedSoil(GameTestHelper helper) {
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			BlockState wild = vegetable.wild() instanceof RiceBlock rice ? rice.inWater() : vegetable.wild().defaultBlockState();
			assertDrops(helper, wild, vegetable.food(), 1, 2);
			assertDrops(helper, wild, vegetable.seeds(), 1, 2);

			prepare(helper, vegetable, Blocks.GRASS_BLOCK);

			if (vegetable.growsInWater()) {
				DoublePlantBlock.placeAt(helper.getLevel(), wild, helper.absolutePos(PLANT), Block.UPDATE_ALL);
			} else {
				helper.setBlock(PLANT, wild);
			}

			helper.assertBlockPresent(vegetable.wild(), PLANT);
			helper.setBlock(GROUND, Blocks.STONE);
			helper.assertBlockPresent(vegetable.growsInWater() ? Blocks.WATER : Blocks.AIR, PLANT);
			helper.assertBlockPresent(Blocks.AIR, PLANT.above());
		}

		helper.killAllEntities();
		helper.succeed();
	}

	/** One block of water, no more and no less, with dirt below. */
	@GameTest(skyAccess = true)
	public void riceNeedsOneBlockOfWater(GameTestHelper helper) {
		for (Block soil : List.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.MUD)) {
			prepare(helper, RICE, soil);
			plant(helper, RICE);
			helper.assertBlockPresent(RICE.crop(), PLANT);
			helper.assertBlockPresent(Blocks.AIR, PLANT.above());
		}

		for (Block soil : List.of(Blocks.SAND, Blocks.GRAVEL, Blocks.STONE)) {
			prepare(helper, RICE, soil);
			plant(helper, RICE);
			helper.assertBlockPresent(Blocks.WATER, PLANT);
		}

		// Too dry
		for (Block soil : List.of(Blocks.DIRT, Blocks.FARMLAND)) {
			prepare(helper, RICE, soil);
			helper.setBlock(PLANT, Blocks.AIR);
			plant(helper, RICE);
			helper.assertBlockPresent(Blocks.AIR, PLANT);
		}

		// Too deep
		prepare(helper, RICE, Blocks.DIRT);
		helper.setBlock(PLANT.above(), Blocks.WATER);
		plant(helper, RICE);
		helper.assertBlockPresent(Blocks.WATER, PLANT);

		// The other vegetables do not grow in water.
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			if (!vegetable.growsInWater()) {
				prepare(helper, RICE, Blocks.DIRT);
				plant(helper, vegetable);
				helper.assertBlockPresent(Blocks.WATER, PLANT);
			}
		}

		helper.succeed();
	}

	/** Bone meal works on both halves, and the plant is never half grown. */
	@GameTest(skyAccess = true)
	public void riceGrowsOutOfTheWater(GameTestHelper helper) {
		for (int round = 0; round < 10; round++) {
			prepare(helper, RICE, Blocks.DIRT);
			plant(helper, RICE);
			int uses = 0;

			while (helper.getBlockState(PLANT).getValue(CropBlock.AGE) < CropBlock.MAX_AGE) {
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 2));
				helper.useBlock(uses % 2 == 0 ? PLANT : PLANT.above(), player);
				helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "bone meal left");
				helper.assertTrue(++uses <= 4, "rice needs too much bone meal");
				BlockState lower = helper.getBlockState(PLANT);
				BlockState upper = helper.getBlockState(PLANT.above());
				helper.assertTrue(upper.is(RICE.crop()) && upper.getValue(RiceBlock.HALF) == DoubleBlockHalf.UPPER, "no upper half: " + upper);
				helper.assertValueEqual(upper.getValue(CropBlock.AGE), lower.getValue(CropBlock.AGE), "age of the upper half");
				helper.assertTrue(lower.getFluidState().isSourceOfType(Fluids.WATER) && upper.getFluidState().isEmpty(), "water in " + lower + " and " + upper);
			}
		}

		// Nothing may be in the way.
		prepare(helper, RICE, Blocks.DIRT);
		plant(helper, RICE);
		helper.setBlock(PLANT.above(), Blocks.TORCH);
		helper.assertFalse(((BonemealableBlock) RICE.crop()).isValidBonemealTarget(helper.getLevel(), helper.absolutePos(PLANT), helper.getBlockState(PLANT), BonemealSource.INTERACTION),
				"rice grows into other blocks");
		helper.succeed();
	}

	/** Whichever half is broken, all of it goes, it drops once and the water stays. */
	@GameTest(skyAccess = true)
	public void breakingRiceLeavesTheWater(GameTestHelper helper) {
		ServerPlayer player = FakePlayer.get(helper.getLevel());

		for (BlockState state : List.of(((RiceBlock) RICE.crop()).inWater().setValue(CropBlock.AGE, CropBlock.MAX_AGE), ((RiceBlock) RICE.wild()).inWater())) {
			for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
				player.setGameMode(mode);

				for (BlockPos half : List.of(PLANT, PLANT.above())) {
					prepare(helper, RICE, Blocks.DIRT);
					helper.killAllEntities();
					DoublePlantBlock.placeAt(helper.getLevel(), state, helper.absolutePos(PLANT), Block.UPDATE_ALL);
					helper.assertBlockPresent(state.getBlock(), PLANT.above());
					player.gameMode.destroyBlock(helper.absolutePos(half));
					helper.assertBlockPresent(Blocks.WATER, PLANT);
					helper.assertBlockPresent(Blocks.AIR, PLANT.above());
					int food = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.RICE)).mapToInt(ItemStack::getCount).sum();
					helper.assertTrue(mode == GameType.CREATIVE ? food == 0 : food == 1 || food == 2, "breaking " + half + " of " + state + " dropped " + food + " rice");
				}
			}
		}

		// A bucket takes the water, and with it the plant.
		prepare(helper, RICE, Blocks.DIRT);
		DoublePlantBlock.placeAt(helper.getLevel(), ((RiceBlock) RICE.wild()).inWater(), helper.absolutePos(PLANT), Block.UPDATE_ALL);
		BlockPos pos = helper.absolutePos(PLANT);
		ItemStack bucket = ((RiceBlock) RICE.wild()).pickupBlock(null, helper.getLevel(), pos, helper.getBlockState(PLANT));
		helper.assertTrue(bucket.is(Items.WATER_BUCKET), "the bucket is " + bucket);
		helper.assertBlockPresent(Blocks.AIR, PLANT);
		helper.assertBlockPresent(Blocks.AIR, PLANT.above());
		helper.killAllEntities();
		helper.succeed();
	}

	@GameTest
	public void pickingDropsFruitThatGrowsBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);

		for (Fruit fruit : ModPlants.FRUITS) {
			Set<Integer> amounts = new HashSet<>();

			for (int i = 0; i < 20; i++) {
				helper.killAllEntities();
				helper.setBlock(GROUND, fruit.log());
				helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.RIPE));
				helper.useBlock(PLANT, helper.makeMockPlayer(GameType.SURVIVAL));
				assertAge(helper, FruitLeavesBlock.BARE);
				List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM);
				helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(fruit.food()), "picking " + fruit.name() + " dropped " + dropped);
				amounts.add(dropped.getFirst().getItem().getCount());
			}

			helper.assertValueEqual(amounts, Set.of(1, 2), "amounts picked of " + fruit.name());
			helper.killAllEntities();

			// Nothing happens until it is ripe again.
			helper.useBlock(PLANT, helper.makeMockPlayer(GameType.SURVIVAL));
			helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "bare " + fruit.name() + " leaves gave fruit");

			int ticks = 0;

			while (level.getBlockState(pos).getValue(FruitLeavesBlock.AGE) < FruitLeavesBlock.RIPE && ticks++ < 1000) {
				helper.assertTrue(level.getBlockState(pos).isRandomlyTicking(), fruit.name() + " leaves stopped growing");
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}

			assertAge(helper, FruitLeavesBlock.RIPE);
		}

		helper.killAllEntities();
		helper.succeed();
	}

	/** Each step should take about 10 minutes, so 9 random ticks. */
	@GameTest
	public void fruitTakesAboutTwentyMinutes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);
		RandomSource random = RandomSource.create(1);
		Fruit fruit = ModPlants.FRUITS.getFirst();
		helper.setBlock(GROUND, fruit.log());
		int ticks = 0;

		for (int i = 0; i < 300; i++) {
			helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.BARE));

			while (level.getBlockState(pos).getValue(FruitLeavesBlock.AGE) < FruitLeavesBlock.RIPE) {
				level.getBlockState(pos).randomTick(level, pos, random);
				ticks++;
			}
		}

		// 3 random ticks for the 4096 blocks of a section, 20 times a second.
		double minutes = ticks / 300.0 * 4096 / 3 / 20 / 60;
		helper.assertTrue(minutes > 18 && minutes < 23, "fruit takes " + minutes + " minutes");
		helper.succeed();
	}

	@GameTest
	public void boneMealMovesFruitOneStep(GameTestHelper helper) {
		for (Fruit fruit : ModPlants.FRUITS) {
			helper.setBlock(GROUND, fruit.log());
			helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.BARE));

			for (int age : new int[] {FruitLeavesBlock.FLOWERING, FruitLeavesBlock.RIPE}) {
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 2));
				helper.useBlock(PLANT, player);
				assertAge(helper, age);
				helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "bone meal left");
			}
		}

		helper.succeed();
	}

	@GameTest
	public void leavesWithoutATreeGrowNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);

		for (Fruit fruit : ModPlants.FRUITS) {
			BlockState placed = fruit.leaves().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
			helper.setBlock(PLANT, placed);
			helper.assertFalse(placed.isRandomlyTicking(), "lone " + fruit.name() + " leaves grow");
			helper.assertFalse(fruit.leaves().isValidBonemealTarget(level, pos, placed, BonemealSource.INTERACTION), "lone " + fruit.name() + " leaves take bone meal");

			for (int i = 0; i < 200; i++) {
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}

			assertAge(helper, FruitLeavesBlock.BARE);
		}

		helper.succeed();
	}

	@GameTest
	public void fruitLeavesDecayWithoutTheirLog(GameTestHelper helper) {
		Fruit fruit = ModPlants.FRUITS.getFirst();
		helper.setBlock(GROUND, fruit.log());
		helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.RIPE));
		helper.setBlock(GROUND, Blocks.AIR);
		helper.runAfterDelay(5, () -> {
			BlockPos pos = helper.absolutePos(PLANT);
			BlockState state = helper.getLevel().getBlockState(pos);

			// Once in a while, the world's own random tick is faster.
			if (!state.isAir()) {
				helper.assertValueEqual(state.getValue(LeavesBlock.DISTANCE), LeavesBlock.DECAY_DISTANCE, "distance to a log");
				state.randomTick(helper.getLevel(), pos, helper.getLevel().getRandom());
			}

			helper.assertBlockPresent(Blocks.AIR, PLANT);
			helper.killAllEntities();
			helper.succeed();
		});
	}

	@GameTest
	public void breakingFruitLeavesDropsTheRightThings(GameTestHelper helper) {
		for (Fruit fruit : ModPlants.FRUITS) {
			assertDrops(helper, nearLog(fruit, FruitLeavesBlock.RIPE), fruit.food(), 1, 2);
			assertDrops(helper, nearLog(fruit, FruitLeavesBlock.FLOWERING), fruit.food(), 0, 0);
			assertDrops(helper, nearLog(fruit, FruitLeavesBlock.BARE), fruit.food(), 0, 0);

			// 5 % of the leaves, like vanilla's.
			int saplings = 0;

			for (int i = 0; i < 2000; i++) {
				saplings += count(helper, nearLog(fruit, FruitLeavesBlock.BARE), ItemStack.EMPTY, fruit.sapling().asItem());
			}

			helper.assertTrue(saplings > 60 && saplings < 145, saplings + " saplings from 2000 " + fruit.name() + " leaves");
			ItemStack shears = new ItemStack(Items.SHEARS);
			helper.assertValueEqual(count(helper, nearLog(fruit, FruitLeavesBlock.RIPE), shears, fruit.leaves().asItem()), 1, "sheared leaves");
		}

		helper.succeed();
	}

	/** High above the other tests, so that the trees have room. */
	@GameTest(maxTicks = 200)
	public void everySaplingGrowsATreeWithFruit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos ground = helper.absolutePos(new BlockPos(3, 60, 3));

		for (Fruit fruit : ModPlants.FRUITS) {
			for (int round = 0; round < 5; round++) {
				BlockPos.betweenClosed(ground.offset(-1, 0, -1), ground.offset(1, 0, 1)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState()));
				BlockPos trunk = ground.above();
				level.setBlockAndUpdate(trunk, fruit.sapling().defaultBlockState());

				for (int i = 0; i < 100 && level.getBlockState(trunk).is(fruit.sapling()); i++) {
					((SaplingBlock) fruit.sapling()).advanceTree(level, trunk, level.getBlockState(trunk), level.getRandom());
				}

				helper.assertTrue(level.getBlockState(trunk).is(fruit.log()), "the " + fruit.name() + " sapling did not grow");
				int leaves = 0;
				int fruitLeaves = 0;

				for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-9, 0, -9), ground.offset(9, 18, 9))) {
					BlockState state = level.getBlockState(pos);
					leaves += state.is(fruit.treeLeaves()) ? 1 : 0;

					if (state.is(fruit.leaves())) {
						fruitLeaves++;
						helper.assertTrue(state.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE && !state.getValue(LeavesBlock.PERSISTENT),
								fruit.name() + " leaves would decay or last forever: " + state);
					}
				}

				helper.assertTrue(fruitLeaves >= 2 && fruitLeaves < leaves, fruit.name() + " tree has " + fruitLeaves + " fruit leaves and " + leaves + " others");
				BlockPos.betweenClosed(ground.offset(-9, 0, -9), ground.offset(9, 18, 9))
						.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
			}
		}

		helper.succeed();
	}

	/** Oranges and lemons grow on the same trees. Neither may take all of them. */
	@GameTest(maxTicks = 200)
	public void fruitsShareAKindOfTree(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		FruitTreesFeature trees = (FruitTreesFeature) level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(ModWorldGen.FRUIT_TREES).value();
		// As if every biome were at its best for every fruit.
		FruitTreesFeature everywhere = new FruitTreesFeature(trees.trees().stream()
				.map(entry -> new FruitTreesFeature.Entry(entry.tree(), BiomeTags.IS_OVERWORLD, BiomeTags.IS_OVERWORLD)).toList(), trees.commonChance(), trees.uncommonChance());
		List<Fruit> sharing = ModPlants.FRUITS.stream().filter(fruit -> fruit.log() == Blocks.ACACIA_LOG).toList();
		helper.assertValueEqual(sharing.size(), 2, "fruits on acacias");
		BlockPos trunk = helper.absolutePos(new BlockPos(3, 60, 3));
		BlockPos top = trunk.above(2);
		level.setBlockAndUpdate(trunk.below(), Blocks.GRASS_BLOCK.defaultBlockState());
		BlockPos.betweenClosed(trunk, top).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.ACACIA_LOG.defaultBlockState()));
		List<BlockPos> crown = Direction.Plane.HORIZONTAL.stream().map(top::relative).toList();
		Map<Block, Integer> found = new HashMap<>();
		int tries = 1000;

		for (int i = 0; i < tries; i++) {
			crown.forEach(pos -> level.setBlock(pos, Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1), Block.UPDATE_CLIENTS));
			boolean placed = everywhere.place(level, level.getChunkSource().getGenerator(), level.getRandom(), trunk);
			List<Block> fruit = crown.stream().map(pos -> level.getBlockState(pos).getBlock()).filter(block -> block != Blocks.ACACIA_LEAVES).distinct().toList();
			helper.assertValueEqual(fruit.size(), placed ? 1 : 0, "kinds of fruit on one tree");
			fruit.forEach(block -> found.merge(block, 1, Integer::sum));
		}

		for (Fruit fruit : sharing) {
			int trees10 = found.getOrDefault(fruit.leaves(), 0) * Fruit.COMMON_TREES;
			helper.assertTrue(trees10 > tries * 0.6 && trees10 < tries * 1.4, fruit.name() + " grew on " + trees10 / 10 + " of " + tries + " trees");
		}

		BlockPos.betweenClosed(trunk.offset(-1, -1, -1), top.offset(1, 0, 1)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
		helper.succeed();
	}

	@GameTest
	public void plantsGrowInTheirBiomesOnly(GameTestHelper helper) {
		helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().forEach(biome -> {
			// Another mod's biome is like one of vanilla's.
			Holder<Biome> like = Habitat.of(biome, helper.getLevel().registryAccess());
			Predicate<ResourceKey<PlacedFeature>> has = key -> biome.value().getGenerationSettings().features().stream()
					.anyMatch(step -> step.stream().anyMatch(feature -> feature.is(key)));

			for (Vegetable vegetable : ModPlants.VEGETABLES) {
				int chances = 0;

				for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
					boolean listed = like.is(vegetable.biomes(rarity));
					chances += listed ? 1 : 0;
					helper.assertValueEqual(has.test(vegetable.patch(rarity)), listed, vegetable.name() + " " + rarity + " in " + biome.key());
				}

				helper.assertTrue(chances <= 1, vegetable.name() + " is listed twice for " + biome.key());
			}

			boolean fruit = ModPlants.FRUITS.stream().anyMatch(entry -> like.is(entry.commonBiomes()) || like.is(entry.uncommonBiomes()));
			helper.assertValueEqual(has.test(ModWorldGen.PLACED_FRUIT_TREES), fruit, "fruit trees in " + biome.key());
			helper.assertValueEqual(has.test(ModWorldGen.PLACED_VANILLA_ORCHIDS), like.is(ModWorldGen.GROWS_VANILLA), "vanilla orchids in " + biome.key());
			helper.assertFalse(fruit && !like.is(BiomeTags.IS_OVERWORLD), "fruit trees outside of the Overworld in " + biome.key());
		});

		assertUsed(helper, ModWorldGen.GROWS_VANILLA);

		for (Fruit fruit : ModPlants.FRUITS) {
			assertUsed(helper, fruit.commonBiomes());
		}

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			Vegetable.Rarity.ALL.stream()
					.filter(rarity -> rarity != Vegetable.Rarity.RIVERBANK || vegetable.food() == ModItems.CUCUMBER || vegetable.food() == ModItems.RICE)
					.forEach(rarity -> assertUsed(helper, vegetable.biomes(rarity)));
		}

		helper.succeed();
	}

	@GameTest
	public void plantsCanBeComposted(GameTestHelper helper) {
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			assertCompostable(helper, vegetable.food());
			assertCompostable(helper, vegetable.seeds());
		}

		assertCompostable(helper, ModPlants.VANILLA_BEANS);

		for (Fruit fruit : ModPlants.FRUITS) {
			assertCompostable(helper, fruit.food());
			assertCompostable(helper, fruit.sapling().asItem());
			assertCompostable(helper, fruit.leaves().asItem());
		}

		helper.succeed();
	}

	@GameTest
	public void orchidsClimbAnyLog(GameTestHelper helper) {
		for (Block log : List.of(Blocks.JUNGLE_LOG, Blocks.OAK_LOG, Blocks.CRIMSON_STEM)) {
			helper.setBlock(GROUND, log);
			helper.placeAt(helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(ModPlants.VANILLA_BEANS), GROUND, Direction.NORTH);
			helper.assertValueEqual(helper.getBlockState(ORCHID), orchid(0), "planted on " + log);
			// Nothing holds it without the log.
			helper.setBlock(GROUND, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, ORCHID);
		}

		helper.setBlock(GROUND, Blocks.STONE);
		helper.placeAt(helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(ModPlants.VANILLA_BEANS), GROUND, Direction.NORTH);
		helper.assertBlockPresent(Blocks.AIR, ORCHID);
		helper.killAllEntities();
		helper.succeed();
	}

	@GameTest
	public void orchidsGrowAgainAfterPicking(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(ORCHID);
		Set<Integer> amounts = new HashSet<>();
		helper.setBlock(GROUND, Blocks.JUNGLE_LOG);

		for (int i = 0; i < 20; i++) {
			helper.killAllEntities();
			helper.setBlock(ORCHID, orchid(CocoaBlock.MAX_AGE));
			helper.useBlock(ORCHID, helper.makeMockPlayer(GameType.SURVIVAL));
			helper.assertValueEqual(helper.getBlockState(ORCHID), orchid(0), "picked orchid");
			List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM);
			helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(ModPlants.VANILLA_BEANS), "picking vanilla dropped " + dropped);
			amounts.add(dropped.getFirst().getItem().getCount());
		}

		helper.assertValueEqual(amounts, Set.of(1, 2), "beans picked");
		helper.killAllEntities();
		helper.useBlock(ORCHID, helper.makeMockPlayer(GameType.SURVIVAL));
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "a young orchid gave beans");
		int ticks = 0;

		while (level.getBlockState(pos).getValue(CocoaBlock.AGE) < CocoaBlock.MAX_AGE && ticks++ < 1000) {
			level.getBlockState(pos).randomTick(level, pos, level.getRandom());
		}

		helper.assertValueEqual(helper.getBlockState(ORCHID), orchid(CocoaBlock.MAX_AGE), "grown orchid");

		// Bone meal takes it one step further, and picks it once it is ripe.
		helper.setBlock(ORCHID, orchid(0));

		for (int age : new int[] {1, 2, 0}) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 2));
			helper.useBlock(ORCHID, player);
			helper.assertValueEqual(helper.getBlockState(ORCHID), orchid(age), "orchid after bone meal");
			helper.assertValueEqual(player.getMainHandItem().getCount(), age == 0 ? 2 : 1, "bone meal left");
		}

		assertDrops(helper, orchid(0), ModPlants.VANILLA_BEANS, 1, 1);
		assertDrops(helper, orchid(1), ModPlants.VANILLA_BEANS, 1, 1);
		assertDrops(helper, orchid(2), ModPlants.VANILLA_BEANS, 2, 3);
		helper.killAllEntities();
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void orchidsGrowOnSomeJungleTrees(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(ModWorldGen.VANILLA_ORCHIDS).value();
		BlockPos trunk = helper.absolutePos(new BlockPos(3, 60, 3));
		level.setBlockAndUpdate(trunk.below(), Blocks.GRASS_BLOCK.defaultBlockState());
		int tries = 2000;
		int grown = 0;
		Set<Integer> lengths = new HashSet<>();
		List<BlockPos> sides = Direction.Plane.HORIZONTAL.stream().map(trunk::relative).toList();

		for (Block log : List.of(Blocks.JUNGLE_LOG, Blocks.OAK_LOG)) {
			BlockPos.betweenClosed(trunk, trunk.above(5)).forEach(pos -> level.setBlockAndUpdate(pos, log.defaultBlockState()));

			for (int i = 0; i < tries; i++) {
				boolean placed = feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), trunk);
				List<BlockPos> climbed = sides.stream().filter(side -> level.getBlockState(side).is(ModPlants.VANILLA_ORCHID)).toList();
				helper.assertValueEqual(climbed.size(), placed ? 1 : 0, "sides of a tree with an orchid");

				for (BlockPos side : climbed) {
					helper.assertTrue(log == Blocks.JUNGLE_LOG, "an orchid grew on " + log);
					int length = 0;

					for (BlockPos pos = side; level.getBlockState(pos).is(ModPlants.VANILLA_ORCHID); pos = pos.above()) {
						helper.assertTrue(level.getBlockState(pos).canSurvive(level, pos), "an orchid hangs in the air");
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						length++;
					}

					lengths.add(length);
					grown++;
				}
			}
		}

		helper.assertValueEqual(lengths, Set.of(2, 3, 4), "lengths of orchids");
		int expected = tries / ModWorldGen.ORCHID_TREES;
		helper.assertTrue(grown > expected * 0.7 && grown < expected * 1.3, "orchids on " + grown + " of " + tries + " trees");
		BlockPos.betweenClosed(trunk.below(), trunk.above(5)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
		helper.succeed();
	}

	private static BlockState orchid(int age) {
		return ModPlants.VANILLA_ORCHID.defaultBlockState().setValue(CocoaBlock.FACING, Direction.SOUTH).setValue(CocoaBlock.AGE, age);
	}

	/** The soil with a clear space above, or for rice with one block of water between stones. */
	private static void prepare(GameTestHelper helper, Vegetable vegetable, Block soil) {
		helper.setBlock(PLANT.above(), Blocks.AIR);
		helper.setBlock(PLANT, Blocks.AIR);
		helper.setBlock(GROUND, soil);

		if (vegetable.growsInWater()) {
			Direction.Plane.HORIZONTAL.forEach(side -> helper.setBlock(PLANT.relative(side), Blocks.STONE));
			helper.setBlock(PLANT, Blocks.WATER);
		}
	}

	private static void plant(GameTestHelper helper, Vegetable vegetable) {
		helper.placeAt(helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(vegetable.seeds()), GROUND, Direction.UP);
	}

	private static BlockState nearLog(Fruit fruit, int age) {
		return fruit.leaves().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1).setValue(FruitLeavesBlock.AGE, age);
	}

	private static void assertAge(GameTestHelper helper, int age) {
		BlockState state = helper.getLevel().getBlockState(helper.absolutePos(PLANT));
		helper.assertTrue(state.getBlock() instanceof FruitLeavesBlock && state.getValue(FruitLeavesBlock.AGE) == age, "expected stage " + age + ", got " + state);
	}

	private static void assertUsed(GameTestHelper helper, TagKey<Biome> tag) {
		long biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().filter((Holder<Biome> biome) -> biome.is(tag)).count();
		helper.assertTrue(biomes > 0, "no biome has " + tag.location());
	}

	private static void assertCompostable(GameTestHelper helper, Item item) {
		helper.assertTrue(new ItemStack(item).has(DataComponents.COMPOSTABLE), item + " cannot be composted");
	}

	/** Checks that the amount stays within the limits and that both of them happen. */
	private static void assertDrops(GameTestHelper helper, BlockState state, Item item, int least, int most) {
		Set<Integer> amounts = new HashSet<>();

		for (int i = 0; i < TRIES; i++) {
			amounts.add(count(helper, state, ItemStack.EMPTY, item));
		}

		int low = amounts.stream().min(Integer::compare).orElseThrow();
		int high = amounts.stream().max(Integer::compare).orElseThrow();
		helper.assertTrue(low == least && high == most, state + " dropped " + low + " to " + high + " " + item + " instead of " + least + " to " + most);
	}

	private static int count(GameTestHelper helper, BlockState state, ItemStack tool, Item item) {
		return Block.getDrops(state, helper.getLevel(), helper.absolutePos(PLANT), null, null, tool).stream()
				.filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount)
				.sum();
	}
}
