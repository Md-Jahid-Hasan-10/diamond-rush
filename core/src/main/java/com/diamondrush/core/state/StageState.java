package com.diamondrush.core.state;

import com.diamondrush.core.entities.Boulder;
import com.diamondrush.core.entities.Player;
import com.diamondrush.core.level.SnakeSpec;
import com.diamondrush.core.level.Stage;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything that changes while a stage is being played.
 *
 * <p>The stage data from the level file says where things <i>start</i>. This
 * class says where they <i>are</i>. Keeping the two apart means a stage can
 * be replayed from the beginning without reloading the file, and it means
 * the snapshot for a checkpoint only has to record the things that moved.
 */
public final class StageState {

    private final Stage stage;
    private final Grid grid;

    private final Player player;

    /** Diamonds that are still lying on the floor. */
    private final Set<Pos> remainingDiamonds = new LinkedHashSet<>();

    /** The boulders, and where they are right now. */
    private final List<Boulder> boulders = new ArrayList<>();

    /** Where the snakes are right now. */
    private final List<Pos> snakes = new ArrayList<>();

    /** Which checkpoints the player has reached. */
    private final Set<Pos> activatedCheckpoints = new LinkedHashSet<>();

    /** Key colours the player is carrying. */
    private final List<String> heldKeys = new ArrayList<>();

    /**
     * The keys still lying on the floor, and where they are.
     *
     * <p>A key is removed from here when the player picks it up, and put
     * back when the player dies, so the same key can be picked up again.
     */
    private final Map<String, Pos> keysOnFloor = new LinkedHashMap<>();

    /**
     * Which switches have been flipped, and whether they are on or off.
     *
     * <p>A switch latches: once it is on it stays on. A switch that toggled
     * back and forth could be turned off by a boulder the player could not
     * push any further, which would lock the level.
     */
    private final Map<String, Boolean> switchStates = new LinkedHashMap<>();

    /** Door colours that have been opened. */
    private final Set<String> openDoors = new LinkedHashSet<>();

    /** Gate ids that have been opened. */
    private final Set<String> openGates = new LinkedHashSet<>();

    /** True once the player has picked the hammer up. */
    private boolean hasHammer;

    /** True once the boss has been beaten. */
    private boolean bossDefeated;

    /** The diamond counter. */
    private final DiamondCounter diamonds = new DiamondCounter();

    /** Ticks since the stage began, used for the level timer. */
    private int ticksElapsed;

    /**
     * What happened on the last tick that the renderer wants to react to.
     *
     * <p>The rules do not draw anything, so they report events like "a
     * boulder landed in a pit" and the renderer decides what that should look
     * like. That keeps the rules free of graphics.
     */
    private final List<Event> events = new ArrayList<>();

    /** The things that can happen during a tick. */
    public enum Event {
        /** A boulder was pushed into a pit, filling it. */
        BOULDER_FILLED_PIT,
        /** A boulder rolled into an enemy and crushed it. */
        BOULDER_CRUSHED_ENEMY,
        /** The player stepped onto a diamond. */
        DIAMOND_COLLECTED,
        /** The player picked up a key. */
        KEY_PICKED_UP,
        /** The player used a key on a door. */
        DOOR_OPENED,
        /** A switch was flipped, by the player or by a boulder. */
        SWITCH_FLIPPED,
        /** A gate was opened by its switch. */
        GATE_OPENED
    }

    public StageState(Stage stage) {
        this.stage = stage;
        this.grid = stage.grid();
        this.player = new Player(stage.playerStart());
        this.remainingDiamonds.addAll(stage.diamonds());
        for (Pos pos : stage.boulders()) {
            boulders.add(new Boulder(pos));
        }
        for (SnakeSpec spec : stage.snakes()) {
            this.snakes.add(spec.start());
        }
        for (String id : stage.switches().keySet()) {
            switchStates.put(id, Boolean.FALSE);
        }
        this.keysOnFloor.putAll(stage.keys());
    }

    public Stage stage() {
        return stage;
    }

    public Grid grid() {
        return grid;
    }

    public Player player() {
        return player;
    }

    public DiamondCounter diamonds() {
        return diamonds;
    }

    /** The diamonds still lying on the floor. */
    public Set<Pos> remainingDiamonds() {
        return Collections.unmodifiableSet(remainingDiamonds);
    }

    /** The boulders, and where they are right now. */
    public List<Boulder> boulders() {
        return Collections.unmodifiableList(boulders);
    }

    /** Where the snakes are right now. */
    public List<Pos> snakes() {
        return Collections.unmodifiableList(snakes);
    }

    public Set<Pos> activatedCheckpoints() {
        return Collections.unmodifiableSet(activatedCheckpoints);
    }

    public List<String> heldKeys() {
        return Collections.unmodifiableList(heldKeys);
    }

    /**
     * The keys still lying on the floor, and where they are.
     *
     * <p>The renderer draws these. A key the player is carrying is not in
     * here, because it is not on the floor any more.
     */
    public Map<String, Pos> keysOnFloor() {
        return Collections.unmodifiableMap(keysOnFloor);
    }

