package com.jeconfections.gametest;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Pictures of the trading screens, with every trade of this mod in one villager. */
final class TradeScreenshots {
	private TradeScreenshots() {
	}

	static void take(ClientGameTestContext context, TestSingleplayerContext world) {
		for (ResourceKey<VillagerProfession> profession : List.of(VillagerProfession.FARMER, VillagerProfession.BUTCHER)) {
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = player.level();
				Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
				villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), profession).withLevel(5));
				villager.setPos(player.position().add(0, 0, 2));
				villager.setNoAi(true);
				MerchantOffers offers = new MerchantOffers();

				for (int villagerLevel = 1; villagerLevel <= 5; villagerLevel++) {
					for (int i = 0; i < 100; i++) {
						for (MerchantOffer offer : VillageGameTests.offers(level, profession, villagerLevel)) {
							boolean ours = VillageGameTests.isOurs(offer.getBaseCostA().getItem()) || VillageGameTests.isOurs(offer.getResult().getItem());

							if (ours && offers.stream().noneMatch(other -> other.getBaseCostA().getItem() == offer.getBaseCostA().getItem()
									&& other.getBaseCostA().getCount() == offer.getBaseCostA().getCount() && other.getResult().getCount() == offer.getResult().getCount())) {
								offers.add(offer);
							}
						}
					}
				}

				villager.setOffers(offers);
				level.addFreshEntity(villager);
				villager.setTradingPlayer(player);
				villager.openTradingScreen(player, villager.getDisplayName(), 5);
			});
			context.waitForScreen(MerchantScreen.class);
			context.waitTicks(3);
			context.takeScreenshot("trades_" + profession.identifier().getPath());
			context.setScreen(() -> null);
			context.waitTicks(3);
			world.getServer().runCommand("tp @e[type=villager] 0 -200 0");
			world.getServer().runCommand("kill @e[type=villager]");
		}
	}
}
