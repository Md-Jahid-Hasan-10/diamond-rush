package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Boulder;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.entities.Snake;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.StageGeometry;
import com.diamondrush.core.state.StageState;

import java.util.List;
import java.util.Map;

/**
 * Draws the things that sit on top of the tiles: boulders, and anything else
 * that moves around the stage.
 *
 * <p>Boulders are drawn with the same interpolation trick as the player, so
 * they roll from one tile to the next instead of jumping. A boulder that is
 * moving leans slightly in the direction it is travelling, which makes the
 * roll read as a roll.
 */
public final class EntityRenderer {

    private final Assets assets;
    private final float tileSize;

    public EntityRenderer(Assets assets, float tileSize) {
        this.assets = assets;
        this.tileSize = tileSize;
    }

    /**
     * Draws the boulders.
     *
     * @param alpha how far through the current tick we are, from 0 to 1
     */
    public void drawBoulders(SpriteBatch batch, List<Boulder> boulders,
                             StageGeometry geometry, float alpha) {
        for (Boulder boulder : boulders) {
            drawBoulder(batch, boulder, geometry, alpha);
        }
    }

    private void drawBoulder(SpriteBatch batch, Boulder boulder,
                             StageGeometry geometry, float alpha) {
        Pos previous = boulder.previousPosition();
        Pos current = boulder.position();

        float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
        float tileY = Interpolation.linear.apply(previous.y(), current.y(), alpha);

        float x = geometry.worldX((int) Math.round(tileX));
        float y = geometry.worldY(tileY);

        // The boulder is drawn a little larger than its tile, so it sits in
        // the gap between the flagstones rather than floating on them.
        float size = tileSize * 1.08f;
        float offset = (tileSize - size) * 0.5f;

        // A shadow on the floor, offset down and to the right because the
        // light in the game comes from the top left.
        Color shadow = Palette.toColor(Palette.shade(Palette.PIT, 1.6f));
        batch.setColor(shadow.r, shadow.g, shadow.b, 0.45f);
        batch.draw(assets.solid(0xFFFFFFFF),
                x + offset + tileSize * 0.16f, y + offset + tileSize * 0.04f,
                size * 0.78f, size * 0.16f);
        batch.setColor(1f, 1f, 1f, 1f);

        batch.draw(assets.boulder(), x + offset, y + offset, size, size);
    }

    // ---------------------------------------------------------------------
    // Snakes and the hammer
    // ---------------------------------------------------------------------

    /**
     * Draws the snakes.
     *
     * <p>A snake slides along its path using the same interpolation trick as
     * the player, so it never jumps from one tile to the next. It also
     * squashes slightly in the direction it is travelling, which makes the
     * movement read as a slither rather than a slide.
     *
     * @param alpha how far through the current tick we are, from 0 to 1
     */
    public void drawSnakes(SpriteBatch batch, List<Snake> snakes,
                           StageGeometry geometry, float alpha) {
        for (Snake snake : snakes) {
            drawSnake(batch, snake, geometry, alpha);
        }
    }

    private void drawSnake(SpriteBatch batch, Snake snake,
                           StageGeometry geometry, float alpha) {
        Pos previous = snake.previousPosition();
        Pos current = snake.position();

        float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
        float tileY = Interpolation.linear.apply(previous.y(), current.y(), alpha);

        float x = geometry.worldX((int) Math.round(tileX));
        float y = geometry.worldY(tileY);

        // A shadow on the floor, like the boulder has.
        Color shadow = Palette.toColor(Palette.shade(Palette.PIT, 1.6f));
        batch.setColor(shadow.r, shadow.g, shadow.b, 0.4f);
        batch.draw(assets.solid(0xFFFFFFFF),
                x + tileSize * 0.18f, y + tileSize * 0.06f,
                tileSize * 0.64f, tileSize * 0.14f);
        batch.setColor(1f, 1f, 1f, 1f);

        // The snake stretches a little along the direction it is travelling,
        // which makes the slither read as a slither.
        boolean moving = !previous.equals(current);
        float stretch = moving ? 1.12f : 1f;
        float squash = moving ? 0.92f : 1f;

        float width = tileSize * stretch;
        float height = tileSize * squash;
        float offsetX = (tileSize - width) * 0.5f;
        float offsetY = (tileSize - height) * 0.5f;

        // A green glow, so the player can tell a snake from a boulder at a
        // glance even in a dark room.
        Color glow = Palette.toColor(Palette.SNAKE);
        batch.setColor(glow.r, glow.g, glow.b, 0.20f);
        batch.draw(assets.solid(0xFFFFFFFF),
                x + tileSize * 0.06f, y + tileSize * 0.06f,
                tileSize * 0.88f, tileSize * 0.88f);
        batch.setColor(1f, 1f, 1f, 1f);

        batch.draw(assets.snake(), x + offsetX, y + offsetY, width, height);
    }

