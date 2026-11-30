package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.SnakeSpec;
import com.diamondrush.core.model.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A snake patrolling a fixed path.
 *
 * <p>The snake walks the path one tile at a time. It has two kinds of path:
 *
 * <ul>
 *   <li>A <b>looping</b> path, where the last tile connects back to the
 *       first. The snake walks the same way round forever.</li>
 *   <li>An <b>open</b> path. The snake walks to the end, then turns around
 *       and walks back again.</li>
 * </ul>
 *
 * <p>Like the player and the boulders, the snake keeps both its current and
 * its previous position, so the renderer can slide it from one tile to the
 * next rather than teleporting it.
 */
public final class Snake {

    private final List<Pos> path;

    /** True if the path loops back to the start. */
    private final boolean loops;

    /** Which tile of the path the snake is on. */
    private int index;

    /**
     * Which way along the path the snake is walking.
     *
     * <p>Only an open path uses this: it is what makes the snake turn around
     * at the ends.
     */
    private int direction = 1;

    private Pos position;
    private Pos previousPosition;

    /**
     * Which snake of the stage this one is.
     *
     * <p>The number never changes, even after the snake is killed and the
     * list of live snakes shrinks. That is what lets a checkpoint snapshot
     * record <i>which</i> snakes were alive and where, rather than just how
     * many there were.
     */
    private final int identity;

    /**
     * Ticks left in the current slide.
     *
     * <p>The snake slides from one tile to the next over this many ticks,
     * exactly like a boulder. When the count runs out the snake arrives on
     * the next tile of its path, and the slide for the tile after that
     * starts straight away.
     */
    private int moveTicksRemaining;

    public Snake(SnakeSpec spec) {
        this(spec, 0);
    }

    public Snake(SnakeSpec spec, int identity) {
        this.identity = identity;
        this.path = new ArrayList<>(spec.path());
        this.loops = spec.loops();
        // A snake always needs at least one tile to stand on.
        if (this.path.isEmpty()) {
            this.path.add(spec.start());
        }
        this.position = this.path.get(0);
        this.previousPosition = this.position;
        // The snake sits on its starting tile for a whole slide before it
        // sets off, so it does not hop off on the very first tick.
        this.moveTicksRemaining = GameConfig.SNAKE_MOVE_TICKS;
    }

    /** Which snake of the stage this one is. */
    public int identity() {
        return identity;
    }

    /** The tile the snake is on right now. */
    public Pos position() {
        return position;
    }

    /** The tile the snake was on before the current step. */
    public Pos previousPosition() {
        return previousPosition;
    }

    /** The tiles the snake walks along, in order. */
    public List<Pos> path() {
        return Collections.unmodifiableList(path);
    }

    /** True if the snake's path loops back to the start. */
    public boolean loops() {
        return loops;
    }

    /**
     * Which tile of the path the snake is on.
     *
     * <p>The checkpoint snapshot records this, so a restored snake carries on
     * from the same place in its patrol rather than starting its walk again.
     */
    public int pathIndex() {
        return index;
    }

    /**
     * Ticks left before the snake takes its next step.
     *
     * <p>One means the snake steps on the next tick.
     */
    public int ticksUntilNextMove() {
        return moveTicksRemaining;
    }

    /**
     * True while the snake is between two tiles.
     *
     * <p>The snake steps from one tile to the next instantly, but the
     * renderer slides it across, so for the tick after a step the snake is
     * still travelling. This is true for exactly that tick.
     */
    public boolean isMoving() {
        return !previousPosition.equals(position);
    }

    /**
     * How far through the current step the snake is, from 0 to 1.
     *
     * <p>Zero while the snake is sliding towards its next tile, and one once
     * it has arrived. The renderer uses this to stretch the snake along the
     * direction it is travelling.
     */
    public float stepProgress() {
        return isMoving() ? 0f : 1f;
    }

    /**
     * Advances the snake by one tick.
     *
     * <p>The snake takes one step along its path every
     * {@link GameConfig#SNAKE_MOVE_TICKS} ticks, the same way a boulder
     * takes {@link GameConfig#BOULDER_MOVE_TICKS} ticks to roll.
     *
     * <p>The step itself is instant, exactly like the player's and the
     * boulder's. The renderer slides the snake from one tile to the next by
     * interpolating between {@link #previousPosition()} and
     * {@link #position()}, so it never jumps.
     */
    public void tick() {
        if (moveTicksRemaining <= 0) {
            return;
        }
        moveTicksRemaining--;
        if (moveTicksRemaining == 0) {
            // It is time to move on to the next tile of the path.
            advance();
        }
    }

    /** Moves the snake on to the next tile of its path. */
    private void advance() {
        int next = index + direction;

        if (loops) {
            // The path is a ring, so wrapping round is a normal step.
            next = Math.floorMod(next, path.size());
        } else if (next < 0 || next >= path.size()) {
            // The end of an open path. The snake turns around and walks back
            // the way it came.
            direction = -direction;
            next = index + direction;
            if (next < 0 || next >= path.size()) {
                // A path of a single tile. The snake has nowhere to go, so
                // it stays where it is.
                moveTicksRemaining = GameConfig.SNAKE_MOVE_TICKS;
                return;
            }
        }

        index = next;
        previousPosition = position;
        position = path.get(index);
        // The step timer is at zero, so the snake starts counting down to
        // its next step straight away.
        moveTicksRemaining = GameConfig.SNAKE_MOVE_TICKS;
    }
    /**
     * Puts the snake on a particular tile of its path.
     *
     * <p>Used by the tests to move a snake into place, and by the checkpoint
     * snapshot to put a snake back where it was.
     */
    public void teleportTo(Pos target) {
        int found = path.indexOf(target);
        if (found >= 0) {
            index = found;
            position = target;
        }
        previousPosition = position;
        // The snake carries on walking from here, so it gets a whole move
        // before it sets off again.
        moveTicksRemaining = GameConfig.SNAKE_MOVE_TICKS;
    }

    /**
     * Puts the snake back on a particular tile of its path.
     *
     * <p>The checkpoint snapshot records the path index as well as the
     * position, because the index is what says where in the patrol the snake
     * was, and that is what decides which way it walks next.
     */
    public void restoreTo(int pathIndex, Pos target) {
        if (pathIndex >= 0 && pathIndex < path.size()) {
            index = pathIndex;
            position = target;
        }
        previousPosition = position;
        // The snake waits a whole move before it sets off, just as it did
        // when the stage began. Otherwise it would hop off on the very next
        // tick, and the player would be caught by a snake that had not
        // really moved yet.
        moveTicksRemaining = GameConfig.SNAKE_MOVE_TICKS;
    }

    @Override
    public String toString() {
        return "Snake at " + position + " on path " + path;
    }
}
