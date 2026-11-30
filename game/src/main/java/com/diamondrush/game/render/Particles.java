package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * The little bits of dust and sparkle that make an impact feel like an impact.
 *
 * <p>This is a deliberately small particle system: a flat list of points, each
 * with a position, a velocity and a lifetime. It is drawn as tinted squares
 * using the one white texture, which is enough for dust and debris and costs
 * almost nothing.
 *
 * <p>The reason it is hand rolled rather than libGDX's {@code ParticleEffect}
 * is that the effect system would otherwise need a JSON file and a texture
 * atlas, and the whole point of the procedural art approach is that the game
 * ships with no image files. When real art arrives this class can be swapped
 * for the JSON backed one without anything else changing, because the only
 * thing the game asks of it is "put a burst of dust at this point".
 */
public final class Particles {

    /** The most particles that can be alive at once. */
    private static final int MAX_PARTICLES = 256;

    /** One speck of dust. */
    private static final class Speck {
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float maxLife;
        float size;
        float r;
        float g;
        float b;
    }

    private final List<Speck> specks = new ArrayList<>();

    /** Speck bodies are reused, so a burst does not allocate. */
    private final Speck[] pool = new Speck[MAX_PARTICLES];

    /** A random number generator that does not need seeding. */
    private final java.util.Random random = new java.util.Random();

    /** How fast gravity pulls the dust down, in world units per second. */
    private float gravity = 12f;

    /** How quickly the dust slows down in the air, per second. */
    private float drag = 1.5f;

    /**
     * Throws up a ring of dust.
     *
     * @param x        the point in world units
     * @param y        the point in world units
     * @param count    how many specks to throw up
     * @param speed    how fast they fly, in world units per second
     * @param color    the colour of the dust
     * @param size     the size of each speck, in world units
     * @param lifetime how long each speck lasts, in seconds
     */
    public void burst(float x, float y, int count, float speed, int color,
                      float size, float lifetime) {
        for (int i = 0; i < count; i++) {
            Speck speck = take();
            if (speck == null) {
                return;
            }
            // The angle is spread evenly around the circle rather than being
            // random, so a burst looks like a ring of dust instead of a clump
            // on one side.
            float angle = (i / (float) Math.max(1, count)) * MathUtils.PI2;
            float wobble = 0.75f + random.nextFloat() * 0.5f;
            speck.x = x;
            speck.y = y;
            speck.vx = (float) Math.cos(angle) * speed * wobble;
            speck.vy = (float) Math.sin(angle) * speed * wobble;
            setLife(speck, lifetime);
            setColor(speck, color);
            speck.size = size * (0.7f + random.nextFloat() * 0.6f);
        }
    }

    /**
     * Throws up a puff of dust that drifts upwards.
     *
     * <p>This is the one used for a boulder landing: the dust goes up and
     * falls back down, rather than flying out sideways.
     */
    public void puff(float x, float y, int count, float speed, int color,
                     float size, float lifetime) {
        for (int i = 0; i < count; i++) {
            Speck speck = take();
            if (speck == null) {
                return;
            }
            float angle = random.nextFloat() * MathUtils.PI2;
            speck.x = x + (float) Math.cos(angle) * speed * 0.2f;
            speck.y = y + (float) Math.sin(angle) * speed * 0.2f;
            speck.vx = (float) Math.cos(angle) * speed * 0.4f;
            // The upward part is bigger, so the dust rises.
            speck.vy = speed * (0.4f + random.nextFloat() * 0.6f);
            setLife(speck, lifetime);
            setColor(speck, color);
            speck.size = size * (0.7f + random.nextFloat() * 0.6f);
        }
    }

    /**
     * Removes every particle.
     *
     * <p>Used when the stage changes, so the dust of the old room does not
     * drift across the new one.
     */
    public void clear() {
        for (Speck speck : specks) {
            speck.life = 0f;
        }
        specks.clear();
    }

    /**
     * Moves the particles on.
     *
     * @param delta seconds since the last frame
     */
    public void update(float delta) {
        for (int i = specks.size() - 1; i >= 0; i--) {
            Speck speck = specks.get(i);
            speck.life -= delta;
            if (speck.life <= 0f) {
                // Put the speck back in the pool for the next burst.
                speck.life = 0f;
                specks.remove(i);
                continue;
            }
            speck.x += speck.vx * delta;
            speck.y += speck.vy * delta;
            // Gravity, and a little drag so the dust slows down in the air.
            speck.vy -= gravity * delta;
            float damping = 1f - Math.min(1f, drag * delta);
            speck.vx *= damping;
            speck.vy *= damping;
        }
    }

    /**
     * Draws the particles.
     *
     * <p>Each one fades out as its life runs down, so nothing ever pops out
     * of existence.
     */
    public void draw(SpriteBatch batch, Texture white) {
        for (Speck speck : specks) {
            float fraction = Math.min(1f, speck.life / speck.maxLife);
            batch.setColor(speck.r, speck.g, speck.b, fraction);
            batch.draw(white,
                    speck.x - speck.size * 0.5f, speck.y - speck.size * 0.5f,
                    speck.size, speck.size);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /** How many particles are alive. Used by the tests. */
    public int count() {
        return specks.size();
    }

    /**
     * Takes a speck to reuse, or makes a new one if they are all busy.
     *
     * <p>The speck is added to the live list, so a burst really does create
     * particles rather than just preparing them.
     */
    private Speck take() {
        if (specks.size() >= MAX_PARTICLES) {
            return null;
        }
        Speck speck = null;
        for (Speck candidate : pool) {
            if (candidate != null && candidate.life <= 0f) {
                speck = candidate;
                break;
            }
        }
        if (speck == null) {
            for (int i = 0; i < pool.length; i++) {
                if (pool[i] == null) {
                    pool[i] = new Speck();
                    speck = pool[i];
                    break;
                }
            }
        }
        if (speck == null) {
            return null;
        }
        specks.add(speck);
        return speck;
    }

    /** Gives a speck a lifetime, with a bit of variety so they do not all fade together. */
    private void setLife(Speck speck, float lifetime) {
        speck.maxLife = lifetime * (0.7f + random.nextFloat() * 0.6f);
        speck.life = speck.maxLife;
    }

    /** Splits a colour into the three channels the speck keeps. */
    private void setColor(Speck speck, int color) {
        speck.r = ((color >> 16) & 0xFF) / 255f;
        speck.g = ((color >> 8) & 0xFF) / 255f;
        speck.b = (color & 0xFF) / 255f;
    }
}
