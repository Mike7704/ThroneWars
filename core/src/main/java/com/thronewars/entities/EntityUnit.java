package com.thronewars.entities;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.thronewars.assets.UnitAnimation;
import com.thronewars.assets.UnitAssets;
import com.thronewars.managers.AudioManager;
import com.thronewars.world.BattlefieldCell;

/**
 * Represents an animated character unit with shared animation rendering behaviour.
 */
public abstract class EntityUnit extends Entity {

	private static final float ATTACK_FRAME_SIZE = 384f;

	private final UnitType unitType;
	private final UnitFaction faction;
	
	protected final UnitAssets assets;
	
	private UnitCommand assignedCommand; 
	
	private final Array<BattlefieldCell> movementPath = new Array<>();
	private BattlefieldCell currentCell;
	private BattlefieldCell destinationCell;
	private BattlefieldCell goalCell;
	
	protected EntityUnit(EntityType type, UnitType unitType, UnitFaction faction, String name, float x, float y, AudioManager audioManager, UnitAssets unitAssets) {
		super(type, name, x, y, audioManager);
		this.unitType = unitType;
		this.faction = faction;
		this.assets = unitAssets;
	}

	@Override
	public void render(SpriteBatch batch) {
		UnitAnimation animation;

		switch (state) {
			case IDLE: 		animation = UnitAnimation.IDLE; break;
			case WALKING: 	animation = UnitAnimation.WALK; break;
			case DEAD:      animation = UnitAnimation.DEATH; break;
			case SLASHING:	animation = UnitAnimation.SLASH; break;
			case THRUSTING:	animation = UnitAnimation.THRUST; break;
			default: 		animation = UnitAnimation.IDLE;
		}

		TextureRegion frame = assets.getFrame(animation, direction, stateTime);

		if (animation == UnitAnimation.SLASH || animation == UnitAnimation.THRUST) {
			renderAttack(batch, frame);
		}
		else {
			batch.draw(frame, x, y, width, height);
		}
	}

	protected void renderAttack(SpriteBatch batch, TextureRegion frame) {
		float offsetX = (ATTACK_FRAME_SIZE - width) / 2f;
		float offsetY = (ATTACK_FRAME_SIZE - height) / 2f;

		batch.draw(frame, x - offsetX, y - offsetY, ATTACK_FRAME_SIZE, ATTACK_FRAME_SIZE);
	}
	
	public UnitCommand getAssignedCommand() {
	    return assignedCommand;
	}

	public void setAssignedCommand(UnitCommand command) {
	    this.assignedCommand = command;
	}
	
	public void setMovementPath(Array<BattlefieldCell> path) {
		movementPath.clear();

		if (path != null) {
			movementPath.addAll(path);
		}
	}

	public BattlefieldCell getNextPathCell() {
		return movementPath.size > 0 ? movementPath.first() : null;
	}

	public void advanceMovementPath() {
		if (movementPath.size > 0) {
			movementPath.removeIndex(0);
		}
	}

	public void clearMovementPath() {
		movementPath.clear();
	}

	public boolean hasMovementPath() {
		return movementPath.size > 0;
	}
	
	public BattlefieldCell getCurrentCell() {
		return currentCell;
	}

	public BattlefieldCell getDestinationCell() {
		return destinationCell;
	}
	
	/**
	 * Sets the cell the unit currently occupies.
	 */
	public boolean setCurrentCell(BattlefieldCell cell) {
		if (cell == currentCell) {
			return true;
		}

		if (cell != null && !cell.occupy(this)) {
			return false;
		}

		if (currentCell != null) {
			currentCell.release(this);
		}

		currentCell = cell;
		return true;
	}

	/**
	 * Sets the cell the unit is moving towards.
	 */
	public boolean setDestinationCell(BattlefieldCell cell) {
	    destinationCell = cell;
	    return true;
	}

	/**
	 * Moves towards the next cell.
	 */
	public boolean moveToCell(BattlefieldCell cell) {
		if (cell == null) {
			return false;
		}

		if (!setDestinationCell(cell)) {
			return false;
		}

		moveTo(cell.getX(), cell.getY());
		return true;
	}

	/**
	 * Completes the movement to the destination cell, updating the current cell and goal cell as needed.
	 */
	public boolean completeCellMovement() {
		if (destinationCell == null) {
			return false;
		}

		BattlefieldCell reachedCell = destinationCell;

		// Reached the final destination.
		if (reachedCell == goalCell) {
			if (!reachedCell.occupy(this)) {
				return false;
			}

			if (currentCell != null) {
				currentCell.release(this);
			}

			currentCell = reachedCell;
			destinationCell = null;
			goalCell = null;

			return true;
		}

		// Reached an intermediate waypoint.
		// Release our previous occupied cell, but do not claim this one.
		if (currentCell != null) {
			currentCell.release(this);
		}

		currentCell = reachedCell;
		destinationCell = null;

		return true;
	}

	/**
	 * Releases the destination cell without moving to it.
	 */
	public void clearDestinationCell() {
	    destinationCell = null;
	}
	
	public BattlefieldCell getGoalCell() {
		return goalCell;
	}

	/**
	 * Reserves a goal cell for the unit to move towards.
	 */
	public boolean setGoalCell(BattlefieldCell cell) {
		if (cell == goalCell) {
			return true;
		}

		if (cell == currentCell) {
			clearGoalCell();
			return true;
		}

		if (cell != null && !cell.reserve(this)) {
			return false;
		}

		clearGoalCell();
		goalCell = cell;

		return true;
	}

	public void clearGoalCell() {
		if (goalCell != null) {
			goalCell.release(this);
			goalCell = null;
		}
	}

	/**
	 * Releases all grid cells owned by this unit.
	 */
	public void releaseGridCells() {
		clearMovementPath();
		clearDestinationCell();
		clearGoalCell();

		if (currentCell != null) {
			currentCell.release(this);
			currentCell = null;
		}
	}
	
	public UnitType getUnitType() {
	    return unitType;
	}
	
	public UnitFaction getFaction() {
	    return faction;
	}
	
	public UnitAssets getUnitAssets() {
	    return assets;
	}
}