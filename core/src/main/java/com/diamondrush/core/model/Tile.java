package com.diamondrush.core.model;

/**
 * The kinds of tile a stage can be made of.
 *
 * <p>Each tile knows whether the player can stand on it. Keeping that
 * question on the tile itself means the movement rules never need a chain of
 * {@code if} statements to work out what is walkable.
 */
public enum Tile {

    /** Solid rock. The player cannot walk into it. */
    WALL(false),

    /** Ordinary ground. The player can walk on it. */
    FLOOR(true),

    /** A hole in the floor. Walking into it kills the player. */
    PIT(false),

    /**
     * A pit that has been filled in with rubble.
     *
     * <p>A boulder pushed into a pit fills it. The result is walkable, but it
     * keeps its own tile so the stage can show that the floor there was
     * repaired rather than always solid to begin with.
     */
    PIT_FILLED(true),

    /**
     * Spikes that are always out. Stepping on them kills the player.
     *
     * <p>The tile is walkable, because the player does step onto it - that
     * is what kills them. The rules check the tile they are standing on and
     * put them back at the last checkpoint.
     */
    SPIKES_ALWAYS(true),

    /**
     * Spikes that come out on a timer.
     *
     * <p>The tile is walkable, because the spikes spend most of their cycle
     * in the floor. The rules ask the trap whether the spikes are up right
     * now before they let the player die.
     */
    SPIKES_TIMED(true),

    /**
     * A wall with cracks in it. It blocks the player like a wall, but the
     * hammer can break it.
     */
    CRACKED_WALL(false),

    /** A closed gate. It blocks the player until its switch is flipped. */
    GATE_CLOSED(false),

    /** An open gate. The player can walk through it. */
    GATE_OPEN(true),

    /** A closed door. It blocks the player until a matching key is used. */
    DOOR_CLOSED(false),

    /** An open door. */
    DOOR_OPEN(true),

    /**
     * The way out of a stage.
     *
     * <p>The player walks onto it when the stage is finished. It is ordinary
     * ground to walk on, so it does not block anything.
     */
    EXIT(true);

    private final boolean walkable;

    Tile(boolean walkable) {
        this.walkable = walkable;
    }

    /**
     * True if the player can stand on this tile.
     *
     * <p>Note that "walkable" means safe to stand on. A pit is not walkable
     * because walking into it is fatal, not because it is a wall.
     */
    public boolean isWalkable() {
        return walkable;
    }

    /**
     * True if walking into this tile kills the player.
     *
     * <p>This is separate from {@link #isWalkable()} because a timed spike is
     * only deadly while it is out, which means its danger changes over time.
     */
    public boolean isAlwaysDeadly() {
        return this == PIT || this == SPIKES_ALWAYS;
    }

    /**
     * True if this tile holds a spike that comes out on a timer.
     *
     * <p>The tile itself does not know whether the spikes are up. The trap
     * that owns the tile does.
     */
    public boolean isTimedSpike() {
        return this == SPIKES_TIMED;
    }

    /**
     * True if a boulder can be pushed into this tile.
     *
     * <p>A boulder can be pushed into a pit to fill it, and onto ordinary
     * floor, but not into solid rock.
     */
    public boolean acceptsBoulder() {
        return this == FLOOR || this == PIT || this == PIT_FILLED;
    }

    /**
     * True if this tile is a door, whether it is open or closed.
     *
     * <p>The rules need this to tell "the player walked into a door and it
     * opened" apart from "the player walked into a wall".
     */
    public boolean isDoor() {
        return this == DOOR_CLOSED || this == DOOR_OPEN;
    }

    /** True if this tile is a gate, whether it is open or closed. */
    public boolean isGate() {
        return this == GATE_CLOSED || this == GATE_OPEN;
    }

    /**
     * True if this tile blocks the player and can be opened.
     *
     * <p>These are the tiles the player can unlock: a door with the right
     * key, or a gate whose switch has been flipped.
     */
    public boolean isLocked() {
        return this == DOOR_CLOSED || this == GATE_CLOSED;
    }
}
