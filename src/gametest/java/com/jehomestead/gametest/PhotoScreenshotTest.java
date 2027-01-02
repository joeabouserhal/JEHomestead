package com.jehomestead.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import com.jehomestead.client.picture.PhotoChecks;
import com.jehomestead.client.picture.PictureFrameScreen;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PhotoFile;
import com.jehomestead.picture.PhotoStore;
import com.jehomestead.picture.PictureFrameEntity;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;

/** Photos from a file to the wall, and back after a new start. */
public class PhotoScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try {
			PhotoChecks.run();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}

		forget();

		TestWorldSave save;
		String photo;

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			room(server);
			photos(context, server);
			gallery(context, world);
			photo = largest(context, server);
			save = world.getWorldSave();
		}

		afterNewStart(context, save, photo);
	}

	private static void room(TestServerContext server) {
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("time set noon");
		server.runCommand("fill -9 -60 -4 9 -60 6 minecraft:spruce_planks");
		server.runCommand("fill -9 -59 -4 9 -52 -4 minecraft:white_terracotta");
	}

	/** So that the photos come from the server, as for somebody who sees them for the first time. */
	private static void forget() {
		for (String name : List.of("photos", "originals")) {
			try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("jehomestead").resolve(name))) {
				for (Path file : files.toList()) {
					Files.delete(file);
				}
			} catch (IOException e) {
				// There is nothing yet.
			}
		}
	}

	/** The largest photo that there can be. It comes from the world's folder again after a new start, and from there to the player. */
	private static String largest(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode survival @p");
		server.runCommand("tp @p 0.5 -59 -1.5 180 0");
		context.getInput().pressKey(options -> options.keyHotbarSlots[2]);
		context.waitTicks(40);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		PictureFrameScreenshotTest.openFrame(context);
		PictureFrameScreenshotTest.size(context, FrameSize.LARGE_SQUARE);
		drop(context, save("noise.png", PhotoChecks.file(PhotoChecks.noise(1400), "png")));
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_largest");
		PictureFrameScreenshotTest.done(context);
		context.waitTicks(20);
		check(context, FrameSize.LARGE_SQUARE, false);
		return frame(context, PictureFrameEntity::getPhoto);
	}

	private static void afterNewStart(ClientGameTestContext context, TestWorldSave save, String photo) {
		forget();

		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(60);
			Checks.check(frame(context, PictureFrameEntity::getPhoto).equals(photo), "the frame should still have its photo");
			Checks.check(Files.exists(FabricLoader.getInstance().getGameDir().resolve("jehomestead/photos").resolve(photo)), "the photo should come from the world");
			context.takeScreenshot("photo_after_new_start");
		}
	}

	/** A photo that is dropped onto the game, in all kinds of frames. */
	private static void photos(ClientGameTestContext context, TestServerContext server) {
		Path phone = save("holiday ä.jpg", PhotoChecks.file(PhotoChecks.landscape(4032, 3024), "jpg"));
		server.runCommand("gamemode survival @p");
		server.runCommand("item replace entity @p hotbar.0 with jehomestead:oak_picture_frame 8");
		server.runCommand("item replace entity @p hotbar.1 with jehomestead:black_picture_frame 8");
		server.runCommand("item replace entity @p hotbar.2 with jehomestead:gold_picture_frame 8");
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		server.runCommand("tp @p -5.5 -59 -1.5 180 0");
		context.waitTicks(40);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
		PictureFrameScreenshotTest.openFrame(context);
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_empty");
		drop(context, save("broken.jpg", new byte[] {1, 2, 3, 4, 5}));
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_unreadable");
		drop(context, phone);
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_small");
		PictureFrameScreenshotTest.size(context, FrameSize.WIDE);
		context.waitTicks(20);
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_wide");
		PictureFrameScreenshotTest.done(context);
		context.waitTicks(20);
		context.takeScreenshot("photo_hung");
		check(context, FrameSize.WIDE, false);

		// The same picture is still there. This time with pixels, closer and further to the left.
		PictureFrameScreenshotTest.openFrame(context);
		context.waitTicks(20);
		PictureFrameScreenshotTest.at(context, PictureFrameScreen.PICTURE_X + 56, PictureFrameScreen.TOP + 56);
		context.waitTicks(4);
		context.getInput().scroll(4);
		context.waitTicks(4);
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		PictureFrameScreenshotTest.at(context, PictureFrameScreen.PICTURE_X + 26, PictureFrameScreen.TOP + 66);
		context.waitTicks(4);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		slide(context, 5);
		context.waitTicks(20);
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_pixels");
		PictureFrameScreenshotTest.done(context);
		context.waitTicks(20);
		context.takeScreenshot("photo_pixels_hung");
		check(context, FrameSize.WIDE, true);
		String before = frame(context, PictureFrameEntity::getPhoto);
		PictureFrameScreenshotTest.openFrame(context);
		context.waitTicks(20);
		PictureFrameScreenshotTest.done(context);
		Checks.check(frame(context, PictureFrameEntity::getPhoto).equals(before), "nothing was changed");
		PictureFrameScreenshotTest.openFrame(context);
		context.waitTicks(20);
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_again");
		PictureFrameScreenshotTest.at(context, 40, PictureFrameScreen.DONE_Y + 10);
		PictureFrameScreenshotTest.click(context);
		DiningScreenshotTest.shoot(context, -400, -400, "photo_screen_removed");
		PictureFrameScreenshotTest.done(context);
		context.waitTicks(10);
		Checks.check(frame(context, PictureFrameEntity::getPhoto).isEmpty(), "the photo should be gone");
		server.runCommand("kill @e[type=jehomestead:picture_frame]");
	}

	/** All sizes next to each other, with the same photos that the editor makes. */
	private static void gallery(ClientGameTestContext context, TestSingleplayerContext world) {
		TestServerContext server = world.getServer();
		server.runCommand("gamemode spectator @p");
		context.getInput().pressKey(options -> options.keyToggleGui);
		String[] styles = {"oak", "spruce", "gold", "black", "cherry", "copper", "white", "warped", "dark_oak"};
		int[][] places = {{-8, -58}, {-7, -58}, {-3, -57}, {-8, -55}, {0, -58}, {0, -55}, {3, -58}, {4, -57}, {7, -57}};

		for (int i = 0; i < 9; i++) {
			FrameSize size = FrameSize.values()[i];
			PictureFrameScreenshotTest.summon(server, PictureFrameScreenshotTest.style(styles[i]), size, places[i][0], places[i][1], -3, 0, false, photo(server, size, i % 3 == 1 ? 16 : 0));
		}

		server.runCommand("setblock -3 -59 -3 minecraft:torch");
		PlateScreenshotTest.view(context, world, "0 -57.5 6 180 0", "photos_sizes");
		PlateScreenshotTest.view(context, world, "0 -56.5 30 180 0", "photos_far");
		server.runCommand("time set midnight");
		PlateScreenshotTest.view(context, world, "0 -57.5 6 180 0", "photos_night");
		server.runCommand("time set noon");
		PictureFrameScreenshotTest.clear(server);
		int[] steps = {0, 64, 48, 32, 24, 16, 12, 8};

		for (int i = 0; i < 8; i++) {
			PictureFrameScreenshotTest.summon(server, PictureFrameScreenshotTest.style("dark_oak"), FrameSize.SQUARE, i % 4 * 2 - 4, i < 4 ? -56 : -58, -3, 0, false, photo(server, FrameSize.SQUARE, steps[i]));
		}

		PlateScreenshotTest.view(context, world, "0 -57.6 2.2 180 0", "photos_pixels");
		PictureFrameScreenshotTest.clear(server);
		server.runCommand("setblock 0 -59 -2 jehomestead:spruce_counter[facing=south,top=polished_diorite]");
		server.runCommand("setblock 1 -59 -2 jehomestead:spruce_counter[facing=south,top=polished_diorite]");
		PictureFrameScreenshotTest.summon(server, PictureFrameScreenshotTest.style("gold"), FrameSize.SMALL_SQUARE, 0, -58, -2, 0, true, photo(server, FrameSize.SMALL_SQUARE, 0));
		PictureFrameScreenshotTest.summon(server, PictureFrameScreenshotTest.style("oak"), FrameSize.SMALL_SQUARE, 1, -58, -2, 0, true, photo(server, FrameSize.SMALL_SQUARE, 16));
		// In a frame of another shape than it was made for.
		PictureFrameScreenshotTest.summon(server, PictureFrameScreenshotTest.style("black"), FrameSize.SMALL_WIDE, 3, -58, -3, 0, false, photo(server, FrameSize.SMALL_SQUARE, 0));
		// One that the server doesn't have.
		PictureFrameScreenshotTest.summon(server, PictureFrameScreenshotTest.style("white"), FrameSize.SMALL_SQUARE, -2, -58, -3, 0, false, PhotoFile.nameOf(new byte[] {1}, false));
		PlateScreenshotTest.view(context, world, "1.2 -58.9 0.2 180 14", "photos_standing");
		server.runCommand("fill 0 -59 -2 1 -59 -2 air");
		PictureFrameScreenshotTest.clear(server);
		context.getInput().pressKey(options -> options.keyToggleGui);
	}

	private static String photo(TestServerContext server, FrameSize size, int pixels) {
		byte[] bytes = PhotoChecks.photo(size, pixels);
		return server.computeOnServer(minecraft -> PhotoStore.of(minecraft).save(bytes, pixels != 0));
	}

	private static Path save(String name, byte[] bytes) {
		try {
			return Files.write(Files.createDirectories(FabricLoader.getInstance().getGameDir().resolve("test photos")).resolve(name), bytes);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void drop(ClientGameTestContext context, Path file) {
		context.runOnClient(minecraft -> minecraft.gui.screen().onFilesDrop(List.of(file)));
		context.waitTicks(40);
	}

	private static void slide(ClientGameTestContext context, int step) {
		PictureFrameScreenshotTest.at(context, PictureFrameScreen.LEFT + 4 + (PictureFrameScreen.WIDTH - 2 * PictureFrameScreen.LEFT - 8) * step / 7.0, PictureFrameScreen.SLIDER_Y + 10);
		PictureFrameScreenshotTest.click(context);
	}

	private static <T> T frame(ClientGameTestContext context, Function<PictureFrameEntity, T> what) {
		return context.computeOnClient(minecraft -> what.apply(minecraft.level.getEntitiesOfClass(PictureFrameEntity.class, minecraft.player.getBoundingBox().inflate(6)).getFirst()));
	}

	private static void check(ClientGameTestContext context, FrameSize size, boolean pixels) {
		String photo = frame(context, PictureFrameEntity::getPhoto);
		Checks.check(frame(context, PictureFrameEntity::getSize) == size && photo.endsWith(pixels ? ".png" : ".jpg"), "the frame has " + photo);
	}
}
