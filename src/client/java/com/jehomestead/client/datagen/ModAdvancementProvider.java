package com.jehomestead.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Chests;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.Dining;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableSubProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.LocationPredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.triggers.ConsumeItemTrigger;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.advancements.triggers.RecipeCraftedTrigger;
import net.minecraft.advancements.triggers.StartRidingTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/** A few goals that show what there is to do. The first one gives the guidebook. */
public class ModAdvancementProvider extends FabricAdvancementProvider {
	private static final List<Item> CAKES = List.of(Items.CAKE, ModItems.CHOCOLATE_CAKE, ModItems.CARROT_CAKE, ModItems.ORANGE_CAKE, ModItems.BERRY_CHEESECAKE);
	/** Everything else from the oven. A test compares them with the recipes. */
	private static final List<Item> BAKED = List.of(Items.BREAD, ModItems.BAGUETTE, ModItems.BURGER_BUN, ModItems.PRETZEL, ModItems.CHEESE_ROLL,
			ModItems.BANANA_BREAD, ModItems.CORNBREAD, ModItems.PIZZA, ModItems.PITA_BREAD, ModItems.KAAK, ModItems.MANOUSHE_JEBNEH, ModItems.LAHM_BI_AJIN,
			ModItems.SAMBOUSEK, ModItems.RAKAKAT, Items.COOKIE, ModItems.JAM_COOKIE, ModItems.CROISSANT, ModItems.HONEY_BUN,
			ModItems.DOUGHNUT, ModItems.CHOCOLATE_DOUGHNUT, ModItems.GLOW_BERRY_MUFFIN, ModItems.CHERRY_CUPCAKE, ModItems.BROWNIE, ModItems.ECLAIR,
			ModItems.KNAFEH, ModItems.BAKLAWA, ModItems.MAAMOUL, ModItems.AWAMAT,
			ModItems.APPLE_PIE, ModItems.CHERRY_PIE, ModItems.PLUM_PIE, ModItems.BANANA_CREAM_PIE, Items.PUMPKIN_PIE, ModItems.RABBIT_POT_PIE, ModItems.CHORUS_TART);
	private static final ResourceKey<LootTable> GUIDEBOOK = ResourceKey.create(Registries.LOOT_TABLE, JEHomestead.id("advancements/guidebook"));

