package com.jehomestead.block;

import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.jehomestead.JEHomestead;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Icons of Christ, the Mother of God, angels and saints. Drops, models and names are all made from this list. */
public final class Icons {
	/** Breaks at once, like a painting, and its block entity drops the icons. */
	public static final Block SMALL = Registering.block("small_icons", SmallIconsBlock::new, properties().instabreak().dynamicShape().noLootTable());
	public static final List<Icon> ALL = List.of(
			icon("christ_pantocrator", "Christ Pantocrator", 10.5),
			icon("christ_of_sinai", "Christ of Sinai", 8),
			icon("holy_face", "the Holy Face", 14),
			icon("mother_of_god", "the Mother of God", 9),
			icon("archangel_michael", "Archangel Michael", 11),
			icon("john_the_baptist", "Saint John the Baptist", 12.5),
			icon("saint_george", "Saint George", 9.5),
			icon("saint_barbara", "Saint Barbara", 10),
			icon("saint_spyridon", "Saint Spyridon", 10),
			icon("saint_paisios", "Saint Paisios", 9),
			icon("saint_charbel", "Saint Charbel", 11.5),
			icon("patriarch_elias_hoayek", "Patriarch Elias Hoayek", 11),
			icon("glykophilousa", "the Glykophilousa", 10),
			icon("christ_the_teacher", "Christ the Teacher", 10));

	public static final BlockEntityType<SmallIconsBlockEntity> SMALL_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("small_icons"), FabricBlockEntityTypeBuilder.create(SmallIconsBlockEntity::new, SMALL).build());

	/**
	 * @param title who is on it, as it goes on after "Icon of"
	 * @param small of which four fit in a block
	 */
	public record Icon(String title, Block block, Item small) {
	}

	private Icons() {
	}

	/** @param width of the picture, without the frame, as in tools/icon_art.py */
	private static Icon icon(String name, String title, double width) {
		Block block = Registering.block("icon_of_" + name, properties -> new IconBlock(width + 1, properties), properties().strength(0.5F));
		Registering.item(block);
		return new Icon(title, block, Registering.item("small_icon_of_" + name, SMALL, SmallIconItem::new));
	}

	private static BlockBehaviour.Properties properties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOD)
				.instrument(NoteBlockInstrument.BASS)
				.sound(BlockSoundSets.WOOD)
				.noCollision()
				.noOcclusion()
				.ignitedByLava()
				.pushReaction(PushReaction.POPPED);
	}

	/** The icon that a small one is of, or null for other items. */
	static @Nullable Icon ofSmall(Item item) {
		return ALL.stream().filter(icon -> icon.small() == item).findFirst().orElse(null);
	}

	public static Stream<Block> blocks() {
		return ALL.stream().map(Icon::block);
	}

	public static void initialize() {
	}
}
