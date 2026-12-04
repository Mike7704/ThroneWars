package com.thronewars.world;

import com.badlogic.gdx.utils.Array;

/**
 * Represents the grid covering the battlefield.
 */
public class BattlefieldGrid {

	private static final float CELL_WIDTH = 90f;
	private static final float CELL_HEIGHT = 55f;

	private final int columns;
	private final int rows;

	private final Array<BattlefieldCell> cells = new Array<>();
	private final Array<BattlefieldLocation> locations = new Array<>();
	
	public BattlefieldGrid(int columns, int rows, float startX, float startY) {
		this.columns = columns;
		this.rows = rows;

		createCells(startX, startY);
	}

	/**
	 * Creates the grid cells based on the specified number of columns and rows.
	 */
	private void createCells(float startX, float startY) {
		for (int row = 0; row < rows; row++) {
			for (int column = 0; column < columns; column++) {
				float x = startX + (column * CELL_WIDTH);
				float y = startY + (row * CELL_HEIGHT);

				cells.add(new BattlefieldCell(column, row, x, y));
			}
		}
	}

	/**
	 * Returns the cell at the specified column and row, or null if out of bounds.
	 */
	public BattlefieldCell getCell(int column, int row) {
		if (column < 0 || column >= columns || row < 0 || row >= rows) {
			return null;
		}

		return cells.get(row * columns + column);
	}

	/**
	 * Returns the four cardinal neighbours of a cell.
	 */
	public Array<BattlefieldCell> getNeighbours(BattlefieldCell cell) {
		Array<BattlefieldCell> neighbours = new Array<>(4);

		int column = cell.getColumn();
		int row = cell.getRow();

		addIfValid(neighbours, column - 1, row);
		addIfValid(neighbours, column + 1, row);
		addIfValid(neighbours, column, row - 1);
		addIfValid(neighbours, column, row + 1);

		return neighbours;
	}

	private void addIfValid(Array<BattlefieldCell> neighbours, int column, int row) {
		BattlefieldCell cell = getCell(column, row);

		if (cell != null) {
			neighbours.add(cell);
		}
	}

	public void addLocation(BattlefieldLocation location) {
		if (location != null) {
			locations.add(location);
		}
	}

	/**
	 * Finds a location matching the given type and faction.
	 */
	public BattlefieldLocation getLocation(BattlefieldLocationType type, BattlefieldSide side) {

		for (BattlefieldLocation location : locations) {
			if (location.getType() == type && location.getSide() == side) {
				return location;
			}
		}

		return null;
	}

	public Array<BattlefieldLocation> getLocations() {
		return locations;
	}
	
	public int getColumns() {
		return columns;
	}

	public int getRows() {
		return rows;
	}

	public Array<BattlefieldCell> getCells() {
		return cells;
	}
}