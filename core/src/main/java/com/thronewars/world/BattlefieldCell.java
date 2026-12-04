
package com.thronewars.world;

import com.thronewars.entities.EntityUnit;

/**
 * Represents a single cell on the battlefield grid.
 */
public class BattlefieldCell {

	private final int column;
	private final int row;
	private final float x;
	private final float y;

	private EntityUnit occupant;
	private EntityUnit reservation;

	public BattlefieldCell(int column, int row, float x, float y) {
		this.column = column;
		this.row = row;
		this.x = x;
		this.y = y;
	}

	/**
	 * Reserves this cell for a unit before it moves here.
	 */
	public boolean reserve(EntityUnit unit) {
		if (unit == null) {
			return false;
		}

		if (occupant != null && occupant != unit) {
			return false;
		}

		if (reservation != null && reservation != unit) {
			return false;
		}

		reservation = unit;
		return true;
	}

	/**
	 * Makes the unit the occupant of this cell.
	 */
	public boolean occupy(EntityUnit unit) {
		if (unit == null) {
			return false;
		}

		if (reservation != null && reservation != unit) {
			return false;
		}

		if (occupant != null && occupant != unit) {
			return false;
		}

		occupant = unit;
		reservation = null;
		return true;
	}

	/**
	 * Releases this cell if the given unit owns it.
	 */
	public void release(EntityUnit unit) {
		if (occupant == unit) {
			occupant = null;
		}

		if (reservation == unit) {
			reservation = null;
		}
	}

	public boolean isAvailable() {
		return occupant == null && reservation == null;
	}

	public int getColumn() {
		return column;
	}

	public int getRow() {
		return row;
	}

	public float getX() {
		return x;
	}

	public float getY() {
		return y;
	}

	public EntityUnit getOccupant() {
		return occupant;
	}

	public EntityUnit getReservation() {
		return reservation;
	}
}
