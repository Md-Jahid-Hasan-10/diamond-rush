package com.diamondrush.core.state;

import com.diamondrush.core.entities.Boulder;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.entities.Snake;
import com.diamondrush.core.entities.SpikeTrap;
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
 * A frozen picture of a stage, taken when the player reached a checkpoint.
 *
 * <p>When the player dies, this is put back into the {@link StageState}, so
 * the player wakes up at the checkpoint with the stage as it was when they
 * reached it.
 *
 * <p>The snapshot is <b>immutable</b>. That matters: the live state keeps
 * changing after the checkpoint was reached, and if the snapshot shared those
 * objects it would change too, and there would be nothing to restore. So
 * everything mutable is copied - the grid, the sets, the lists, the maps.
 *
 * <p>Only the things that can actually change are recorded. The stage data
 * itself (where the diamonds started, where the snakes started) does not
 * change, so it is not copied.
 */
public final class CheckpointSnapshot {

    private final Pos playerPosition;
    private final Grid grid;

    /** The diamonds still lying on the floor at the time of the snapshot. */
    private final Set<Pos> remainingDiamonds;

    /** Where each boulder was. */
    private final List<Pos> boulderPositions;

    /**
     * Where each snake was, how far along its path it was, and which snake
     * of the stage it was.
     *
     * <p>The position alone is not enough: a snake knows which tile of its
     * patrol path it is on, and it has to carry on from the same place after
     * a death. So the path index is recorded as well. The identity matters
     * because a snake killed after the checkpoint must stay dead, so the
     * snapshot has to say <i>which</i> snakes were alive rather than just
     * how many.
     */
    private final List<Pos> snakePositions;
    private final List<Integer> snakePathIndices;
    private final List<Integer> snakeIdentities;

    /**
     * Where each timed spike was, what phase it was in, and how many ticks
     * were left in that phase.
     *
     * <p>A timed spike is not just "up" or "down" at a moment, it is part
     * way through a cycle. Putting the phase and the countdown back is what
     * stops a spike that was halfway through its warning from suddenly being
     * out when the player respawns.
     */
    private final List<Pos> spikePositions;
    private final List<SpikeTrap.Phase> spikePhases;
    private final List<Integer> spikeTicksRemaining;

    /** The checkpoints that had already been reached. */
    private final Set<Pos> activatedCheckpoints;

    /** The keys the player was carrying. */
    private final List<String> heldKeys;

    /** The keys still on the floor, and where they were. */
    private final Map<String, Pos> keysOnFloor;

    /** Which switches were on. */
    private final Map<String, Boolean> switchStates;

    /** The doors that were open. */
    private final Set<String> openDoors;

    /** The gates that were open. */
    private final Set<String> openGates;

    private final boolean hasHammer;

    /** Where the hammer was lying, if it was on the floor. */
    private final Pos hammerOnFloor;

    private final boolean bossDefeated;

    /**
     * Where the boss was, how far along its route it was, how much health it
     * had, and how much of its open window was left.
     *
     * <p>The route index matters as much as the position: it says where in
     * its patrol the boss was, and so where it walks next. The health
     * matters because a boss that was half dead when the checkpoint was
     * reached has to be half dead when the player comes back, rather than
     * being healed to full.
     */
    private final Pos bossPosition;
    private final int bossRouteIndex;
    private final int bossHealth;
    private final int bossVulnerableTicksRemaining;

    /** The diamond counters, so the two-counter rule survives a death. */
    private final int bankedDiamonds;
    private final int diamondsSinceCheckpoint;

    private CheckpointSnapshot(StageState state) {
        this.playerPosition = state.player().position();
        this.grid = state.grid().copy();
        this.remainingDiamonds = new LinkedHashSet<>(state.remainingDiamonds());
        this.boulderPositions = new ArrayList<>();
        for (Boulder boulder : state.boulders()) {
            boulderPositions.add(boulder.position());
        }
        this.snakePositions = new ArrayList<>();
        this.snakePathIndices = new ArrayList<>();
        this.snakeIdentities = new ArrayList<>();
        for (Snake snake : state.snakes()) {
            snakePositions.add(snake.position());
            snakePathIndices.add(snake.pathIndex());
            snakeIdentities.add(snake.identity());
        }
        this.spikePositions = new ArrayList<>();
        this.spikePhases = new ArrayList<>();
        this.spikeTicksRemaining = new ArrayList<>();
        for (SpikeTrap trap : state.spikeTraps()) {
            spikePositions.add(trap.position());
            spikePhases.add(trap.phase());
            spikeTicksRemaining.add(trap.ticksRemaining());
        }
        this.activatedCheckpoints = new LinkedHashSet<>(state.activatedCheckpoints());
        this.heldKeys = new ArrayList<>(state.heldKeys());
        this.keysOnFloor = new LinkedHashMap<>(state.keysOnFloor());
        this.switchStates = new LinkedHashMap<>(state.switchStates());
        this.openDoors = new LinkedHashSet<>(state.openDoors());
        this.openGates = new LinkedHashSet<>(state.openGates());
        this.hasHammer = state.hasHammer();
        this.hammerOnFloor = state.hammerOnFloor();
        this.bossDefeated = state.bossDefeated();
        if (state.hasBoss()) {
            Boss boss = state.boss();
            this.bossPosition = boss.position();
            this.bossRouteIndex = boss.routeIndex();
            this.bossHealth = boss.health();
            this.bossVulnerableTicksRemaining = boss.vulnerableTicksRemaining();
        } else {
            this.bossPosition = null;
            this.bossRouteIndex = 0;
            this.bossHealth = 0;
            this.bossVulnerableTicksRemaining = 0;
        }
        this.bankedDiamonds = state.diamonds().banked();
        this.diamondsSinceCheckpoint = state.diamonds().sinceCheckpoint();
    }

