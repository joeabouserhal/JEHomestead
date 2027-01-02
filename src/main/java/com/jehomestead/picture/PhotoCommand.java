package com.jehomestead.picture;

import com.jehomestead.JEHomestead;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;

/** {@code /jehomestead photos remove <player>}, also for players who are not there. */
final class PhotoCommand {
	private static final SimpleCommandExceptionType NONE = new SimpleCommandExceptionType(Component.translatable("commands.jehomestead.photos.none"));

	private PhotoCommand() {
	}

	static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> dispatcher.register(Commands.literal(JEHomestead.MOD_ID)
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("photos").then(Commands.literal("remove").then(Commands.argument("player", GameProfileArgument.gameProfile())
						.executes(command -> remove(command.getSource(), GameProfileArgument.getGameProfiles(command, "player"))))))));
	}

	private static int remove(CommandSourceStack source, Iterable<NameAndId> players) throws CommandSyntaxException {
		int count = 0;

		for (NameAndId player : players) {
			int removed = PhotoStore.of(source.getServer()).removeAllOf(player.id());
			count += removed;

			if (removed > 0) {
				source.sendSuccess(() -> Component.translatable("commands.jehomestead.photos.removed", removed, player.name()), true);
			}
		}

		if (count == 0) {
			throw NONE.create();
		}

		return count;
	}
}
