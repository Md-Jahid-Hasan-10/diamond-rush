package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;

/**
 * The player character.
 *
 * <p>Movement is tile to tile. When the player asks to move, we do not move
 * them straight away: we start a step, and the step takes
 * {@link GameConfig#STEP_TICKS} ticks to finish. That is what makes the
 * movement feel deliberate rather than twitchy, and it gives the renderer
 * something to interpolate between.
 *
 * <p>The two positions, {@link #position()} and {@link #previousPosition()},
 * are what the renderer interpolates between to make the movement look
 * smooth. The rules only ever see whole tiles.
 */
public final class Player {

    private Pos position;
    private Pos previousPosition;
    private Direction facing = Direction.DOWN;

    /** Ticks left in the current step. Zero when standing still. */
    private int stepTicksRemaining;

    /** The direction the current step is heading in. */
    private Direction stepDirection;

    public Player(Pos start) {
        this.position = start;
        this.previousPosition = start;
    }

    /** The tile the player is standing on. */
    public Pos position() {
        return position;
    }

    /**
     * The tile the player was standing on before the current step.
     *
     * <p>Equal to {@link #position()} when the player is not moving.
     */
    public Pos previousPosition() {
        return previousPosition;
    }

    /** Which way the player is looking. */
    public Direction facing() {
        return facing;
    }

    /** True while the player is part way through a step. */
    public boolean isMoving() {
        return stepTicksRemaining > 0;
    }

    /** How far through the current step the player is, from 0 to 1. */
    public float stepProgress() {
        if (stepTicksRemaining <= 0) {
            return 1f;
        }
        int elapsed = GameConfig.STEP_TICKS - stepTicksRemaining;
        return Math.min(1f, elapsed / (float) GameConfig.STEP_TICKS);
    }

    /**
     * Tries to start a step in the given direction.
     *
     * <p>This does nothing if the player is already stepping, or if the tile
     * in that direction is not walkable. Turning to face a wall is allowed
     * even when the step does not happen, because the player should be able
     * to look at things they cannot reach.
     *
     * @return true if a step was started
     */
    public boolean tryMove(Direction direction, Grid grid) {
        if (isMoving()) {
            return false;
        }
        facing = direction;

        Pos target = position.offset(direction);
        if (!grid.isWalkable(target)) {
            return false;
        }

        previousPosition = position;
        position = target;
        stepDirection = direction;
        stepTicksRemaining = GameConfig.STEP_TICKS;
        return true;
    }

    /**
     * Advances the current step by one tick.
     *
     * <p>Called once per game tick. When the step finishes, the player is
     * standing still again and can start a new one.
     */
    public void tick() {
        if (stepTicksRemaining > 0) {
            stepTicksRemaining--;
            if (stepTicksRemaining == 0) {
                // The step is done. The previous position becomes the current
                // one so the renderer does not keep drawing a stale lerp.
                previousPosition = position;
            }
        }
    }

    /**
     * The direction the current step is heading in.
     *
     * @return the step direction, or the facing direction when standing still
     */
    public Direction stepDirection() {
        return stepDirection != null ? stepDirection : facing;
    }

    /** Places the player at a new position, without any step in progress. */
    public void teleportTo(Pos newPosition) {
        this.position = newPosition;
        this.previousPosition = newPosition;
        this.stepTicksRemaining = 0;
        this.stepDirection = null;
    }

    /**
     * Turns the player to face a direction without moving.
     *
     * <p>Used by the hammer, so the player can swing at a wall they are
     * standing next to.
     */
    public void face(Direction direction) {
        this.facing = direction;
    }

    @Override
    public String toString() {
        return "Player at " + position + " facing " + facing;
    }
}