    /** The colour of the door at a position, or null if there is no door there. */
    public String doorColourAt(Pos pos) {
        for (Map.Entry<String, Pos> entry : stage.doors().entrySet()) {
            if (entry.getValue().equals(pos)) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** The name of the switch at a position, or null if there is no switch there. */
    public String switchAt(Pos pos) {
        for (Map.Entry<String, Pos> entry : stage.switches().entrySet()) {
            if (entry.getValue().equals(pos)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public Map<String, Boolean> switchStates() {
        return Collections.unmodifiableMap(switchStates);
    }

    public Set<String> openDoors() {
        return Collections.unmodifiableSet(openDoors);
    }

    public Set<String> openGates() {
        return Collections.unmodifiableSet(openGates);
    }

    public boolean hasHammer() {
        return hasHammer;
    }

    public boolean bossDefeated() {
        return bossDefeated;
    }

    /** Ticks since the stage began. */
    public int ticksElapsed() {
        return ticksElapsed;
    }

    /**
     * The things that have happened since the last tick.
     *
     * <p>The list is cleared at the start of each tick, so the renderer sees
     * everything that happened during the tick it is about to draw.
     */
    public List<Event> events() {
        return Collections.unmodifiableList(events);
    }

    /**
     * Takes a diamond off the floor.
     *
     * @return true if there was a diamond there to take
     */
    public boolean collectDiamond(Pos pos) {
        if (!remainingDiamonds.remove(pos)) {
            return false;
        }
        diamonds.collect();
        events.add(Event.DIAMOND_COLLECTED);
        return true;
    }

    /** Puts a diamond back on the floor, without counting it again. */
    public void dropDiamond(Pos pos) {
        remainingDiamonds.add(pos);
    }

    public void addKey(String colour) {
        if (!heldKeys.contains(colour)) {
            heldKeys.add(colour);
        }
    }

    public boolean removeKey(String colour) {
        return heldKeys.remove(colour);
    }

    public void activateCheckpoint(Pos pos) {
        if (activatedCheckpoints.add(pos)) {
            diamonds.reachCheckpoint();
        }
    }

    public void setSwitch(String id, boolean on) {
        switchStates.put(id, on);
    }

    public boolean isSwitchOn(String id) {
        return Boolean.TRUE.equals(switchStates.get(id));
    }

    public void openDoor(String colour) {
        openDoors.add(colour);
    }

    public boolean isDoorOpen(String colour) {
        return openDoors.contains(colour);
    }

    public void openGate(String id) {
        openGates.add(id);
    }

    public boolean isGateOpen(String id) {
        return openGates.contains(id);
    }

    // ---------------------------------------------------------------------
    // Keys, doors, switches and gates
    // ---------------------------------------------------------------------

    /**
     * Picks up a key that is lying on the floor.
     *
     * <p>The key leaves the floor and goes into the player's hands. It can
     * only be picked up once, because it is no longer on the floor after
     * that.
     *
     * @return true if there was a key there to take
     */
    public boolean pickUpKey(Pos pos) {
        String colour = null;
        for (Map.Entry<String, Pos> entry : keysOnFloor.entrySet()) {
            if (entry.getValue().equals(pos)) {
                colour = entry.getKey();
                break;
            }
        }
        if (colour == null) {
            return false;
        }
        keysOnFloor.remove(colour);
        addKey(colour);
        events.add(Event.KEY_PICKED_UP);
        return true;
    }

    /**
     * Puts a held key back on the floor.
     *
     * <p>Used when the player dies, so a key the player was carrying goes
     * back to where it was picked up rather than vanishing.
     */
    public void dropHeldKeys() {
        for (String colour : heldKeys) {
            Pos pos = stage.keys().get(colour);
            if (pos != null) {
                keysOnFloor.put(colour, pos);
            }
        }
        heldKeys.clear();
    }

    /**
     * Tries to open the door at a position.
     *
     * <p>The rules are:
     *
     * <ul>
     *   <li>The player must be holding a key of the same colour.</li>
     *   <li>The key is <b>used up</b> when the door opens, so a door with
     *       one key can only be opened once.</li>
     *   <li>A door of a colour the player does not have stays shut, and the
     *       player cannot walk through it.</li>
     * </ul>
     *
     * @return true if the door opened
     */
    public boolean tryOpenDoor(Pos pos) {
        String colour = doorColourAt(pos);
        if (colour == null) {
            return false;
        }
        if (!heldKeys.contains(colour)) {
            // The wrong key, or no key at all. The door stays shut.
            return false;
        }
        removeKey(colour);
        openDoors.add(colour);
        // The tile changes, which is what actually lets the player through.
        grid.setTile(pos, Tile.DOOR_OPEN);
        events.add(Event.DOOR_OPENED);
        return true;
    }

    /**
     * Flips a switch on, if it is not on already.
     *
     * <p>A switch latches. Once it is on it stays on, so a boulder that is
     * pushed onto it cannot turn it back off and lock the level.
     *
     * <p>Flipping a switch opens the gate with the same name, if the stage
     * has one.
     *
     * @return true if the switch was off and is now on
     */
    public boolean flipSwitch(String id) {
        if (isSwitchOn(id)) {
            return false;
        }
        switchStates.put(id, Boolean.TRUE);
        events.add(Event.SWITCH_FLIPPED);

        // The gate with the same name opens along with it.
        if (stage.gates().containsKey(id)) {
            openGate(id);
            Pos gate = stage.gates().get(id);
            grid.setTile(gate, Tile.GATE_OPEN);
            events.add(Event.GATE_OPENED);
        }
        return true;
    }

    /**
     * Flips the switch at a position, if there is one there.
     *
     * @return true if a switch was flipped
     */
    public boolean flipSwitchAt(Pos pos) {
        String id = switchAt(pos);
        if (id == null) {
            return false;
        }
        return flipSwitch(id);
    }

    public void setHasHammer(boolean hasHammer) {
        this.hasHammer = hasHammer;
    }

    public void setBossDefeated(boolean bossDefeated) {
        this.bossDefeated = bossDefeated;
    }

    // ---------------------------------------------------------------------
    // Boulders
    // ---------------------------------------------------------------------

    /** The boulder standing on a tile, or null if there is none. */
    public Boulder boulderAt(Pos pos) {
        for (Boulder boulder : boulders) {
            if (boulder.position().equals(pos)) {
                return boulder;
            }
        }
        return null;
    }

    /**
     * Tries to push a boulder one tile in a direction.
     *
     * <p>The rules of pushing:
     *
     * <ul>
     *   <li>The tile beyond the boulder has to accept a boulder. That rules
     *       out walls, and also rules out the edge of the stage.</li>
     *   <li>There must be no other boulder in the way.</li>
     *   <li>An enemy standing in the way is crushed rather than blocking the
     *       push.</li>
     * </ul>
     *
     * <p>A boulder pushed into a pit fills it: the pit becomes ordinary floor,
     * so the boulder ends up sitting on solid ground rather than falling in.
     *
     * @param boulder the boulder to push
     * @param direction the direction to push it in
     * @return true if the boulder moved
     */
    public boolean tryPushBoulder(Boulder boulder, Direction direction) {
        Pos beyond = boulder.position().offset(direction);
        if (!grid.contains(beyond) || !grid.tileAt(beyond).acceptsBoulder()) {
            return false;
        }

        // A second boulder in the way stops the push.
        if (boulderAt(beyond) != null) {
            return false;
        }

        // An enemy in the way is crushed, which clears the way.
        if (snakes.contains(beyond)) {
            snakes.remove(beyond);
            events.add(Event.BOULDER_CRUSHED_ENEMY);
        }

        boulder.moveTo(beyond);

        // A boulder that lands in a pit fills it. The rubble it leaves is
        // solid ground the player can walk on.
        if (grid.tileAt(beyond) == Tile.PIT) {
            grid.setTile(beyond, Tile.PIT_FILLED);
            events.add(Event.BOULDER_FILLED_PIT);
        }

        // A boulder that lands on a switch flips it, the same way the player
        // does. The switch latches, so the boulder cannot turn it back off
        // and lock the level.
        flipSwitchAt(beyond);
        return true;
    }

    /**
     * Tries to move the player one tile.
     *
     * <p>Walking into a boulder pushes it rather than stopping the player, as
     * long as the boulder can move. If the boulder cannot move, the player
     * cannot move either - the boulder is in the way.
     *
     * <p>Walking into a closed door tries to open it. This has to happen
     * before the walkability check, because a closed door is not walkable
     * and the player would otherwise be turned away before the key was ever
     * tried.
     *
     * @return true if the player started a step
     */
    public boolean tryMove(Direction direction) {
        Pos target = player.position().offset(direction);

        // A closed door is not walkable, so it has to be opened before the
        // walkability check. If the right key is not held, the door stays
        // shut and the move is refused.
        if (grid.contains(target) && grid.tileAt(target) == Tile.DOOR_CLOSED) {
            if (!tryOpenDoor(target)) {
                return false;
            }
        }

        if (!grid.isWalkable(target)) {
            return false;
        }

        Boulder boulder = boulderAt(target);
        if (boulder != null && !tryPushBoulder(boulder, direction)) {
            return false;
        }
        return player.tryMove(direction, grid);
    }

    /**
     * Advances the stage by one tick.
     *
     * <p>The whole tick happens here, in a fixed order: the player's move is
     * carried out first, then everything animates forward, and the events
     * from the tick are left for the renderer to read.
     *
     * @param move the direction the player asked to move in, or null if they
     *             did not ask for anything
     */
    public void tick(Direction move) {
        events.clear();

        if (move != null) {
            tryMove(move);
        }

        player.tick();
        for (Boulder boulder : boulders) {
            boulder.tick();
        }
        ticksElapsed++;

        // Standing on a diamond picks it up. The state does the counting, so
        // a diamond can never be collected twice.
        collectDiamond(player.position());

        // Standing on a key picks it up, and standing on a switch flips it.
        pickUpKey(player.position());
        flipSwitchAt(player.position());
    }

    /** Advances the stage by one tick without the player moving. */
    public void tick() {
        tick(null);
    }
}
