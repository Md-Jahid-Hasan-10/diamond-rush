package com.diamondrush.core.level;

import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One section of a level: a grid plus everything sitting on it.
 *
 * <p>A stage is the data a level file describes. It knows where the player
 * starts, where the diamonds are, and so on. It knows nothing about what
 * happens when the player walks onto them - that is the job of the rules.
 */
public final class Stage {

    private final String name;
    private final Grid grid;
    private final Pos playerStart;

    /** Diamond positions, in the order they appear in the file. */
    private final List<Pos> diamonds = new ArrayList<>();

    /** Boulder start positions. */
    private final List<Pos> boulders = new ArrayList<>();

    /** Snake start positions, with their patrol paths. */
    private final List<SnakeSpec> snakes = new ArrayList<>();

    /** Key colours and where they are. */
    private final Map<String, Pos> keys = new LinkedHashMap<>();

    /** Door colours and where they are. */
    private final Map<String, Pos> doors = new LinkedHashMap<>();

    /** Switch names and where they are. */
    private final Map<String, Pos> switches = new LinkedHashMap<>();

    /** Gate names and where they are. */
    private final Map<String, Pos> gates = new LinkedHashMap<>();

    /** Checkpoint positions. */
    private final List<Pos> checkpoints = new ArrayList<>();

    /** Where the hammer is, if the stage has one. */
    private Pos hammer;

    /** Where the boss is, if the stage has one. */
    private Pos boss;

    /**
     * The boss and the route it walks, if the stage has one.
     *
     * <p>This is the fuller version of {@link #boss}: it says where the boss
     * starts and which waypoints it visits. It is null when the stage has no
     * boss at all.
     */
    private BossSpec bossSpec;

    /** Where the level exit is, if the stage has one. */
    private Pos exit;

    public Stage(String name, Grid grid, Pos playerStart) {
        this.name = name;
        this.grid = grid;
        this.playerStart = playerStart;
    }

    public String name() {
        return name;
    }

    public Grid grid() {
        return grid;
    }

    public Pos playerStart() {
        return playerStart;
    }

    public List<Pos> diamonds() {
        return Collections.unmodifiableList(diamonds);
    }

    public List<Pos> boulders() {
        return Collections.unmodifiableList(boulders);
    }

    public List<SnakeSpec> snakes() {
        return Collections.unmodifiableList(snakes);
    }

    public Map<String, Pos> keys() {
        return Collections.unmodifiableMap(keys);
    }

    public Map<String, Pos> doors() {
        return Collections.unmodifiableMap(doors);
    }

    public Map<String, Pos> switches() {
        return Collections.unmodifiableMap(switches);
    }

    public Map<String, Pos> gates() {
        return Collections.unmodifiableMap(gates);
    }

    public List<Pos> checkpoints() {
        return Collections.unmodifiableList(checkpoints);
    }

    public Pos hammer() {
        return hammer;
    }

    public Pos boss() {
        return boss;
    }

    /**
     * The boss and its route, or null if the stage has no boss.
     *
     * <p>This is what the rules use to build the boss. {@link #boss()} is
     * kept as the simpler "where is it" answer for anything that only needs
     * the position.
     */
    public BossSpec bossSpec() {
        return bossSpec;
    }

    /** True when the stage has a boss. */
    public boolean hasBoss() {
        return bossSpec != null;
    }

    public Pos exit() {
        return exit;
    }

    public void addDiamond(Pos pos) {
        diamonds.add(pos);
    }

    public void addBoulder(Pos pos) {
        boulders.add(pos);
    }

    public void addSnake(SnakeSpec spec) {
        snakes.add(spec);
    }

    public void addKey(String colour, Pos pos) {
        keys.put(colour, pos);
    }

    public void addDoor(String colour, Pos pos) {
        doors.put(colour, pos);
    }

    public void addSwitch(String id, Pos pos) {
        switches.put(id, pos);
    }

    public void addGate(String id, Pos pos) {
        gates.put(id, pos);
    }

    public void addCheckpoint(Pos pos) {
        checkpoints.add(pos);
    }

    public void setHammer(Pos pos) {
        this.hammer = pos;
    }

    public void setBoss(Pos pos) {
        this.boss = pos;
    }

    /**
     * Sets the boss and the route it walks.
     *
     * <p>The simple position is set as well, so the two never disagree.
     */
    public void setBossSpec(BossSpec spec) {
        this.bossSpec = spec;
        this.boss = spec == null ? null : spec.start();
    }

    public void setExit(Pos pos) {
        this.exit = pos;
    }

    /**
     * The total number of diamonds in this stage.
     *
     * <p>The level result screen compares this with the number collected, so
     * it has to be the number of diamonds that were <i>placed</i>, not the
     * number still lying on the floor.
     */
    public int totalDiamonds() {
        return diamonds.size();
    }
}
