package com.diamondrush.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.game.render.Palette;

import java.util.function.Supplier;

/**
 * The boss's health bar.
 *
 * <p>A boss has to have a health bar, because the player needs to know how
 * close they are to winning. The bar sits at the top of the screen, in the
 * middle, where it is out of the way of the level but still easy to glance
 * at.
 *
 * <p>The bar is drawn rather than assembled from widgets, because a bar that
 * is a few pixels of drawn rectangle is easier to make look right than a
 * table of images. The bar is hidden entirely when there is no boss, so the
 * other levels are not cluttered by it.
 */
public final class BossBar extends Widget {

    /**
     * The white square the bar is painted with.
     *
     * <p>The bar is drawn by tinting one plain texture, so the bar needs
     * nothing but a white pixel to work with. The texture is fetched lazily
     * through a supplier, because a texture needs a graphics context and
     * the bar's logic does not. Keeping it lazy means the bar can be tested
     * without opening a window.
     */
    private final Supplier<Texture> white;

    /** How wide the bar is when it is full. */
    private static final float WIDTH = 220f;

    /** How tall the bar is. */
    private static final float HEIGHT = 12f;

    /** How much health the boss has left. */
    private int health;

    /** The most health the boss has had. */
    private int maxHealth;

    /** True when the bar should be shown. */
    private boolean visible;

    public BossBar(Supplier<Texture> white) {
        this.white = white;
        setSize(WIDTH, HEIGHT);
        setVisible(false);
    }

    /**
     * Updates the bar from the boss.
     *
     * <p>The bar shows while the boss is alive. Once the boss is dead it is
     * hidden, because the fight is over and the bar would only be clutter.
     *
     * @param boss the boss, or null if the stage has none
     */
    public void update(Boss boss) {
        if (boss == null || boss.isDefeated()) {
            visible = false;
            setVisible(false);
            return;
        }
        visible = true;
        setVisible(true);
        health = boss.health();
        maxHealth = boss.maxHealth();
    }

    @Override
    public float getPrefWidth() {
        return WIDTH;
    }

    @Override
    public float getPrefHeight() {
        return HEIGHT;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (!visible || maxHealth <= 0) {
            return;
        }

        float x = getX();
        float y = getY();
        float width = getWidth();
        float height = getHeight();

        // The empty part of the bar, in the darkest stone colour.
        Color empty = Palette.toColor(Palette.UI_PANEL);
        batch.setColor(empty.r, empty.g, empty.b, parentAlpha);
        batch.draw(white.get(), x, y, width, height);

        // The filled part, in the boss's own colour. It shrinks as the boss
        // loses health.
        float filled = width * (health / (float) maxHealth);
        Color fill = Palette.toColor(Palette.BOSS_CORE);
        batch.setColor(fill.r, fill.g, fill.b, parentAlpha);
        batch.draw(white.get(), x, y, filled, height);

        // A brighter core along the top of the filled part, so the bar has
        // some depth rather than reading as a flat rectangle.
        Color shine = Palette.toColor(Palette.BOSS_CORE_LIGHT);
        batch.setColor(shine.r, shine.g, shine.b, parentAlpha * 0.6f);
        batch.draw(white.get(), x, y + height * 0.68f,
                filled, height * 0.32f);

        // A border, so the bar reads as a framed gauge.
        Color border = Palette.toColor(Palette.UI_BORDER);
        batch.setColor(border.r, border.g, border.b, parentAlpha);
        batch.draw(white.get(), x, y, width, 2f);
        batch.draw(white.get(), x, y + height - 2f, width, 2f);
        batch.draw(white.get(), x, y, 2f, height);
        batch.draw(white.get(), x + width - 2f, y, 2f, height);

        batch.setColor(1f, 1f, 1f, 1f);
    }

    /** The health the bar is showing, for tests. */
    public int health() {
        return health;
    }

    /** True when the bar is being shown, for tests. */
    public boolean isShowing() {
        return visible;
    }
}
