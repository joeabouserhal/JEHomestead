package com.jehomestead.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.plant.ModPlants;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * The tags that mods share, so that a tomato is a tomato no matter where it comes from. The names are those that
 * other food mods use. Without other mods, each holds only the one item, so they change nothing.
 */
public final class SharedTags {
	private static final Map<Item, TagKey<Item>> OURS = new LinkedHashMap<>();
	private static final Map<Item, TagKey<Item>> VANILLA = new LinkedHashMap<>();
	/** For recipes that take a vegetable whole or cut. */
	public static final TagKey<Item> TOMATOES = TagKey.create(Registries.ITEM, JEHomestead.id("tomatoes"));
	public static final TagKey<Item> ONIONS = TagKey.create(Registries.ITEM, JEHomestead.id("onions"));
	public static final TagKey<Item> CUCUMBERS = TagKey.create(Registries.ITEM, JEHomestead.id("cucumbers"));
	/** Fruit of other mods that goes into smoothies. */
	public static final List<TagKey<Item>> OTHER_FRUIT = Stream.of("apricot", "blackberry", "blueberry", "coconut", "dragonfruit", "grape", "grapefruit", "kiwi", "lime",
			"mango", "peach", "persimmon", "pineapple", "raspberry", "strawberry").map(fruit -> common("crops/" + fruit)).toList();

	static {
		OURS.put(ModItems.TOMATO, common("crops/tomato"));
		OURS.put(ModItems.LETTUCE, common("crops/lettuce"));
		OURS.put(ModItems.ONION, common("crops/onion"));
		OURS.put(ModItems.CORN, common("crops/corn"));
		OURS.put(ModItems.BELL_PEPPER, common("crops/bell_pepper"));
		OURS.put(ModItems.CUCUMBER, common("crops/cucumber"));
		OURS.put(ModItems.CHICKPEAS, common("crops/chickpea"));
		OURS.put(ModItems.PARSLEY, common("crops/parsley"));
		OURS.put(ModItems.EGGPLANT, common("crops/eggplant"));
		OURS.put(ModItems.RICE, common("crops/rice"));
		OURS.put(ModPlants.VANILLA_BEANS, common("crops/vanilla"));
		OURS.put(ModItems.PEAR, common("crops/pear"));
		OURS.put(ModItems.CHERRIES, common("crops/cherry"));
		OURS.put(ModItems.PLUM, common("crops/plum"));
		OURS.put(ModItems.ORANGE, common("crops/orange"));
		OURS.put(ModItems.LEMON, common("crops/lemon"));
		OURS.put(ModItems.BANANA, common("crops/banana"));
		OURS.put(ModItems.FLOUR, common("flour"));
		OURS.put(ModItems.BUTTER, common("butters"));
		OURS.put(ModItems.CHEESE, common("cheeses"));
		OURS.put(ModItems.COOKED_RICE, common("foods/cooked_rice"));
		OURS.put(ModItems.FRIED_EGG, common("foods/cooked_egg"));
		OURS.put(ModItems.RAW_BACON, common("foods/raw_bacon"));
		OURS.put(ModItems.BACON, common("foods/cooked_bacon"));

		VANILLA.put(Items.CARROT, common("crops/carrot"));
		VANILLA.put(Items.POTATO, common("crops/potato"));
		VANILLA.put(Items.BEETROOT, common("crops/beetroot"));
		VANILLA.put(Items.WHEAT, common("crops/wheat"));
		VANILLA.put(Items.COCOA_BEANS, common("crops/cocoa_bean"));
		VANILLA.put(Items.PUMPKIN, common("crops/pumpkin"));
		VANILLA.put(Items.NETHER_WART, common("crops/nether_wart"));
		VANILLA.put(Items.WHEAT_SEEDS, common("seeds/wheat"));
		VANILLA.put(Items.PUMPKIN_SEEDS, common("seeds/pumpkin"));
		VANILLA.put(Items.MILK_BUCKET, common("buckets/milk"));
		VANILLA.put(Items.HONEY_BOTTLE, common("drinks/honey"));
		VANILLA.put(Items.STICK, common("rods/wooden"));
		VANILLA.put(Items.STRING, common("strings"));
		VANILLA.put(Items.BRICK, common("bricks/normal"));
		VANILLA.put(Items.GLASS, common("glass_blocks/colorless"));
		VANILLA.put(Items.OBSIDIAN, common("obsidians/normal"));
		VANILLA.put(Items.IRON_INGOT, common("ingots/iron"));
		VANILLA.put(Items.COPPER_INGOT, common("ingots/copper"));
		VANILLA.put(Items.GOLD_INGOT, common("ingots/gold"));
		VANILLA.put(Items.NETHERITE_INGOT, common("ingots/netherite"));
		VANILLA.put(Items.GOLD_NUGGET, common("nuggets/gold"));
		VANILLA.put(Items.DIAMOND, common("gems/diamond"));
		VANILLA.put(Items.REDSTONE, common("dusts/redstone"));
	}

	private SharedTags() {
	}

	/** Items of this mod, and the tag for each. */
	public static Map<Item, TagKey<Item>> ours() {
		return OURS;
	}

	/** Vanilla's items, whose tags Fabric fills. */
	public static Map<Item, TagKey<Item>> vanilla() {
		return VANILLA;
	}

	/** The tag for the same thing from any mod, or null if only this very item will do. */
	public static @Nullable TagKey<Item> of(ItemLike item) {
		return OURS.getOrDefault(item.asItem(), VANILLA.get(item.asItem()));
	}

	/** The item that a tag stands for, or null for other tags. */
	public static @Nullable Item item(TagKey<Item> tag) {
		return Stream.of(OURS, VANILLA).flatMap(map -> map.entrySet().stream()).filter(entry -> entry.getValue().equals(tag)).findFirst().map(Map.Entry::getKey).orElse(null);
	}

	/** Whether another mod adds this. Where any item of a tag will do, such items come last. */
	public static boolean isForeign(Holder<Item> item) {
		return item.unwrapKey().map(key -> key.identifier().getNamespace()).filter(namespace -> namespace.equals(Identifier.DEFAULT_NAMESPACE) || namespace.equals(JEHomestead.MOD_ID)).isEmpty();
	}

	public static TagKey<Item> common(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}
}
