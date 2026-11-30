package com.diamondrush.core.model;

/**
 * Converts between grid positions and world positions.
 *
 * <p>There are two coordinate systems in the game and they do not agree:
 *
 * <ul>
 *   <li><b>The grid</b> counts rows from the top, so row 0 is the top of the
 *       stage and row {@code height - 1} is the bottom.</li>
 *   <li><b>The world</b> counts upwards from the bottom, so y = 0 is the
 *       bottom of the stage.</li>
 * </ul>
 *
 * <p>Mixing the two up is the classic bug in a tile game - the player ends up
 * mirrored, and it is very hard to spot by eye. So the conversion lives here,
 * in {@code core}, where it can be unit tested, rather than being scattered
 * through the renderers.
 */
public final class StageGeometry {

    private final int widthTiles;
    private final int heightTiles;
    private final float tileSize;

    public StageGeometry(int widthTiles, int heightTiles, float tileSize) {
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
        this.tileSize = tileSize;
    }

    /** Builds the geometry that matches a grid. */
    public static StageGeometry of(Grid grid, float tileSize) {
        return new StageGeometry(grid.width(), grid.height(), tileSize);
    }

    public int widthTiles() {
        return widthTiles;
    }

    public int heightTiles() {
        return heightTiles;
    }

    public float tileSize() {
        return tileSize;
    }

    /** The width of the stage in world units. */
    public float worldWidth() {
        return widthTiles * tileSize;
    }

    /** The height of the stage in world units. */
    public float worldHeight() {
        return heightTiles * tileSize;
    }

    /**
     * The world x of a grid column.
     *
     * @return the left edge of the column
     */
    public float worldX(int column) {
        return column * tileSize;
    }

    /**
     * The world y of a grid row.
     *
     * @return the bottom edge of the row
     */
    public float worldY(int row) {
        return (heightTiles - 1 - row) * tileSize;
    }

    /**
     * The world y of a fractional grid row.
     *
     * <p>The renderer interpolates between two rows, so it needs the world
     * position of a row that is a third of the way between two tiles.
     */
    public float worldY(float row) {
        return (heightTiles - 1 - row) * tileSize;
    }

    /**
     * The world x of the centre of a grid column.
     */
    public float centerX(int column) {
        return worldX(column) + tileSize * 0.5f;
    }

    /**
     * The world y of the centre of a grid row.
     */
    public float centerY(int row) {
        return worldY(row) + tileSize * 0.5f;
    }

    /**
     * The grid row that contains a world y.
     *
     * <p>Useful for working out which tile the player is standing on when
     * the position is somewhere between two rows.
     */
    public int rowAt(float worldY) {
        int row = heightTiles - 1 - (int) Math.floor(worldY / tileSize);
        return Math.max(0, Math.min(heightTiles - 1, row));
    }

    /**
     * The grid column that contains a world x.
     */
    public int columnAt(float worldX) {
        int column = (int) Math.floor(worldX / tileSize);
        return Math.max(0, Math.min(widthTiles - 1, column));
    }
}
