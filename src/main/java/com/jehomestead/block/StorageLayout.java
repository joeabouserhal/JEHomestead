package com.jehomestead.block;

/**
 * Where the slots are in the screen of each kind of storage. The upper part is drawn like
 * the furniture, so its rows are further apart than in a chest. Below it is the player's inventory.
 */
public enum StorageLayout {
	DRAWERS(3, 176, 19, 32, 1, 0, 1),
	DOORS(3, 224, 22, 25, 1, 0, 1),
	/** Two rows on each shelf. */
	FRIDGE(6, 190, 17, 18, 2, 3, 5),
	FREEZER(3, 190, 24, 18, 3, 0, 13),
	/** Two joined freezers, with a basket each. */
	LARGE_FREEZER(6, 190, 18, 18, 3, 4, 5),
	CHEST(3, 190, 17, 18, 1, 0, 9),
	/** Upgraded, with two rows in each drawer. */
	DEEP_DRAWERS(3, 176, 18, 18, 2, 12, 2),
	/** Upgraded, with two rows on each shelf. */
	HIGH_SHELVES(3, 224, 22, 18, 2, 7, 6);

	private static final int SLOT = 18;
	private static final int COLUMNS = 9;
	/** For more slots than a double chest has. */
	private static final int WIDE_COLUMNS = 12;
	private static final int LARGEST_NARROW = 54;
	/** The size of the panel with the player's inventory. */
	public static final int INVENTORY_WIDTH = 176;
	public static final int INVENTORY_HEIGHT = 100;

	private final int rows;
	private final int width;
	private final int firstRow;
	private final int rowDistance;
	private final int groupSize;
	private final int groupGap;
	private final int bottom;

	/**
	 * @param rows without any upgrades
	 * @param width with nine columns
	 * @param bottom from below the last row to the player's inventory
	 */
	StorageLayout(int rows, int width, int firstRow, int rowDistance, int groupSize, int groupGap, int bottom) {
		this.rows = rows;
		this.width = width;
		this.firstRow = firstRow;
		this.rowDistance = rowDistance;
		this.groupSize = groupSize;
		this.groupGap = groupGap;
		this.bottom = bottom;
	}

	/** Without any upgrades. */
	public int slots() {
		return rows * COLUMNS;
	}

	/** The one for more slots. Fridges, freezers and chests only get more of the same. */
	public StorageLayout upgraded(StorageTier tier) {
		return tier == StorageTier.NONE ? this : switch (this) {
			case DRAWERS -> DEEP_DRAWERS;
			case DOORS -> HIGH_SHELVES;
			case FREEZER -> LARGE_FREEZER;
			default -> this;
		};
	}

	/** Rows that belong together: a drawer, a shelf or a basket. */
	public int groupSize() {
		return groupSize;
	}

	public int groupHeight() {
		return groupSize * rowDistance + groupGap;
	}

	public static int columns(int slots) {
		return slots > LARGEST_NARROW ? WIDE_COLUMNS : COLUMNS;
	}

	/** Always whole drawers, shelves or baskets. There may be room left in the last one. */
	public int rows(int slots) {
		return Math.ceilDiv(slots, columns(slots) * groupSize) * groupSize;
	}

	public int width(int columns) {
		return width + (columns - COLUMNS) * SLOT;
	}

	/** Where items are drawn in the first column. */
	public int firstColumn() {
		return (width - COLUMNS * SLOT) / 2 + 1;
	}

	/** The left edge of the player's inventory, which is in the middle. */
	public int inventoryLeft(int columns) {
		return (width(columns) - INVENTORY_WIDTH) / 2;
	}

	/** @param rows how many are shown */
	public int inventoryTop(int rows) {
		return rowTop(rows - 1) + rowDistance + (rows / groupSize - (rows - 1) / groupSize) * groupGap + bottom;
	}

	public int height(int rows) {
		return inventoryTop(rows) + INVENTORY_HEIGHT;
	}

	public int rowTop(int row) {
		return firstRow + row * rowDistance + row / groupSize * groupGap;
	}
}
