package com.diamondrush.core.entities;

import com.diamondrush.core.model.Pos;

/**
 * A boulder sitting on the stage.
 *
 * <p>Boulders are pushed by walking into them. They cannot be pulled, and they
 * cannot be pushed into a wall or into another boulder.
 *
 * <p>Like the player, a boulder keeps both its current and its previous
 * position so the renderer can slide it from one tile to the next instead of
 * teleporting it.
 */
public final class Boulder {

    private Pos position;
    private Pos previousPosition;

    /** Ticks left in the current move. Zero when the boulder is at rest. */
    private int moveTicksRemaining;

    public Boulder(Pos position) {
        this.position = position;
        this.previousPosition = position;
    }

    /** The tile the boulder is on right now. */
    public Pos position() {
        return position;
    }

    /** The tile the boulder was on before the current move. */
    public Pos previousPosition() {
        return previousPosition;
    }

    /** True while the boulder is part way through a move. */
    public boolean isMoving() {
        return moveTicksRemaining > 0;
    }

    /**
     * Starts the boulder moving to a new tile.
     *
     * <p>The rules have already decided that the move is allowed; this only
     * records it and starts the animation.
     */
    public void moveTo(Pos target) {
        previousPosition = position;
        position = target;
        moveTicksRemaining = com.diamondrush.core.GameConfig.BOULDER_MOVE_TICKS;
    }

    /** Advances the move by one tick. */
    public void tick() {
        if (moveTicksRemaining > 0) {
            moveTicksRemaining--;
            if (moveTicksRemaining == 0) {
                previousPosition = position;
            }
        }
    }

    /** Places the boulder without any animation. */
    public void teleportTo(Pos newPosition) {
        this.position = newPosition;
        this.previousPosition = newPosition;
        this.moveTicksRemaining = 0;
    }

    @Override
    public String toString() {
        return "Boulder at " + position;
    }
}
