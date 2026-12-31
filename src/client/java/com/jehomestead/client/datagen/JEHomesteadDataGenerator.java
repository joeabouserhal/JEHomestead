package com.jehomestead.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;

public class JEHomesteadDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		pack.addProvider(ModRecipeProvider::new);
		pack.addProvider(ModItemTagProvider::new);
		pack.addProvider(ModBlockTagProvider::new);
		pack.addProvider(ModBiomeTagProvider::new);
		pack.addProvider(ModWorldGenProvider::new);
		pack.addProvider(ModBlockLootProvider::new);
		pack.addProvider(ModChestLootProvider::new);
		pack.addProvider(ModHarvestLootProvider::new);
		pack.addProvider(ModAdvancementProvider::new);
		pack.addProvider(ModAdvancementProvider.Rewards::new);
		pack.addProvider(ModTradeProvider::new);
		pack.addProvider(ModTradeProvider.Tags::new);
		pack.addProvider(ModModelProvider::new);
		pack.addProvider(ModEnglishProvider::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder registries) {
		ModWorldGenProvider.build(registries);
		ModTradeProvider.build(registries);
	}
}
