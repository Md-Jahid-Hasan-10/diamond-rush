package com.diamondrush.core.state;

import com.diamondrush.core.entities.Player;
import com.diamondrush.core.level.SnakeSpec;
import com.diamondrush.core.level.Stage;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;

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

    /** Where the boulders are right now. */
    private final List<Pos> boulders = new ArrayList<>();

    /** Where the snakes are right now. */
    private final List<Pos> snakes = new ArrayList<>();

    /** Which checkpoints the player has reached. */
    private final Set<Pos> activatedCheckpoints = new LinkedHashSet<>();

    /** Key colours the player is carrying. */
    private final List<String> heldKeys = new ArrayList<>();

    /** Which switches have been flipped, and whether they are on or off. */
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

    public StageState(Stage stage) {
        this.stage = stage;
        this.grid = stage.grid();
        this.player = new Player(stage.playerStart());
        this.remainingDiamonds.addAll(stage.diamonds());
        this.boulders.addAll(stage.boulders());
        for (SnakeSpec spec : stage.snakes()) {
            this.snakes.add(spec.start());
        }
        for (String id : stage.switches().keySet()) {
            switchStates.put(id, Boolean.FALSE);
        }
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

    public List<Pos> boulders() {
        return Collections.unmodifiableList(boulders);
    }

    public List<Pos> snakes() {
        return Collections.unmodifiableList(snakes);
    }

    public Set<Pos> activatedCheckpoints() {
        return Collections.unmodifiableSet(activatedCheckpoints);
    }

    public List<String> heldKeys() {
        return Collections.unmodifiableList(heldKeys);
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
     * Takes a diamond off the floor.
     *
     * @return true if there was a diamond there to take
     */
    public boolean collectDiamond(Pos pos) {
        if (!remainingDiamonds.remove(pos)) {
            return false;
        }
        diamonds.collect();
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

    public void setHasHammer(boolean hasHammer) {
        this.hasHammer = hasHammer;
    }

    public void setBossDefeated(boolean bossDefeated) {
        this.bossDefeated = bossDefeated;
    }

    /** Advances the stage by one tick. */
    public void tick() {
        player.tick();
        ticksElapsed++;
    }
}
