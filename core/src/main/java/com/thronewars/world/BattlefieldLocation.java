package com.thronewars.world;

import com.badlogic.gdx.utils.Array;

/**
 * Represents a named location on the battlefield, which can consist of multiple cells.
 */
public class BattlefieldLocation {

	private final String name;
	private final BattlefieldLocationType type;
	private final BattlefieldSide side;

	private final Array<BattlefieldCell> cells = new Array<>();

	public BattlefieldLocation(String name, BattlefieldLocationType type, BattlefieldSide side) {
		this.name = name;
		this.type = type;
		this.side = side;
	}

	/**
	 * Adds a cell to this location.
	 */
	public void addCell(BattlefieldCell cell) {
		if (cell != null && !cells.contains(cell, true)) {
			cells.add(cell);
		}
	}

	/**
	 * Returns the first available cell in this location, or null if none are available.
	 */
	public BattlefieldCell getAvailableCell() {
		for (BattlefieldCell cell : cells) {
			if (cell.isAvailable()) {
				return cell;
			}
		}

		return null;
	}

	public String getName() {
		return name;
	}

	public BattlefieldLocationType getType() {
		return type;
	}

	public BattlefieldSide getSide() {
		return side;
	}

	public Array<BattlefieldCell> getCells() {
		return cells;
	}
}