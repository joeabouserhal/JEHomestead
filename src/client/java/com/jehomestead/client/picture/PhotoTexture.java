package com.jehomestead.client.picture;

import java.awt.image.BufferedImage;
import java.io.IOException;

import com.jehomestead.picture.PhotoFile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/** A photo that is ready to be drawn. Sharp ones are smooth up close, and those with visible pixels have hard edges. */
record PhotoTexture(Identifier id, int width, int height, TextureResources resources) {
	private static final int LEVELS = 5;
	/** What a texture is for: to be filled, and to be drawn. */
	private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING;

	/** The pictures for it, from the largest to the smallest. They are for looking at it from afar. */
	record Image(NativeImage[] levels, boolean smooth) {
		/** Not for the game's main thread. */
		static Image read(Identifier id, byte[] bytes) throws IOException {
			PhotoFile file = PhotoFile.of(bytes);

			if (file == null || Math.max(file.width(), file.height()) > PhotoFile.LONGEST_SIDE) {
				throw new IOException("Not a photo");
			}

			BufferedImage picture = PhotoSource.decode(bytes, Integer.MAX_VALUE);
			int width = picture.getWidth();
			int height = picture.getHeight();
			int[] colors = picture.getRGB(0, 0, width, height, null, 0, width);
			NativeImage image = new NativeImage(width, height, false);

			for (int i = 0; i < colors.length; i++) {
				image.setPixel(i % width, i / width, colors[i] | 0xFF000000);
			}

			int levels = Math.min(LEVELS, 31 - Integer.numberOfLeadingZeros(Math.min(width, height)));
			return new Image(MipmapGenerator.generateMipLevels(id, new NativeImage[] {image}, levels, MipmapStrategy.MEAN, 0, Transparency.NONE), !file.png());
		}

		PhotoTexture upload(Identifier id) {
			NativeImage first = levels[0];
			GpuTexture texture = RenderSystem.getDevice().createTexture(id::toString, USAGE, GpuFormat.RGBA8_UNORM, first.getWidth(), first.getHeight(), 1, levels.length);
			CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

			for (int level = 0; level < levels.length; level++) {
				levels[level].writeToGpuTexture(encoder, texture, level, 0, 0, 0);
			}

			TextureResources resources = new TextureResources(texture, RenderSystem.getDevice().createTextureView(texture), RenderSystem.getSamplerCache()
					.getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, smooth ? FilterMode.LINEAR : FilterMode.NEAREST, true));
			Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
			PhotoTexture photo = new PhotoTexture(id, first.getWidth(), first.getHeight(), resources);
			close();
			return photo;
		}

		void close() {
			for (NativeImage level : levels) {
				level.close();
			}
		}
	}

	/** How wide it is in a place if all of it has to fit. */
	float widthIn(float placeWidth, float placeHeight) {
		return Math.min(placeWidth, placeHeight * width / height);
	}

	float heightIn(float placeWidth, float placeHeight) {
		return Math.min(placeHeight, placeWidth * height / width);
	}

	void close() {
		Minecraft.getInstance().getTextureManager().release(id);
		resources.close();
	}
}
