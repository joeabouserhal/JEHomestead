package com.jeconfections.block;

import net.minecraft.sounds.SoundEvent;

/** Furniture with a {@link CabinetBlockEntity}. */
public interface StorageBlock {
	StorageLayout layout();

	SoundEvent sound(boolean open);
}
