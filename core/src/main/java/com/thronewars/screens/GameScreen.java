package com.thronewars.screens;

import java.util.Comparator;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.thronewars.GdxGame;
import com.thronewars.entities.Entity;
import com.thronewars.entities.EntityDirection;
import com.thronewars.entities.EntityFactory;
import com.thronewars.entities.EntityUnit;
import com.thronewars.entities.UnitCommand;
import com.thronewars.entities.UnitFaction;
import com.thronewars.entities.UnitRoster;
import com.thronewars.managers.ScreenManager;
import com.thronewars.managers.ScreenType;
import com.thronewars.ui.GameHUD;
import com.thronewars.utils.RandomUtils;
import com.thronewars.world.BattlefieldCell;
import com.thronewars.world.BattlefieldGrid;
import com.thronewars.world.BattlefieldLocation;
import com.thronewars.world.BattlefieldLocationType;
import com.thronewars.world.BattlefieldSide;
import com.thronewars.world.GameWorld;

/**
 * Screen to display the main game view.
 */
public class GameScreen extends ScreenAdapter {

	private static final float WORLD_WIDTH = 5760f;
	private static final float WORLD_HEIGHT = ScreenManager.VIEW_HEIGHT;
	private static final float WORLD_MIN_Y = 260f;
	private static final float WORLD_MAX_Y = 616f;
	private static final float CAMERA_SPEED = 960f;
	
	private final GdxGame game;
	private final SpriteBatch batch;
	private final FitViewport gameViewport;
	
	private final GameWorld world;
	private final GameHUD gameHUD;
	
	private final Texture shadowTexture;
	
	private final EntityFactory entityFactory;
	private final UnitRoster playerUnitRoster;
	private final UnitRoster opponentUnitRoster;
	private final Array<Entity> entities = new Array<>();
	private final Array<EntityUnit> playerUnits = new Array<>();
	private final Array<EntityUnit> opponentUnits = new Array<>();
	private Entity player;
	
	private UnitCommand currentPlayerUnitCommand = UnitCommand.DEFEND;
	private UnitCommand currentOpponentUnitCommand = UnitCommand.DEFEND;
	
	private final ShapeRenderer shapeRenderer = new ShapeRenderer();
	private boolean showGrid = false;
	private BattlefieldGrid battlefieldGrid;
	private BattlefieldLocation playerSpawnLocation;
	private BattlefieldLocation playerRetreatLocation;
	private BattlefieldLocation playerDefenceLocation;
	private BattlefieldLocation playerAttackLocation;
	private BattlefieldLocation opponentSpawnLocation;
	private BattlefieldLocation opponentRetreatLocation;
	private BattlefieldLocation opponentDefenceLocation;
	private BattlefieldLocation opponentAttackLocation;
	
	private static final int MAX_UNIT_COUNT = 25;
	private int playerHealth = 1000;
	private int playerGold = 5000;
	private int opponentHealth = 1000;
	private int opponentGold = 5000;
	
	public GameScreen(GdxGame game) {
		this.game = game;
		this.batch = game.getBatch();

		// Set up the game viewport with a fixed aspect ratio
		gameViewport = new FitViewport(ScreenManager.VIEW_WIDTH, ScreenManager.VIEW_HEIGHT);
		gameViewport.getCamera().position.set(ScreenManager.VIEW_WIDTH / 2f, ScreenManager.VIEW_HEIGHT / 2f, 0f);
		gameViewport.getCamera().update();
		
		world = new GameWorld(game);

		generateBattlefieldGrid();
		
		entityFactory = new EntityFactory(game);
		
		playerUnitRoster = new UnitRoster(entityFactory, UnitFaction.STARK);
		opponentUnitRoster = new UnitRoster(entityFactory, UnitFaction.LANNISTER);
		
		gameHUD = new GameHUD(game.getUIManager(), this, playerUnitRoster);

		shadowTexture = game.getGameAssets().getShadowTexture();
		
		createEntities();
	}
	