    /**
     * Draws the hammer lying on the floor.
     *
     * <p>Once the player has picked it up there is nothing here to draw, so
     * this does nothing then.
     */
    public void drawHammerOnFloor(SpriteBatch batch, StageState state,
                                  StageGeometry geometry) {
        Pos pos = state.hammerOnFloor();
        if (pos == null) {
            return;
        }
        float x = geometry.worldX(pos.x());
        float y = geometry.worldY(pos.y());

        // A glow, so the hammer stands out from the floor.
        Color glow = Palette.toColor(Palette.HAMMER);
        batch.setColor(glow.r, glow.g, glow.b, 0.24f);
        batch.draw(assets.solid(0xFFFFFFFF),
                x + tileSize * 0.10f, y + tileSize * 0.10f,
                tileSize * 0.80f, tileSize * 0.80f);
        batch.setColor(1f, 1f, 1f, 1f);

        batch.draw(assets.hammer(), x, y, tileSize, tileSize);
    }

    /**
     * Draws the arc of a hammer swing.
     *
     * <p>The arc is drawn in the tile the player is facing. It fades out as
     * it ages, so the swing reads as a quick flick rather than a permanent
     * marker.
     *
     * @param progress how far through the swing we are, from 0 to 1
     */
    public void drawSwing(SpriteBatch batch, Pos target, Direction direction,
                          StageGeometry geometry, float progress) {
        if (target == null) {
            return;
        }
        float x = geometry.worldX(target.x());
        float y = geometry.worldY(target.y());

        // The arc fades as the swing finishes, and grows a little as it
        // reaches its peak.
        float fade = 1f - progress;
        float size = tileSize * (0.55f + progress * 0.45f);

        Color swing = Palette.toColor(Palette.TEXT_GOLD);
        batch.setColor(swing.r, swing.g, swing.b, 0.45f * fade);

        // A wedge of light in the direction the player is facing.
        float width = direction.isHorizontal() ? size : size * 0.55f;
        float height = direction.isHorizontal() ? size * 0.55f : size;
        float offsetX = (tileSize - width) * 0.5f;
        float offsetY = (tileSize - height) * 0.5f;
        batch.draw(assets.solid(0xFFFFFFFF),
                x + offsetX, y + offsetY, width, height);

        batch.setColor(1f, 1f, 1f, 1f);
    }

    // ---------------------------------------------------------------------
    // The boss
    // ---------------------------------------------------------------------

    /**
     * Draws the boss.
     *
     * <p>The boss is bigger than a tile, so it is drawn overlapping its
     * neighbours. That is deliberate: it makes the boss look like it is
     * crowding the room, and it makes the tile it is standing on obvious.
     *
     * <p>The boss slides along its route with the same interpolation the
     * player and the snakes use, so it never jumps from one tile to the
     * next.
     *
     * <p>While the boss is closed it is drawn in its cold stone colours.
     * While it is open the core glows, and the glow pulses as the window
     * closes, so the player can see how long they have left.
     */
    public void drawBoss(SpriteBatch batch, Boss boss, StageGeometry geometry,
                         float alpha) {
        if (boss == null || boss.isDefeated()) {
            return;
        }

        Pos previous = boss.previousPosition();
        Pos current = boss.position();

        float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
        float tileY = Interpolation.linear.apply(previous.y(), current.y(), alpha);

        float x = geometry.worldX((int) Math.round(tileX));
        float y = geometry.worldY(tileY);

        // The boss overhangs its tile, so it reads as something too big for
        // the room.
        float size = tileSize * 1.45f;
        float offset = (tileSize - size) * 0.5f;

        // A shadow, like the boulder has.
        Color shadow = Palette.toColor(Palette.shade(Palette.PIT, 1.6f));
        batch.setColor(shadow.r, shadow.g, shadow.b, 0.45f);
        batch.draw(assets.solid(0xFFFFFFFF),
                x + offset + tileSize * 0.22f, y + offset + tileSize * 0.06f,
                size * 0.72f, size * 0.16f);
        batch.setColor(1f, 1f, 1f, 1f);

        boolean open = boss.isVulnerable();

        if (open) {
            // A glow in the core's colour, brightening as the window closes.
            // The player gets a warning that the window is nearly over.
            float closing = boss.vulnerableProgress();
            Color glow = Palette.toColor(Palette.BOSS_CORE);
            float alphaGlow = 0.25f + closing * 0.35f;
            batch.setColor(glow.r, glow.g, glow.b, alphaGlow);
            float glowSize = size * (1.05f + closing * 0.15f);
            batch.draw(assets.solid(0xFFFFFFFF),
                    x + (tileSize - glowSize) * 0.5f, y + (tileSize - glowSize) * 0.5f,
                    glowSize, glowSize);
            batch.setColor(1f, 1f, 1f, 1f);
        }

        batch.draw(open ? assets.bossOpen() : assets.boss(),
                x + offset, y + offset, size, size);
    }

    // ---------------------------------------------------------------------
    // Keys, doors, switches and gates
    // ---------------------------------------------------------------------

