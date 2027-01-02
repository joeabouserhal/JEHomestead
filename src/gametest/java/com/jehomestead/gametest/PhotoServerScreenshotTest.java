package com.jehomestead.gametest;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;

import com.jehomestead.client.picture.PhotoChecks;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrameEntity;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.LevelResource;

/**
 * One player hangs up a photo and leaves, and another one comes who has never seen it. Only if the run folder has an
 * eula.txt that says yes, because accepting Minecraft's terms for servers is up to whoever runs this.
 */
public class PhotoServerScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try {
			if (!Files.readString(FabricLoader.getInstance().getGameDir().resolve("eula.txt")).contains("eula=true")) {
				return;
			}
		} catch (IOException e) {
			return;
		}

		Properties properties = new Properties();
		properties.setProperty("online-mode", "false");
		properties.setProperty("white-list", "false");

		try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties)) {
			String photo;
			UUID first;

			try (TestDedicatedServerConnection connection = server.connect()) {
				PhotoScreenshotTest.room(server);
				server.runCommand("gamemode survival @a");
				server.runCommand("item replace entity @p hotbar.0 with jehomestead:gold_picture_frame 2");
				server.runCommand("tp @p 0.5 -59 -1.5 180 0");
				context.waitTicks(60);
				context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(10);
				PictureFrameScreenshotTest.openFrame(context);
				PictureFrameScreenshotTest.size(context, FrameSize.WIDE);
				PhotoScreenshotTest.drop(context, PhotoScreenshotTest.save("lake.png", PhotoChecks.file(PhotoChecks.landscape(2000, 1500), "png")));
				DiningScreenshotTest.shoot(context, -400, -400, "server_screen");
				PictureFrameScreenshotTest.done(context);
				context.waitTicks(20);
				PhotoScreenshotTest.check(context, FrameSize.WIDE, false);
				photo = PhotoScreenshotTest.frame(context, PictureFrameEntity::getPhoto);
				first = context.computeOnClient(minecraft -> minecraft.player.getUUID());
			}

			PhotoScreenshotTest.forget();
			String name = rename(context, "SecondPlayer");

			try (TestDedicatedServerConnection connection = server.connect()) {
				server.runCommand("gamemode survival @a");
				server.runCommand("item replace entity @p hotbar.0 with jehomestead:white_picture_frame 2");
				server.runCommand("tp @p 0.5 -59 -1.5 180 0");
				context.waitTicks(60);
				UUID second = context.computeOnClient(minecraft -> minecraft.player.getUUID());
				Checks.check(!second.equals(first), "should be somebody else");
				Checks.check(PhotoScreenshotTest.frame(context, PictureFrameEntity::getPhoto).equals(photo) && first.equals(PhotoScreenshotTest.frame(context, PictureFrameEntity::whoUploadedPhoto)), "the frame should show the other player's photo");
				Checks.check(Files.exists(FabricLoader.getInstance().getGameDir().resolve("jehomestead/photos").resolve(photo)), "the photo should come from the server");
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(10);
				Checks.check(context.computeOnClient(minecraft -> minecraft.gui.screen() == null), "it is somebody else's frame");
				context.takeScreenshot("server_second_player");

				context.runOnClient(minecraft -> minecraft.getPlayerSocialManager().hidePlayer(first));
				context.waitTicks(130);
				context.takeScreenshot("server_hidden");
				context.runOnClient(minecraft -> minecraft.getPlayerSocialManager().showPlayer(first));
				context.waitTicks(130);

				server.runCommand("gamerule jehomestead:photo_uploads false");
				server.runCommand("tp @p 2.5 -59 -1.5 180 0");
				context.waitTicks(10);
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(10);
				PictureFrameScreenshotTest.openFrame(context);
				PhotoScreenshotTest.drop(context, PhotoScreenshotTest.save("lake.png", PhotoChecks.file(PhotoChecks.landscape(2000, 1500), "png")));
				DiningScreenshotTest.shoot(context, -400, -400, "server_turned_off");
				context.getInput().pressKey(options -> options.keyInventory);
				context.waitForScreen(null);

				server.runCommand("jehomestead photos remove " + name);
				context.waitTicks(20);
				Checks.check(PhotoScreenshotTest.frame(context, PictureFrameEntity::getPhoto).isEmpty(), "the photo should be removed");
				Checks.check(!server.computeOnServer(minecraft -> Files.exists(minecraft.getWorldPath(new LevelResource("jehomestead/photos")).resolve(photo))), "the file should be gone");
				context.takeScreenshot("server_removed");
			} finally {
				rename(context, name);
			}
		}
	}

	/** @return the name before */
	private static String rename(ClientGameTestContext context, String name) {
		return context.computeOnClient(minecraft -> {
			String before = minecraft.getUser().getName();

			try {
				Field user = Minecraft.class.getDeclaredField("user");
				user.setAccessible(true);
				user.set(minecraft, new User(name, UUIDUtil.createOfflinePlayerUUID(name), "", Optional.empty(), Optional.empty()));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}

			return before;
		});
	}
}