	/**
	 * Adds entities 
	 */
	private void createEntities() {
		// Player controlled unit test
		//player = entityFactory.createJonSnow(100f, 300f);
		//entities.add(player);
		//playerUnits.add((EntityUnit) player);
		
		// Opponent Units
		EntityUnit lannisterKnight = opponentUnitRoster.getUnits().first();
		for (int i = 0; i < 5; i++) {
		    recruitOpponentUnit(lannisterKnight);
		}
		
		// World entity objects
	    entities.addAll(world.getOres());
	}

	/**
	 * Adds a new character unit to the game world if the player has enough gold.
	 * @param unit The character unit to be added.
	 */
	public void recruitPlayerUnit(EntityUnit unit) {
		
		if (playerUnits.size >= MAX_UNIT_COUNT) {
			return;
		}
		
		if (playerSpawnLocation.getAvailableCell() == null) {
		    return;
		}
		
		int cost = unit.getCost();
	    if (playerGold < cost) {
	        return;
	    }
	    
	    // Spawn the unit off screen
	    EntityUnit newUnit = entityFactory.createUnit(unit, -100f, RandomUtils.randomFloat(WORLD_MIN_Y, WORLD_MAX_Y));
	    entities.add(newUnit);
		playerUnits.add(newUnit);
		assignInitialCell(newUnit, playerSpawnLocation.getCells());
		
	    playerGold -= cost;
	}
	
	/**
	 * Adds a new character unit to the game world if the opponent has enough gold.
	 * @param unit The character unit to be added.
	 */
	public void recruitOpponentUnit(EntityUnit unit) {
		
		if (opponentUnits.size >= MAX_UNIT_COUNT) {
			return;
		}
		
		if (opponentSpawnLocation.getAvailableCell() == null) {
		    return;
		}
		
		int cost = unit.getCost();
	    if (opponentGold < cost) {
	        return;
	    }
	    
	    // Spawn the unit off screen
	    EntityUnit newUnit = entityFactory.createUnit(unit, WORLD_WIDTH + 100f, RandomUtils.randomFloat(WORLD_MIN_Y, WORLD_MAX_Y));
	    entities.add(newUnit);
	    opponentUnits.add(newUnit);
	    assignInitialCell(newUnit, opponentSpawnLocation.getCells());
		
	    opponentGold -= cost;
	}

	@Override
	public void render(float delta) {
		input(delta);
		update(delta);
		draw(delta);
	}

	private void input(float delta) {
		// Player controls
		controlCharacterUnit();
		
		// Camera controls
		moveCamera(delta);
		
		// Spawn enemy units
		if (Gdx.input.isKeyPressed(Input.Keys.Z)) {
			recruitOpponentUnit(opponentUnitRoster.getUnits().first());
		}
		
		// Debug unit commands
		if (Gdx.input.isKeyPressed(Input.Keys.I)) {
			setOpponentUnitCommand(UnitCommand.RETREAT);
		}
		if (Gdx.input.isKeyPressed(Input.Keys.O)) {
			setOpponentUnitCommand(UnitCommand.DEFEND);
		}
		if (Gdx.input.isKeyPressed(Input.Keys.P)) {
			setOpponentUnitCommand(UnitCommand.ATTACK);
		}
		
		// Debug battlefield grid
		if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
		    showGrid = !showGrid;
		}
		
