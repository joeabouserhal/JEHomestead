package com.jehomestead.block;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/** The patterns that windows come in. They are drawn in tools/window_art.py. */
public enum WindowDesign implements StringRepresentable {
	GRID,
	LATTICE,
	GOTHIC,
	SCALLOPED,
	STAR,
	ROSE;

	public static final StringRepresentable.EnumCodec<WindowDesign> CODEC = StringRepresentable.fromEnum(WindowDesign::values);

	/** Whether the uppermost blocks of a window have a picture of their own. */
	public boolean hasTop() {
		return this == GOTHIC;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