	public ModAdvancementProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> output) {
		var items = registries.lookupOrThrow(Registries.ITEM);
		var blocks = registries.lookupOrThrow(Registries.BLOCK);
		ItemLike[] vegetables = ModPlants.VEGETABLES.stream().flatMap(vegetable -> Stream.of(vegetable.food(), vegetable.seeds())).toArray(ItemLike[]::new);
		ItemLike[] drinks = ModItems.ALL.stream().filter(ModAdvancementProvider::isDrink).toArray(ItemLike[]::new);
		Vegetable rice = ModPlants.VEGETABLES.stream().filter(Vegetable::growsInWater).findFirst().orElseThrow();

		AdvancementHolder root = save(output, "root", Advancement.Builder.advancement()
				.rootDisplay(ModItems.GUIDEBOOK, title("root"), description("root"), Identifier.withDefaultNamespace("block/spruce_planks"),
						AdvancementType.TASK, true, true, false)
				.rewards(AdvancementRewards.Builder.loot(reference(registries, GUIDEBOOK)))
				.addCriterion("vegetable", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(items, vegetables))));

		AdvancementHolder cut = save(output, "cut_food", goal(root, "cut_food", ModItems.KNIFE, AdvancementType.TASK)
				.addCriterion("cut", ItemUsedOnLocationTrigger.TriggerInstance.itemUsedOnBlock(
						LocationPredicate.Builder.location().setBlock(BlockPredicate.Builder.block().of(blocks, ModBlocks.CUTTING_BOARD)),
						ItemPredicate.Builder.item().of(items, CuttingBoardBlock.KNIVES))));

		// The "food" of an empty plate has no count.
		CompoundTag food = new CompoundTag();
		food.putInt("count", 1);
		CompoundTag served = new CompoundTag();
		served.put("food", food);
		AdvancementHolder serve = save(output, "serve_food", goal(cut, "serve_food", ModBlocks.PLATE.asItem(), AdvancementType.TASK)
				.addCriterion("served", ItemUsedOnLocationTrigger.TriggerInstance.itemUsedOnBlock(
						LocationPredicate.Builder.location().setBlock(BlockPredicate.Builder.block().of(blocks, Tableware.blocks().toArray(Block[]::new)).hasNbt(served)),
						ItemPredicate.Builder.item())));
		save(output, "full_breakfast", goal(serve, "full_breakfast", ModItems.FULL_BREAKFAST, AdvancementType.GOAL)
				.addCriterion("crafted", crafted(registries, ModItems.FULL_BREAKFAST)));

		AdvancementHolder plantRice = save(output, "plant_rice", goal(root, "plant_rice", ModItems.RICE, AdvancementType.TASK)
				.addCriterion("planted", ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(blocks, rice.crop())));
		Advancement.Builder sushi = goal(plantRice, "sushi", ModItems.SALMON_NIGIRI, AdvancementType.TASK)
				.requirements(AdvancementRequirements.Strategy.OR);
		List.of(ModItems.SALMON_ROLL, ModItems.GARDEN_ROLL, ModItems.KELP_ROLL, ModItems.SALMON_NIGIRI)
				.forEach(item -> sushi.addCriterion(name(item), crafted(registries, item)));
		save(output, "sushi", sushi);

		AdvancementHolder blend = save(output, "blend_drink", goal(root, "blend_drink", ModItems.ORANGE_JUICE, AdvancementType.TASK)
				.addCriterion("drink", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(items, drinks))));
		Advancement.Builder fruits = goal(blend, "all_fruits", ModItems.ORANGE, AdvancementType.GOAL);
		ModPlants.FRUITS.forEach(fruit -> fruits.addCriterion(fruit.name(), ConsumeItemTrigger.TriggerInstance.usedItem(items, fruit.food())));
		save(output, "all_fruits", fruits);

		AdvancementHolder bake = save(output, "bake", goal(root, "bake", ModItems.CROISSANT, AdvancementType.TASK)
				.addCriterion("baked", baked(registries, Stream.concat(CAKES.stream(), BAKED.stream()))));
		Advancement.Builder cakes = goal(bake, "all_cakes", ModItems.CHOCOLATE_CAKE, AdvancementType.GOAL);
		CAKES.forEach(cake -> cakes.addCriterion(name(cake), baked(registries, Stream.of(cake))));
		save(output, "all_cakes", cakes);

		AdvancementHolder sit = save(output, "sit_down", goal(root, "sit_down", Dining.ALL.getFirst().chair().asItem(), AdvancementType.TASK)
				.addCriterion("sat", StartRidingTrigger.TriggerInstance.playerStartsRiding(EntityPredicate.Builder.entity()
						.vehicle(EntityPredicate.Builder.entity().of(registries.lookupOrThrow(Registries.ENTITY_TYPE), ModBlocks.SEAT)))));
		ItemLike[] windows = Windows.ALL.stream().map(Windows.Window::block).toArray(ItemLike[]::new);
		save(output, "cut_window", goal(sit, "cut_window", Windows.of(WindowDesign.ROSE).getFirst().block().asItem(), AdvancementType.TASK)
				.addCriterion("window", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(items, windows))));
		// An upgrade that is refused doesn't count as used.
		save(output, "upgrade_storage", goal(sit, "upgrade_storage", Chests.ALL.getFirst().upgrade(), AdvancementType.TASK)
				.addCriterion("upgraded", ItemUsedOnLocationTrigger.TriggerInstance.itemUsedOnBlock(LocationPredicate.Builder.location(),
						ItemPredicate.Builder.item().of(items, Chests.ALL.stream().map(Chests.Chest::upgrade).toArray(ItemLike[]::new)))));
	}

	private static boolean isDrink(Item item) {
		return name(item).endsWith("_juice") || name(item).endsWith("_smoothie");
	}

	private static String name(Item item) {
		return item.builtInRegistryHolder().key().identifier().getPath();
	}

	private static Advancement.Builder goal(AdvancementHolder parent, String name, Item icon, AdvancementType type) {
		return Advancement.Builder.advancement().parent(parent).display(icon, title(name), description(name), type, true, true, false);
	}

	private static AdvancementHolder save(Consumer<AdvancementHolder> output, String name, Advancement.Builder advancement) {
		AdvancementHolder holder = advancement.build(JEHomestead.id(name));
		output.accept(holder);
		return holder;
	}

	/** Made by the player, so food from chests and villagers does not count. */
	private static Criterion<RecipeCraftedTrigger.TriggerInstance> crafted(HolderLookup.Provider registries, Item item) {
		return RecipeCraftedTrigger.TriggerInstance.craftedItem(HolderSet.direct(recipe(registries, name(item))));
	}

	/** Taken out of an oven by the player. Any one of these counts. */
	private static Criterion<RecipeCraftedTrigger.TriggerInstance> baked(HolderLookup.Provider registries, Stream<Item> goods) {
		return RecipeCraftedTrigger.TriggerInstance.craftedItem(HolderSet.direct(goods.map(good -> recipe(registries, name(good) + "_from_baking")).toList()));
	}

	private static Holder<Recipe<?>> recipe(HolderLookup.Provider registries, String name) {
		return reference(registries, ResourceKey.create(Registries.RECIPE, JEHomestead.id(name)));
	}

	/** Recipes and loot tables are made at the same time as this, so they can only be named here. */
	private static <T> Holder<T> reference(HolderLookup.Provider registries, ResourceKey<T> key) {
		HolderLookup.RegistryLookup<T> owner = registries.lookupOrThrow(key.registryKey());

		// Data generation wraps its registries, but only accepts names that belong to the registry inside.
		while (owner instanceof HolderLookup.RegistryLookup.Delegate<T> wrapper) {
			owner = wrapper.parent();
		}

		return Holder.Reference.createStandAlone(owner, key);
	}

	private static Component title(String name) {
		return Component.translatable("advancements.jehomestead." + name + ".title");
	}

	private static Component description(String name) {
		return Component.translatable("advancements.jehomestead." + name + ".description");
	}

	@Override
	public String getName() {
		return "JEHomestead advancements";
	}

	/** What the first goal gives. */
	public static class Rewards extends SimpleFabricLootTableSubProvider {
		public Rewards(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries, LootContextParamSets.ADVANCEMENT_REWARD);
		}

		@Override
		public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> tables) {
			tables.accept(GUIDEBOOK, LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.GUIDEBOOK))));
		}
	}
}