		// Menu controls
		if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
			game.getScreenManager().showScreen(ScreenType.MAIN_MENU);
		}
	}
	
	/**
	 * Control the selected character unit
	 */
	private void controlCharacterUnit() {
		if (player == null || !player.isAlive()) {
			return;
		}
		
		if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
			player.attack(null);
		}
		else if (Gdx.input.isKeyPressed(Input.Keys.W)) {
			player.moveUp();
		}
		else if (Gdx.input.isKeyPressed(Input.Keys.A)) {
			player.moveLeft();
		}
		else if (Gdx.input.isKeyPressed(Input.Keys.S)) {
			player.moveDown();
		}
		else if (Gdx.input.isKeyPressed(Input.Keys.D)) {
			player.moveRight();
		}
		else {
			player.setIdle();
		}
	}
	
	/**
	 * Move the camera left or right within the world boundaries.
	 * @param delta
	 */
	private void moveCamera(float delta) {
		float movement = CAMERA_SPEED * delta;

		if (Gdx.input.isKeyPressed(Input.Keys.LEFT)) {
			gameViewport.getCamera().position.x -= movement;
		}

		if (Gdx.input.isKeyPressed(Input.Keys.RIGHT)) {
			gameViewport.getCamera().position.x += movement;
		}

		// Keep the camera inside the world
		float minX = ScreenManager.VIEW_WIDTH / 2f;
		float maxX = WORLD_WIDTH - ScreenManager.VIEW_WIDTH / 2f;

		gameViewport.getCamera().position.x = Math.max(minX, Math.min(gameViewport.getCamera().position.x, maxX));

		gameViewport.getCamera().update();
	}

	private void update(float delta) {
		updateEntities(delta);

	    gameHUD.updateValues();
	}
	
	/**
	 * Updates all entities in the game world.
	 */
	private void updateEntities(float delta) {
		
		for (EntityUnit unit : playerUnits) {
			applyUnitCommand(unit, currentPlayerUnitCommand, playerRetreatLocation, playerDefenceLocation, playerAttackLocation);
		}

		for (EntityUnit unit : opponentUnits) {
			applyUnitCommand(unit, currentOpponentUnitCommand, opponentRetreatLocation, opponentDefenceLocation, opponentAttackLocation);
		}
		
		for (Entity entity : entities) {
			entity.update(delta, WORLD_WIDTH, WORLD_MIN_Y, WORLD_MAX_Y);

			if (entity instanceof EntityUnit) {
				updateGridMovement((EntityUnit) entity);
			}
		}
		
		removeExpiredEntities();
	}
	
	/**
	 * Applies the specified command to a unit, moving it to the appropriate battlefield location.
	 */
	private void applyUnitCommand(EntityUnit unit, UnitCommand command, BattlefieldLocation ownRetreat,
			BattlefieldLocation ownDefence, BattlefieldLocation ownAttack) {

		if (unit == null || !unit.isAlive()) {
			return;
		}

		if (unit.getAssignedCommand() == command) {
			return;
		}

		BattlefieldLocation destination;

		switch (command) {
			case RETREAT: 	destination = ownRetreat; break;
			case DEFEND: 	destination = ownDefence; break;
			case ATTACK: 	destination = ownAttack; break;
			default: 		return;
		}

		if (moveUnitToLocation(unit, destination)) {
			unit.setAssignedCommand(command);
		}
	}
	
	/**
	 * Moves a unit to the specified battlefield location, finding the best available cell.
	 * Returns true if the unit was successfully assigned a destination cell.
	 */
	private boolean moveUnitToLocation(EntityUnit unit, BattlefieldLocation location) {
		if (unit == null || location == null || unit.getCurrentCell() == null) {
			return false;
		}

		boolean playerSide = location.getSide() == BattlefieldSide.PLAYER;

		int frontColumn = playerSide ? Integer.MIN_VALUE : Integer.MAX_VALUE;

		// Find the front most column that has an available, reachable cell.
		BattlefieldCell bestCell = null;
		int bestPathLength = Integer.MAX_VALUE;

		for (BattlefieldCell cell : location.getCells()) {
			if (!isCellAvailableForUnit(cell, unit)) {
				continue;
			}
			
			int column = cell.getColumn();

			boolean isFurtherForward = playerSide ? column > frontColumn : column < frontColumn;

			if (isFurtherForward) {
				frontColumn = column;
				bestCell = null;
				bestPathLength = Integer.MAX_VALUE;
			}

			if (column != frontColumn) {
				continue;
			}

			Array<BattlefieldCell> path = findPath(unit, unit.getCurrentCell(), cell);

			if (path == null) {
				continue;
			}

			if (path.size < bestPathLength) {
				bestPathLength = path.size;
				bestCell = cell;
			}
		}

		return bestCell != null && moveUnitToCell(unit, bestCell);
	}
	
	/**
	 * Generates the battlefield grid and defines the player and opponent areas.
	 */
	private void generateBattlefieldGrid() {
		int columns = 68;
		int rows = 5;
		float startX = -180f;
		float startY = WORLD_MIN_Y;

		battlefieldGrid = new BattlefieldGrid(columns, rows, startX, startY);

		playerSpawnLocation = createLocation("Player Spawn", BattlefieldLocationType.SPAWN, BattlefieldSide.PLAYER, 0, 1);
		playerRetreatLocation = createLocation("Player Retreat", BattlefieldLocationType.RETREAT, BattlefieldSide.PLAYER, 2, 6);
		playerDefenceLocation = createLocation("Player Defence", BattlefieldLocationType.DEFENCE, BattlefieldSide.PLAYER, 7, 11);
		playerAttackLocation = createLocation("Player Attack", BattlefieldLocationType.ATTACK, BattlefieldSide.PLAYER, 51, 55);
		   
		opponentSpawnLocation = createLocation("Opponent Spawn", BattlefieldLocationType.SPAWN, BattlefieldSide.OPPONENT, 66, 67);
		opponentRetreatLocation = createLocation("Opponent Retreat", BattlefieldLocationType.RETREAT, BattlefieldSide.OPPONENT, 61, 65);
		opponentDefenceLocation = createLocation("Opponent Defence", BattlefieldLocationType.DEFENCE, BattlefieldSide.OPPONENT, 56, 60);
	    opponentAttackLocation = createLocation("Opponent Attack", BattlefieldLocationType.ATTACK, BattlefieldSide.OPPONENT, 12, 16);
	}
	
	/**
	 * Creates a battlefield location and assigns the specified columns of cells to it.
	 */
	private BattlefieldLocation createLocation(String name, BattlefieldLocationType type, BattlefieldSide side, int firstColumn, int lastColumn) {
		BattlefieldLocation location = new BattlefieldLocation(name, type, side);

		for (int column = firstColumn; column <= lastColumn; column++) {
			for (int row = 0; row < battlefieldGrid.getRows(); row++) {
				BattlefieldCell cell = battlefieldGrid.getCell(column, row);
				location.addCell(cell);
			}
		}

		battlefieldGrid.addLocation(location);

		return location;
	}
	
	/**
	 * Finds a path from the start cell to the goal cell for the given unit using a breadth-first search algorithm.
	 * Returns an array of cells representing the path, or null if no path is found.
	 */
	private Array<BattlefieldCell> findPath(EntityUnit unit, BattlefieldCell start, BattlefieldCell goal) {

		if (start == null || goal == null) {
			return null;
		}

		if (start == goal) {
			return new Array<>();
		}

		// The final destination must still be available.
		if (!isCellAvailableForUnit(goal, unit)) {
			return null;
		}

		Array<BattlefieldCell> queue = new Array<>();
		ObjectSet<BattlefieldCell> visited = new ObjectSet<>();
		ObjectMap<BattlefieldCell, BattlefieldCell> previous = new ObjectMap<>();

		queue.add(start);
		visited.add(start);

		while (queue.size > 0) {
			BattlefieldCell current = queue.removeIndex(0);

			if (current == goal) {
				break;
			}

			for (BattlefieldCell neighbour : battlefieldGrid.getNeighbours(current)) {
				if (visited.contains(neighbour)) {
					continue;
				}

				// Occupied and reserved cells are valid waypoints.
				visited.add(neighbour);
				previous.put(neighbour, current);
				queue.add(neighbour);
			}
		}

		if (!visited.contains(goal)) {
			return null;
		}

		Array<BattlefieldCell> path = new Array<>();

		BattlefieldCell current = goal;

		while (current != start) {
			path.add(current);
			current = previous.get(current);
		}

		path.reverse();

		return path;
	}
	
	/**
	 * Checks if a cell is available for a unit to move into, considering both occupancy and reservation.
	 */
	private boolean isCellAvailableForUnit(BattlefieldCell cell, EntityUnit unit) {
		boolean occupantAvailable = cell.getOccupant() == null || cell.getOccupant() == unit;

		boolean reservationAvailable = cell.getReservation() == null || cell.getReservation() == unit;

		return occupantAvailable && reservationAvailable;
	}
	
	/**
	 * Moves a unit along its assigned movement path to the next cell.
	 */
	private boolean moveUnitToCell(EntityUnit unit, BattlefieldCell destination) {
		if (unit == null || destination == null || !unit.isAlive()) {
			return false;
		}

		BattlefieldCell currentCell = unit.getCurrentCell();

		if (currentCell == null) {
			return false;
		}

		// The unit is already at its requested destination.
		if (currentCell == destination) {
			unit.clearDestinationCell();
			unit.clearMovementPath();
			unit.clearGoalCell();
			unit.cancelMovement();
			faceEnemy(unit);
			return true;
		}

		// Reserve the final destination.
		if (!unit.setGoalCell(destination)) {
			return false;
		}

		Array<BattlefieldCell> path = findPath(unit, currentCell, destination);

		if (path == null || path.size == 0) {
			unit.clearGoalCell();
			return false;
		}

		unit.clearDestinationCell();
		unit.clearMovementPath();
		unit.cancelMovement();

		unit.setMovementPath(path);

		if (!moveUnitToNextCell(unit)) {
			unit.clearGoalCell();
			unit.clearMovementPath();
			return false;
		}

		return true;
	}
	
	/**
	 * Moves a unit to the next cell in its movement path.
	 */
	private boolean moveUnitToNextCell(EntityUnit unit) {
		BattlefieldCell nextCell = unit.getNextPathCell();

		if (nextCell == null) {
			return true;
		}

		if (unit.moveToCell(nextCell)) {
			return true;
		}

		// The next cell may have been reserved by another unit.
		// Try finding another route to the original goal.
		BattlefieldCell goal = unit.getGoalCell();

		if (goal == null) {
			unit.clearMovementPath();
			unit.cancelMovement();
			return false;
		}

		Array<BattlefieldCell> newPath = findPath(unit, unit.getCurrentCell(), goal);

		if (newPath == null || newPath.size == 0) {
			unit.clearMovementPath();
			unit.cancelMovement();
			return false;
		}

		unit.setMovementPath(newPath);

		return unit.moveToCell(unit.getNextPathCell());
	}
	
	/**
	 * Makes a unit face towards the enemy side of the battlefield.
	 */
	private void faceEnemy(EntityUnit unit) {
		if (unit == null) {
			return;
		}

		if (playerUnits.contains(unit, true)) {
			unit.setDirection(EntityDirection.RIGHT);
		} else if (opponentUnits.contains(unit, true)) {
			unit.setDirection(EntityDirection.LEFT);
		}
	}
	
	/**
	 * Assigns the nearest available battlefield cell to a unit as its initial position.
	 */
	private void assignInitialCell(EntityUnit unit, Array<BattlefieldCell> availableCells) {
		BattlefieldCell nearestCell = null;
		float nearestDistance = Float.MAX_VALUE;

		for (BattlefieldCell cell : availableCells) {
			if (!cell.isAvailable()) {
				continue;
			}

			float dx = cell.getX() - unit.getX();
			float dy = cell.getY() - unit.getY();
			float distance = dx * dx + dy * dy;

			if (distance < nearestDistance) {
				nearestDistance = distance;
				nearestCell = cell;
			}
		}

		if (nearestCell == null) {
			return;
		}

		if (unit.setCurrentCell(nearestCell)) {
			unit.setPosition(nearestCell.getX(), nearestCell.getY());
		}
	}
	
	/**
	 * Updates the grid cell occupancy for a unit that is moving towards a destination cell.
	 */
	private void updateGridMovement(EntityUnit unit) {
		// No immediate destination means the unit may need to a new route towards its existing goal.
		if (unit.getDestinationCell() == null) {

			if (unit.getGoalCell() == null) {
				faceEnemy(unit);
				return;
			}

			if (!unit.hasMovementPath()) {
				Array<BattlefieldCell> newPath = findPath(unit, unit.getCurrentCell(), unit.getGoalCell());

				if (newPath == null || newPath.size == 0) {
					return;
				}

				unit.setMovementPath(newPath);
			}

			moveUnitToNextCell(unit);
			return;
		}

		if (!unit.hasReachedTarget()) {
			return;
		}

		if (!unit.completeCellMovement()) {
			unit.clearDestinationCell();
			unit.clearMovementPath();
			unit.cancelMovement();
			return;
		}

		unit.advanceMovementPath();

		if (unit.hasMovementPath()) {
		    moveUnitToNextCell(unit);
		}
		else if (unit.getGoalCell() == null) {
		    faceEnemy(unit);
		}
	}
	
	/**
	 * Removes entities that are marked for removal from the game world.
	 */
	private void removeExpiredEntities() {
		for (int i = entities.size - 1; i >= 0; i--) {
			Entity entity = entities.get(i);

			if (entity.canBeRemoved()) {
				entities.removeIndex(i);

				if (entity instanceof EntityUnit) {
					EntityUnit unit = (EntityUnit) entity;
					
					unit.releaseGridCells();
					
					playerUnits.removeValue(unit, true);
					opponentUnits.removeValue(unit, true);
				}
			}
		}
	}
	
	private void draw(float delta) {
	    ScreenUtils.clear(Color.BLACK);

	    gameViewport.apply();

		OrthographicCamera camera = (OrthographicCamera) gameViewport.getCamera();

		// Render world layers and objects
	    world.render(camera, batch);

	    // Sort entities from back to front
		entities.sort(Comparator.comparingDouble(Entity::getY).reversed());
	    
	    batch.setProjectionMatrix(camera.combined);
	    batch.begin();

		// Entities
		for (Entity entity : entities) {
			if (game.getSettingsManager().areEntityShadowsEnabled()) {
				entity.renderShadow(batch, shadowTexture);	
			}
		    entity.render(batch);
		}
		
		batch.end();
		
		// Debug battlefield grid
		renderBattlefieldGrid();
		
		// HUD
		gameHUD.render(delta);
	}
	
	/**
	 * Renders the battlefield grid for debugging.
	 */
	private void renderBattlefieldGrid() {
		if (!showGrid || battlefieldGrid == null) {
			return;
		}

		shapeRenderer.setProjectionMatrix(gameViewport.getCamera().combined);
		shapeRenderer.begin(ShapeType.Line);

		for (BattlefieldCell cell : battlefieldGrid.getCells()) {
			float x = cell.getX();
			float y = cell.getY();

			// Cell outline
			if (cell.getOccupant() != null) {
				shapeRenderer.setColor(Color.GREEN);
			} else if (cell.getReservation() != null) {
				shapeRenderer.setColor(Color.YELLOW);
			} else {
				shapeRenderer.setColor(Color.WHITE);
			}

			shapeRenderer.rect(x, y, 90f, 55f);
		}

		renderLocation(playerSpawnLocation, Color.CYAN);
		renderLocation(playerRetreatLocation, Color.BLUE);
		renderLocation(playerDefenceLocation, Color.GREEN);

		renderLocation(opponentSpawnLocation, Color.CYAN);
		renderLocation(opponentRetreatLocation, Color.BLUE);
		renderLocation(opponentDefenceLocation, Color.GREEN);
		
		shapeRenderer.end();
	}
	
	private void renderLocation(BattlefieldLocation location, Color color) {
		shapeRenderer.setColor(color);

		for (BattlefieldCell cell : location.getCells()) {
			shapeRenderer.rect(cell.getX(), cell.getY(), 90f, 55f);
		}
	}
	
	@Override
	public void resize(int width, int height) {
		gameViewport.update(width, height, false);
		gameHUD.resize(width, height);
	}
	
	@Override
	public void show() {
	    Gdx.input.setInputProcessor(gameHUD.getStage());
	}
	
	@Override
	public void dispose() {
		shapeRenderer.dispose();
	    gameHUD.dispose();
	}
	
	public Array<EntityUnit> getPlayerUnits() {
	    return playerUnits;
	}
	
	public Array<EntityUnit> getOpponentUnits() {
	    return opponentUnits;
	}
	
	public void setPlayerUnitCommand(UnitCommand command) {
		currentPlayerUnitCommand = command;
	}
	
	public void setOpponentUnitCommand(UnitCommand command) {
		currentOpponentUnitCommand = command;
	}
	
	public int getPlayerHealth() {
	    return playerHealth;
	}

	public int getPlayerGold() {
	    return playerGold;
	}

	public int getOpponentHealth() {
	    return opponentHealth;
	}
	
	public int getOpponentGold() {
	    return opponentGold;
	}
}
