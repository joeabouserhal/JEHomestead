package com.jehomestead.block;

/**
 * Where the slots are in the screen of each kind of storage. The upper part is drawn like
 * the furniture, so its rows are further apart than in a chest. Below it is the player's inventory.
 */
public enum StorageLayout {
	DRAWERS(3, 176, 19, 32, 1, 0, 116),
	DOORS(3, 224, 22, 25, 1, 0, 98),
	/** Two rows on each shelf. */
	FRIDGE(6, 190, 17, 18, 2, 3, 139),
	FREEZER(3, 190, 24, 18, 3, 0, 91),
	/** Two joined freezers, with a basket each. */
	LARGE_FREEZER(6, 190, 18, 18, 3, 4, 139);

	public static final int COLUMNS = 9;
	/** The size of the panel with the player's inventory. */
	public static final int INVENTORY_WIDTH = 176;
	public static final int INVENTORY_HEIGHT = 100;

	private final int rows;
	private final int width;
	private final int firstRow;
	private final int rowDistance;
	private final int groupSize;
	private final int groupGap;
	private final int inventoryTop;

	StorageLayout(int rows, int width, int firstRow, int rowDistance, int groupSize, int groupGap, int inventoryTop) {
		this.rows = rows;
		this.width = width;
		this.firstRow = firstRow;
		this.rowDistance = rowDistance;
		this.groupSize = groupSize;
		this.groupGap = groupGap;
		this.inventoryTop = inventoryTop;
	}

	public int rows() {
		return rows;
	}

	public int slots() {
		return rows * COLUMNS;
	}

	public int width() {
		return width;
	}

	public int height() {
		return inventoryTop + INVENTORY_HEIGHT;
	}

	/** The left edge of the player's inventory, which is in the middle. */
	public int inventoryLeft() {
		return (width - INVENTORY_WIDTH) / 2;
	}

	public int inventoryTop() {
		return inventoryTop;
	}

	public int rowTop(int row) {
		return firstRow + row * rowDistance + row / groupSize * groupGap;
	}
}
