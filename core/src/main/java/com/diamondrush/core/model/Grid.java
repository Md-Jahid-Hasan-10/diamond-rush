package com.diamondrush.core.model;

/**
 * The grid of tiles that makes up a stage.
 *
 * <p>The grid is a plain two dimensional array of {@link Tile} values. It
 * knows nothing about graphics, sound or input, which is why it can be unit
 * tested without any of them.
 *
 * <p>The grid is mutable because the rules change it as the game is played:
 * a boulder fills a pit, a door opens, a spike comes out. The player position
 * is <i>not</i> stored in the grid - that lives in the {@code Player}, so
 * that the grid can be saved and restored for checkpoints.
 */
public final class Grid {

    private final int width;
    private final int height;
    private final Tile[] tiles;

    /**
     * Creates a grid filled with a single tile type.
     *
     * @param fill what every tile starts as, usually {@link Tile#WALL}
     */
    public Grid(int width, int height, Tile fill) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "Grid size must be positive, got " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.tiles = new Tile[width * height];
        java.util.Arrays.fill(tiles, fill);
    }

    /**
     * Creates a grid from a list of rows.
     *
     * @param rows one string per row, one character per tile
     * @param legend maps each character to a tile
     */
    public Grid(java.util.List<String> rows, java.util.Map<Character, Tile> legend) {
        this.height = rows.size();
        this.width = rows.isEmpty() ? 0 : rows.get(0).length();
        for (String row : rows) {
            if (row.length() != width) {
                throw new IllegalArgumentException(
                        "All rows must be the same length. Expected " + width + " but got " + row.length());
            }
        }
        this.tiles = new Tile[width * height];
        for (int y = 0; y < height; y++) {
            String row = rows.get(y);
            for (int x = 0; x < width; x++) {
                char c = row.charAt(x);
                Tile tile = legend.get(c);
                if (tile == null) {
                    throw new IllegalArgumentException(
                            "No tile defined for character '" + c + "' at " + x + "," + y);
                }
                tiles[index(x, y)] = tile;
            }
        }
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** True if the position is inside the grid. */
    public boolean contains(Pos pos) {
        return pos.x() >= 0 && pos.y() >= 0 && pos.x() < width && pos.y() < height;
    }

    /**
     * The tile at a position.
     *
     * @throws IllegalArgumentException if the position is off the grid
     */
    public Tile tileAt(Pos pos) {
        if (!contains(pos)) {
            throw new IllegalArgumentException("Position " + pos + " is outside the grid");
        }
        return tiles[index(pos.x(), pos.y())];
    }

    /** Changes the tile at a position. */
    public void setTile(Pos pos, Tile tile) {
        if (!contains(pos)) {
            throw new IllegalArgumentException("Position " + pos + " is outside the grid");
        }
        tiles[index(pos.x(), pos.y())] = tile;
    }

    /**
     * True if the player can stand on the tile at this position.
     *
     * <p>Positions outside the grid are not walkable, which keeps the player
     * inside the stage without needing a separate border check.
     */
    public boolean isWalkable(Pos pos) {
        return contains(pos) && tileAt(pos).isWalkable();
    }

    /** Makes a copy of this grid, so it can be changed without affecting the original. */
    public Grid copy() {
        Grid copy = new Grid(width, height, Tile.WALL);
        System.arraycopy(tiles, 0, copy.tiles, 0, tiles.length);
        return copy;
    }

    private int index(int x, int y) {
        return y * width + x;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sb.append(tileAt(new Pos(x, y)).name().charAt(0));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
