package com.jehomestead.picture;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Trim;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** Picture frames in every wood and every trim. Names, models and recipes are all made from these lists. */
public final class PictureFrames {
	public static final List<Style> WOODEN = Counters.ALL.stream()
			.map(counter -> style(counter.wood().name(), BuiltInRegistries.BLOCK.getKey(counter.strippedLog()).withPrefix("block/"))).toList();
	/** In the order of {@link Trim}. */
	public static final List<Style> METAL = Arrays.stream(Trim.values()).map(trim -> style(trim.id(), JEHomestead.id("block/picture_frame_" + trim.id()))).toList();
	public static final List<Style> ALL = Stream.of(WOODEN, METAL).flatMap(List::stream).toList();

	public static final DataComponentType<FrameContents> CONTENTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, JEHomestead.id("picture_frame"),
			DataComponentType.<FrameContents>builder().persistent(FrameContents.CODEC).networkSynchronized(FrameContents.STREAM_CODEC).build());

	/** For servers that don't want photos. Those that are there already stay. */
	public static final GameRule<Boolean> PHOTO_UPLOADS = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.PLAYER).buildAndRegister(JEHomestead.id("photo_uploads"));

	private static final ResourceKey<EntityType<?>> ENTITY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, JEHomestead.id("picture_frame"));
	/** Like vanilla's paintings. */
	public static final EntityType<PictureFrameEntity> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, ENTITY_KEY,
			EntityType.Builder.<PictureFrameEntity>of(PictureFrameEntity::new, MobCategory.MISC).noLootTable().sized(0.5F, 0.5F).clientTrackingRange(10).noUpdateInterval()
					.dontTrackDeltas().build(ENTITY_KEY));

	/**
	 * @param name    also how worlds save it
	 * @param texture what the frame is made of, with its grain from top to bottom
	 */
	public record Style(String name, Item item, Identifier texture) {
	}

	private PictureFrames() {
	}

	private static Style style(String name, Identifier texture) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, JEHomestead.id(name + "_picture_frame"));
		return new Style(name, Registry.register(BuiltInRegistries.ITEM, key, new PictureFrameItem(new Item.Properties().setId(key))), texture);
	}

	/** The first one for names that don't exist. */
	static Style byName(String name) {
		return ALL.stream().filter(style -> style.name().equals(name)).findFirst().orElse(ALL.getFirst());
	}

	static Style of(Item item) {
		return ALL.stream().filter(style -> style.item() == item).findFirst().orElse(ALL.getFirst());
	}

	public static void initialize() {
		ItemComponentTooltipProviderRegistry.addLast(CONTENTS);
		FramePackets.initialize();
		PhotoStore.initialize();
		PhotoCommand.initialize();
	}
}
