package com.diamondrush.core.model;

/**
 * A position on the grid.
 *
 * <p>Positions are immutable. When something moves, we make a new {@code Pos}
 * rather than changing the old one. That way we can safely hold on to a
 * position and be sure it will not change underneath us - which matters for
 * checkpoint snapshots, where we need to remember exactly where the player
 * was standing.
 *
 * <p>The grid uses {@code y = 0} at the TOP and increases downwards. That
 * matches how the levels are drawn as text, so a level file looks the same on
 * screen as it does in the editor.
 */
public final class Pos {

    private final int x;
    private final int y;

    public Pos(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    /** The position one tile to the left. */
    public Pos left() {
        return new Pos(x - 1, y);
    }

    /** The position one tile to the right. */
    public Pos right() {
        return new Pos(x + 1, y);
    }

    /** The position one tile above. */
    public Pos up() {
        return new Pos(x, y - 1);
    }

    /** The position one tile below. */
    public Pos down() {
        return new Pos(x, y + 1);
    }

    /** The position one tile in the given direction. */
    public Pos offset(Direction direction) {
        return switch (direction) {
            case LEFT -> left();
            case RIGHT -> right();
            case UP -> up();
            case DOWN -> down();
        };
    }

    /** How many tiles apart two positions are, counting both axes. */
    public int distanceTo(Pos other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    /** True if the two positions are the same tile. */
    public boolean equals(Pos other) {
        return other != null && x == other.x && y == other.y;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Pos)) {
            return false;
        }
        Pos other = (Pos) o;
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return x * 31 + y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