    /**
     * Draws the keys still lying on the floor.
     *
     * <p>Each key is tinted with its own colour, so a red key looks red and
     * a blue key looks blue. The key art is a single gold shape, and the
     * tint does the colouring, which means the shape only has to be drawn
     * once.
     */
    public void drawKeys(SpriteBatch batch, Map<String, Pos> keysOnFloor,
                         StageGeometry geometry) {
        for (Map.Entry<String, Pos> entry : keysOnFloor.entrySet()) {
            Pos pos = entry.getValue();
            float x = geometry.worldX(pos.x());
            float y = geometry.worldY(pos.y());

            // A soft glow in the key's own colour, so the player can spot
            // it from across the room.
            Color glow = Palette.toColor(KeyColours.colourOf(entry.getKey()));
            batch.setColor(glow.r, glow.g, glow.b, 0.25f);
            batch.draw(assets.solid(0xFFFFFFFF),
                    x + GameConfig.TILE_SIZE * 0.14f, y + GameConfig.TILE_SIZE * 0.14f,
                    GameConfig.TILE_SIZE * 0.72f, GameConfig.TILE_SIZE * 0.72f);
            batch.setColor(1f, 1f, 1f, 1f);

            batch.setColor(glow.r, glow.g, glow.b, 1f);
            batch.draw(assets.key(), x, y, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
            batch.setColor(1f, 1f, 1f, 1f);
        }
    }

    /**
     * Draws the switches, and the gates they open.
     *
     * <p>A switch that is on is drawn brighter and gets a glow, so the
     * player can tell at a glance that it has been flipped and does not
     * need to go back to it.
     */
    public void drawSwitchesAndGates(SpriteBatch batch, StageState state,
                                     StageGeometry geometry) {
        for (Map.Entry<String, Pos> entry : state.stage().switches().entrySet()) {
            Pos pos = entry.getValue();
            float x = geometry.worldX(pos.x());
            float y = geometry.worldY(pos.y());

            if (state.isSwitchOn(entry.getKey())) {
                // A lit switch glows in the accent colour.
                Color glow = Palette.toColor(Palette.ACCENT);
                batch.setColor(glow.r, glow.g, glow.b, 0.30f);
                batch.draw(assets.solid(0xFFFFFFFF),
                        x + GameConfig.TILE_SIZE * 0.08f, y + GameConfig.TILE_SIZE * 0.08f,
                        GameConfig.TILE_SIZE * 0.84f, GameConfig.TILE_SIZE * 0.84f);
                batch.setColor(1f, 1f, 1f, 1f);
            }

            batch.draw(assets.switchLever(), x, y,
                    GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        }
    }

    /**
     * Draws the gates.
     *
     * <p>An open gate is drawn faintly, so it still reads as a doorway but
     * does not look like a wall you cannot pass.
     */
    public void drawGates(SpriteBatch batch, StageState state,
                          StageGeometry geometry) {
        for (Map.Entry<String, Pos> entry : state.stage().gates().entrySet()) {
            Pos pos = entry.getValue();
            float x = geometry.worldX(pos.x());
            float y = geometry.worldY(pos.y());

            if (state.isGateOpen(entry.getKey())) {
                // An open gate is faded back so the player can see through it.
                batch.setColor(1f, 1f, 1f, 0.35f);
            } else {
                batch.setColor(1f, 1f, 1f, 1f);
            }
            batch.draw(assets.gate(), x, y, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
            batch.setColor(1f, 1f, 1f, 1f);
        }
    }

    // ---------------------------------------------------------------------
    // Checkpoints
    // ---------------------------------------------------------------------

    /**
     * Draws the checkpoints.
     *
     * <p>A checkpoint the player has reached is drawn lit, with a warm glow
     * around it. One they have not reached is drawn cold. The difference has
     * to be obvious at a glance, because the player needs to know at a
     * moment's notice whether a death will cost them the run.
     */
    public void drawCheckpoints(SpriteBatch batch, StageState state,
                                StageGeometry geometry) {
        for (Pos pos : state.stage().checkpoints()) {
            float x = geometry.worldX(pos.x());
            float y = geometry.worldY(pos.y());

            if (state.activatedCheckpoints().contains(pos)) {
                // A lit checkpoint glows in the brazier's own colour.
                Color glow = Palette.toColor(Palette.TORCH);
                batch.setColor(glow.r, glow.g, glow.b, 0.30f);
                batch.draw(assets.solid(0xFFFFFFFF),
                        x + GameConfig.TILE_SIZE * 0.08f,
                        y + GameConfig.TILE_SIZE * 0.08f,
                        GameConfig.TILE_SIZE * 0.84f, GameConfig.TILE_SIZE * 0.84f);
                batch.setColor(1f, 1f, 1f, 1f);

                batch.draw(assets.checkpointActive(), x, y,
                        GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
            } else {
                // An unlit one is drawn faded, so it reads as "not yet".
                batch.setColor(1f, 1f, 1f, 0.65f);
                batch.draw(assets.checkpoint(), x, y,
                        GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
                batch.setColor(1f, 1f, 1f, 1f);
            }
        }
    }
}
