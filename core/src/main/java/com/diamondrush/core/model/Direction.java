package com.diamondrush.core.model;

/**
 * The four directions the player and other characters can face.
 *
 * <p>Having facing as a single value rather than a pair of booleans keeps the
 * rules simple. It also lets us remember which way the player was looking,
 * which matters for the hammer: you swing at the tile you are facing.
 */
public enum Direction {

    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /** How much this direction moves you along the x axis. */
    public int dx() {
        return dx;
    }

    /** How much this direction moves you along the y axis. */
    public int dy() {
        return dy;
    }

    /** The direction pointing the other way. */
    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

    /** True if this direction is horizontal. */
    public boolean isHorizontal() {
        return dx != 0;
    }
}