    /**
     * Takes a snapshot of the current state.
     *
     * <p>Everything mutable is copied, so the snapshot keeps the values it
     * was given even after the live state carries on changing.
     */
    public static CheckpointSnapshot of(StageState state) {
        return new CheckpointSnapshot(state);
    }

    /**
     * Puts this snapshot back into a live state.
     *
     * <p>The stage does not change, so the diamonds that were still on the
     * floor when the snapshot was taken go back on the floor, and the ones
     * that had been collected are collected again.
     */
    public void restoreInto(StageState state) {
        // The grid is copied rather than shared, so the live state can
        // change it again afterwards without touching the snapshot.
        state.replaceGrid(grid.copy());

        state.player().teleportTo(playerPosition);

        state.setRemainingDiamonds(remainingDiamonds);

        state.setBoulderPositions(boulderPositions);
        state.setSnakePositions(snakePositions, snakePathIndices, snakeIdentities);
        state.setSpikeTraps(spikePositions, spikePhases, spikeTicksRemaining);
        state.setActivatedCheckpoints(activatedCheckpoints);
        state.setHeldKeys(heldKeys);
        state.setKeysOnFloor(keysOnFloor);
        state.setSwitchStates(switchStates);
        state.setOpenDoors(openDoors);
        state.setOpenGates(openGates);
        state.setHammer(hasHammer, hammerOnFloor);
        state.setBossDefeated(bossDefeated);
        // The boss is put back exactly as it was, so a boss that was half
        // dead is still half dead after the death.
        state.setBossState(bossPosition, bossRouteIndex, bossHealth,
                bossVulnerableTicksRemaining);

        // The diamonds collected since the checkpoint are lost, and the
        // banked ones stay banked. This is the two-counter rule.
        state.diamonds().restore(bankedDiamonds, diamondsSinceCheckpoint);
    }

    /** Where the player was when the snapshot was taken. */
    public Pos playerPosition() {
        return playerPosition;
    }

    /** The diamonds that were still on the floor. */
    public Set<Pos> remainingDiamonds() {
        return Collections.unmodifiableSet(remainingDiamonds);
    }

    /** Where each boulder was. */
    public List<Pos> boulderPositions() {
        return Collections.unmodifiableList(boulderPositions);
    }

    /** Where each timed spike was when the snapshot was taken. */
    public List<Pos> spikePositions() {
        return Collections.unmodifiableList(spikePositions);
    }

    /** What phase each timed spike was in when the snapshot was taken. */
    public List<SpikeTrap.Phase> spikePhases() {
        return Collections.unmodifiableList(spikePhases);
    }

    /** How many ticks were left in each timed spike's phase. */
    public List<Integer> spikeTicksRemaining() {
        return Collections.unmodifiableList(spikeTicksRemaining);
    }

    /** The keys the player was carrying. */
    public List<String> heldKeys() {
        return Collections.unmodifiableList(heldKeys);
    }

    /** Which switches were on. */
    public Map<String, Boolean> switchStates() {
        return Collections.unmodifiableMap(switchStates);
    }

    /** The doors that were open. */
    public Set<String> openDoors() {
        return Collections.unmodifiableSet(openDoors);
    }

    /** The gates that were open. */
    public Set<String> openGates() {
        return Collections.unmodifiableSet(openGates);
    }

    public boolean hasHammer() {
        return hasHammer;
    }

    public boolean bossDefeated() {
        return bossDefeated;
    }

    /** Where the boss was when the snapshot was taken, or null if there was none. */
    public Pos bossPosition() {
        return bossPosition;
    }

    /** How much health the boss had when the snapshot was taken. */
    public int bossHealth() {
        return bossHealth;
    }

    /** Which waypoint of its route the boss was heading for. */
    public int bossRouteIndex() {
        return bossRouteIndex;
    }

    /** Diamonds banked before the checkpoint. These survive a death. */
    public int bankedDiamonds() {
        return bankedDiamonds;
    }

    /** Diamonds collected after the checkpoint. These are lost on a death. */
    public int diamondsSinceCheckpoint() {
        return diamondsSinceCheckpoint;
    }
}
