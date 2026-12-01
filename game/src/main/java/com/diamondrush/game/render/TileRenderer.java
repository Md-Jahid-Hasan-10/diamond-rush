package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.diamondrush.core.entities.SpikeTrap;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.StageGeometry;
import com.diamondrush.core.model.Tile;

import java.util.Collections;
import java.util.List;
import java.util.Map;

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
     * @param doorColours the colour of each door, keyed by position, or null
     *                    when the stage has no doors
     * @param spikeTraps the timed spikes and what phase they are in, or null
     *                   when the stage has none
     */
    public void draw(SpriteBatch batch, Grid grid, StageGeometry geometry,
                     Map<Pos, String> doorColours, List<SpikeTrap> spikeTraps) {
        draw(batch, grid, geometry, doorColours, spikeTraps, false);
    }

    /**
     * Draws the whole grid, and says whether the exit is sealed.
     *
     * <p>A sealed exit is drawn shut - a barred door rather than a glowing
     * doorway. The player needs to be able to see that the way out is
     * blocked, otherwise walking onto it would be a mystery.
     *
     * @param exitSealed true when the exit is shut, which is the case in a
     *                   boss stage until the boss is dead
     */
    public void draw(SpriteBatch batch, Grid grid, StageGeometry geometry,
                     Map<Pos, String> doorColours, List<SpikeTrap> spikeTraps,
                     boolean exitSealed) {
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Pos pos = new Pos(x, y);
                Tile tile = grid.tileAt(pos);
                String doorColour = doorColours == null ? null : doorColours.get(pos);
                SpikeTrap trap = trapAt(spikeTraps, pos);
                drawTile(batch, tile, geometry.worldX(x), geometry.worldY(y),
                        doorColour, trap, exitSealed);
            }
        }
    }

    /**
     * Draws the whole grid, with no door colours and no timed spikes.
     *
     * <p>Used by tests and by anything that only wants the plain look.
     */
    public void draw(SpriteBatch batch, Grid grid, StageGeometry geometry) {
        draw(batch, grid, geometry, null, null, false);
    }

    /** The timed spike on a tile, or null if there is none there. */
    private static SpikeTrap trapAt(List<SpikeTrap> traps, Pos pos) {
        if (traps == null) {
            return null;
        }
        for (SpikeTrap trap : traps) {
            if (trap.position().equals(pos)) {
                return trap;
            }
        }
        return null;
    }

    /**
     * Draws a single tile with its bottom-left corner at the given point.
     *
     * <p>The grid uses {@code y = 0} at the top, but the world uses
     * {@code y = 0} at the bottom, so the row is flipped here.
     *
     * @param doorColour the colour name of the door at this tile, or null if
     *                   this tile is not a door
     * @param trap the timed spike on this tile, or null if there is none
     */
    public void drawTile(SpriteBatch batch, Tile tile, float x, float bottomY,
                         String doorColour, SpikeTrap trap) {
        drawTile(batch, tile, x, bottomY, doorColour, trap, false);
    }

    /**
     * Draws a single tile, saying whether the exit is sealed.
     *
     * @param exitSealed true when the exit is shut, which is the case in a
     *                   boss stage until the boss is dead
     */
    public void drawTile(SpriteBatch batch, Tile tile, float x, float bottomY,
                         String doorColour, SpikeTrap trap, boolean exitSealed) {
        float y = bottomY;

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

        // A door is drawn in the colour of the key that opens it, so the
        // player can see which key they need without reading the level file.
        if (tile.isDoor() && doorColour != null) {
            Color colour = Palette.toColor(KeyColours.colourOf(doorColour));
            // The door art is dark brown, so it is tinted towards the key
            // colour rather than replaced by it.
            batch.setColor(
                    0.45f + colour.r * 0.55f,
                    0.45f + colour.g * 0.55f,
                    0.45f + colour.b * 0.55f,
                    1f);
        }

        // A timed spike is drawn in whatever state it is in. A spike that is
        // down is just a hole in the floor with the points hidden, a spike
        // that is warning flashes, and a spike that is out stands proud of
        // the floor.
        if (tile == Tile.SPIKES_TIMED && trap != null) {
            drawTimedSpike(batch, trap, x, y);
            batch.setColor(1f, 1f, 1f, 1f);
            return;
        }

        // The exit glows, so the player can find the way out of a stage from
        // the other side of the room. A sealed exit does not glow: it is
        // shut, and it looks shut.
        if (tile == Tile.EXIT) {
            if (exitSealed) {
                Color sealed = Palette.toColor(Palette.DANGER);
                batch.setColor(sealed.r, sealed.g, sealed.b, 0.20f);
                batch.draw(assets.solid(0xFFFFFFFF),
                        x - tileSize * 0.15f, y - tileSize * 0.15f,
                        tileSize * 1.3f, tileSize * 1.3f);
                batch.setColor(1f, 1f, 1f, 1f);
            } else {
                Color glow = Palette.toColor(Palette.ACCENT);
                batch.setColor(glow.r, glow.g, glow.b, 0.25f);
                batch.draw(assets.solid(0xFFFFFFFF),
                        x - tileSize * 0.15f, y - tileSize * 0.15f,
                        tileSize * 1.3f, tileSize * 1.3f);
                batch.setColor(1f, 1f, 1f, 1f);
            }
        }

        Texture texture = textureFor(tile, exitSealed);
        if (texture == null) {
            return;
        }
        batch.draw(texture, x, y, tileSize, tileSize);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Draws a timed spike in the state it is in.
     *
     * <p>The spike is drawn three different ways:
     *
     * <ul>
     *   <li><b>Down</b>: only the socket in the floor is visible.</li>
     *   <li><b>Warning</b>: the socket is lit up with a yellow flash that
     *       pulses faster as the spikes get closer, and the points are
     *       creeping up out of the floor.</li>
     *   <li><b>Out</b>: the spikes are up and ready to kill.</li>
     * </ul>
     */
    private void drawTimedSpike(SpriteBatch batch, SpikeTrap trap, float x, float y) {
        switch (trap.phase()) {
            case DOWN -> {
                // The spikes are in the floor. Only the socket is visible.
                batch.draw(assets.pit(), x, y, tileSize, tileSize);
            }
            case WARNING -> {
                // The socket in the floor.
                batch.draw(assets.pit(), x, y, tileSize, tileSize);

                float progress = trap.warningProgress();

                // The flash over the socket. It pulses faster and faster as
                // the spikes get closer, which is what tells the player to
                // hurry.
                float pulse = (float) Math.abs(Math.sin(progress * Math.PI * 6f));
                Color warning = Palette.toColor(Palette.SPIKE_WARNING);
                batch.setColor(warning.r, warning.g, warning.b,
                        0.30f + 0.50f * progress * pulse);
                batch.draw(assets.solid(0xFFFFFFFF), x, y, tileSize, tileSize);
                batch.setColor(1f, 1f, 1f, 1f);

                // The points creep up out of the floor as the warning goes
                // on. The texture is drawn shorter, so only the bottom of
                // the spikes shows at first.
                float rise = tileSize * (0.35f + 0.65f * progress);
                batch.draw(assets.spikeWarning(), x, y, tileSize, rise);
            }
            case OUT -> {
                // The spikes are up and ready to kill.
                batch.draw(assets.spike(), x, y, tileSize, tileSize);
            }
        }
    }

    /**
     * Draws a single tile with no door colour and no timed spike.
     */
    public void drawTile(SpriteBatch batch, Tile tile, float x, float bottomY) {
        drawTile(batch, tile, x, bottomY, null, null);
    }

    /**
     * Draws a single tile with a door colour but no timed spike.
     */
    public void drawTile(SpriteBatch batch, Tile tile, float x, float bottomY,
                         String doorColour) {
        drawTile(batch, tile, x, bottomY, doorColour, null);
    }

    /** The texture that represents a tile, or null if the tile has no art yet. */
    private Texture textureFor(Tile tile) {
        return textureFor(tile, false);
    }

    /**
     * The texture that represents a tile.
     *
     * @param exitSealed true when the exit is shut, so the exit is drawn
     *                   barred rather than glowing
     */
    private Texture textureFor(Tile tile, boolean exitSealed) {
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
            case EXIT:
                return exitSealed ? assets.exitSealed() : assets.exit();
            default:
                // Floor and anything else without its own art falls back to
                // the plain floor texture.
                return assets.stoneFloor();
        }
    }
}
