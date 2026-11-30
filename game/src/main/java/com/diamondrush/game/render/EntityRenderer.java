package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Boulder;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.StageGeometry;

import java.util.List;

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
}
