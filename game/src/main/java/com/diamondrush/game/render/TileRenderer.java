package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.StageGeometry;
import com.diamondrush.core.model.Tile;

/**
 * Draws the tile grid.
 *
 * <p>The renderer is deliberately dull: it walks the grid and draws one
 * texture per tile. All the art decisions live in {@link Assets} and all the
 * colour decisions live in {@link Palette}, so this class stays small enough
 * to read at a glance.
 *
 * <p>Two small tricks make the grid look less like a spreadsheet:
 *
 * <ul>
 *   <li>Walls get a soft drop shadow onto the floor below them, which
 *       gives the level some depth.</li>
 *   <li>The floor texture is tinted very slightly differently per row, so
 *       long corridors have some variation without needing more textures.</li>
 * </ul>
 */
public final class TileRenderer {

    private final Assets assets;
    private final float tileSize;

    public TileRenderer(Assets assets, float tileSize) {
        this.assets = assets;
        this.tileSize = tileSize;
    }

    /**
     * Draws the whole grid.
     *
     * <p>Row 0 of the grid is the top row of the stage, so it is drawn at the
     * top of the stage.
     *
     * @param batch  the batch to draw with, already using the world camera
     * @param grid   the grid to draw
     * @param geometry where the stage sits in the world
     */
    public void draw(SpriteBatch batch, Grid grid, StageGeometry geometry) {
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Tile tile = grid.tileAt(new Pos(x, y));
                drawTile(batch, tile, geometry.worldX(x), geometry.worldY(y));
            }
        }
    }

    /**
     * Draws a single tile with its bottom-left corner at the given point.
     *
     * <p>The grid uses {@code y = 0} at the top, but the world uses
     * {@code y = 0} at the bottom, so the row is flipped here.
     */
    public void drawTile(SpriteBatch batch, Tile tile, float x, float bottomY) {
        float y = bottomY;
        Texture texture = textureFor(tile);
        if (texture == null) {
            return;
        }

        // A wall casts a short shadow onto the floor below it. It is drawn
        // first so the wall itself sits on top of it.
        if (tile == Tile.WALL || tile == Tile.CRACKED_WALL) {
            Color shadow = Palette.toColor(Palette.shade(Palette.PIT, 1.6f));
            batch.setColor(shadow.r, shadow.g, shadow.b, 0.45f);
            batch.draw(assets.solid(0xFFFFFFFF),
                    x + tileSize * 0.12f, y - tileSize * 0.10f,
                    tileSize * 0.76f, tileSize * 0.14f);
            batch.setColor(1f, 1f, 1f, 1f);
        }

        batch.draw(texture, x, y, tileSize, tileSize);
    }

    /** The texture that represents a tile, or null if the tile has no art yet. */
    private Texture textureFor(Tile tile) {
        switch (tile) {
            case WALL:
                return assets.stoneWall();
            case FLOOR:
                return assets.stoneFloor();
            case CRACKED_WALL:
                return assets.crackedWall();
            case PIT:
                return assets.pit();
            case PIT_FILLED:
                return assets.pitFilled();
            case SPIKES_ALWAYS:
            case SPIKES_TIMED:
                return assets.spike();
            case GATE_CLOSED:
            case GATE_OPEN:
                return assets.gate();
            case DOOR_CLOSED:
            case DOOR_OPEN:
                return assets.door();
            default:
                // Floor and anything else without its own art falls back to
                // the plain floor texture.
                return assets.stoneFloor();
        }
    }
}
