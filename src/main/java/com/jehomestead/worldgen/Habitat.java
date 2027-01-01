package com.jehomestead.worldgen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.jehomestead.JEHomestead;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Lets plants grow in the biomes of other mods, as in the vanilla biome that is most like each. */
public final class Habitat {
	/** The more exact kinds come first: a birch forest is a forest too. */
	private static final Map<TagKey<Biome>, ResourceKey<Biome>> LIKE = new LinkedHashMap<>();
	/** Nothing grows in vanilla's snow either. */
	private static final List<TagKey<Biome>> BARREN = List.of(ConventionalBiomeTags.IS_SNOWY, ConventionalBiomeTags.IS_ICY, ConventionalBiomeTags.IS_UNDERGROUND,
			ConventionalBiomeTags.IS_NETHER, ConventionalBiomeTags.IS_END);

	static {
		LIKE.put(ConventionalBiomeTags.IS_RIVER, Biomes.RIVER);
		LIKE.put(ConventionalBiomeTags.IS_SWAMP, Biomes.SWAMP);
		LIKE.put(ConventionalBiomeTags.IS_JUNGLE, Biomes.JUNGLE);
		LIKE.put(ConventionalBiomeTags.IS_SAVANNA, Biomes.SAVANNA);
		LIKE.put(ConventionalBiomeTags.IS_FLOWER_FOREST, Biomes.FLOWER_FOREST);
		LIKE.put(ConventionalBiomeTags.IS_BIRCH_FOREST, Biomes.BIRCH_FOREST);
		LIKE.put(ConventionalBiomeTags.IS_DARK_FOREST, Biomes.DARK_FOREST);
		LIKE.put(ConventionalBiomeTags.IS_TAIGA, Biomes.TAIGA);
		LIKE.put(ConventionalBiomeTags.IS_FOREST, Biomes.FOREST);
		LIKE.put(ConventionalBiomeTags.IS_PLAINS, Biomes.PLAINS);
	}

	private Habitat() {
	}

	/**
	 * The biome whose tags say what grows here. This is the biome itself if it is one of vanilla's, or if a data pack
	 * put it in any tag of this mod, such as {@code jehomestead:grows_tomato_common}.
	 */
	public static Holder<Biome> of(Holder<Biome> biome, RegistryAccess registries) {
		boolean vanilla = biome.unwrapKey().filter(key -> key.identifier().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)).isPresent();

		if (vanilla || BARREN.stream().anyMatch(biome::is) || biome.tags().anyMatch(tag -> tag.location().getNamespace().equals(JEHomestead.MOD_ID))) {
			return biome;
		}

		return LIKE.entrySet().stream().filter(like -> biome.is(like.getKey())).findFirst()
				.<Holder<Biome>>flatMap(like -> registries.lookupOrThrow(Registries.BIOME).get(like.getValue())).orElse(biome);
	}
}
