package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Color;

/**
 * The single source of truth for every colour in the game.
 *
 * <p>Why a palette class instead of colours scattered in the renderers: a game
 * made of coloured rectangles only looks like a game if the colours agree with
 * each other. Keeping them in one place makes it cheap to re-theme the whole
 * game later (for example, a different temple look per level) and guarantees
 * the procedural textures and the UI skin stay in the same visual language.
 *
 * <p>Colours are plain ARGB ints so they can be used both for {@code Pixmap}
 * drawing (which needs ints) and for {@link Color} tinting (which needs
 * floats). {@link #toColor(int)} converts between the two.
 */
public final class Palette {

    private Palette() {
    }

    // ---------------------------------------------------------------------
    // Stone and earth - the temple structure
    // ---------------------------------------------------------------------

    /** Wall / solid rock. The darkest structural colour. */
    public static final int STONE_DARK = 0xFF3A2E28;
    public static final int STONE = 0xFF6B574A;
    public static final int STONE_LIGHT = 0xFF8A7362;

    /** Floor / walkable ground. Cooler and flatter than the walls. */
    public static final int FLOOR = 0xFF4A4038;
    public static final int FLOOR_LIGHT = 0xFF5C5147;

    /** Pit - the black void you fall into. */
    public static final int PIT = 0xFF120D0A;

    /** Cracked wall, breakable with the hammer. */
    public static final int CRACKED = 0xFF7A6656;
    public static final int CRACK_LINE = 0xFF2E251F;

    // ---------------------------------------------------------------------
    // Light and fire
    // ---------------------------------------------------------------------

    public static final int TORCH = 0xFFFFB347;
    public static final int TORCH_CORE = 0xFFFFF3C4;
    public static final int TORCH_OFF = 0xFF4A3A2C;

    // ---------------------------------------------------------------------
    // Gems and treasure
    // ---------------------------------------------------------------------

    public static final int DIAMOND = 0xFF4FD6E8;
    public static final int DIAMOND_LIGHT = 0xFFBFF4FB;
    public static final int DIAMOND_DARK = 0xFF1E7F92;

    public static final int BOULDER = 0xFF7C7C82;
    public static final int BOULDER_LIGHT = 0xFFA9A9B0;
    public static final int BOULDER_DARK = 0xFF3F3F45;

    // ---------------------------------------------------------------------
    // Characters
    // ---------------------------------------------------------------------

    public static final int PLAYER = 0xFFE0A458;
    public static final int PLAYER_LIGHT = 0xFFF6D6A8;
    public static final int PLAYER_DARK = 0xFF7A5330;

    public static final int SNAKE = 0xFF5FA84A;
    public static final int SNAKE_LIGHT = 0xFF9BD97A;
    public static final int SNAKE_DARK = 0xFF2E5E22;

    public static final int HAMMER = 0xFFB8B8C0;
    public static final int HAMMER_HANDLE = 0xFF8A5A2B;

    // ---------------------------------------------------------------------
    // Danger
    // ---------------------------------------------------------------------

    public static final int SPIKE = 0xFF9AA3AD;
    public static final int SPIKE_DARK = 0xFF4A5058;
    /** Spike is about to fire - flashes this colour as a warning. */
    public static final int SPIKE_WARNING = 0xFFFFC24D;

    public static final int DANGER = 0xFFE04B4B;
    public static final int DANGER_DARK = 0xFF8C2020;

    // ---------------------------------------------------------------------
    // The boss
    // ---------------------------------------------------------------------

    /**
     * The Guardian's stone plates.
     *
     * <p>Dark and cold, so a closed boss reads as a lump of armour. The
     * open boss is much brighter, because the whole point of the fight is
     * that the player has to notice the moment it opens up.
     */
    public static final int BOSS = 0xFF4A4453;
    public static final int BOSS_LIGHT = 0xFF7E7489;
    public static final int BOSS_DARK = 0xFF241F2B;

    /** The glowing core, seen only when the boss is open. */
    public static final int BOSS_CORE = 0xFFFF7A45;
    public static final int BOSS_CORE_LIGHT = 0xFFFFD08A;

    // ---------------------------------------------------------------------
    // Interface
    // ---------------------------------------------------------------------

    public static final int UI_BACKGROUND = 0xFF16110E;
    public static final int UI_PANEL = 0xFF241C17;
    public static final int UI_PANEL_LIGHT = 0xFF3A2E26;
    public static final int UI_BORDER = 0xFF6B574A;

    public static final int TEXT = 0xFFF0E4D0;
    public static final int TEXT_DIM = 0xFFA99A85;
    public static final int TEXT_GOLD = 0xFFFFC24D;
    public static final int TEXT_LOCKED = 0xFF6B5F52;

    public static final int ACCENT = 0xFF4FD6E8;

    /** Converts an ARGB int into a libGDX {@link Color}. */
    public static Color toColor(int argb) {
        return new Color(
                ((argb >> 16) & 0xFF) / 255f,
                ((argb >> 8) & 0xFF) / 255f,
                (argb & 0xFF) / 255f,
                ((argb >>> 24) & 0xFF) / 255f);
    }

    /**
     * Blends two ARGB colours. {@code t} of 0 returns {@code from}, 1 returns
     * {@code to}. Used by the procedural texture generators for gradients.
     */
    public static int blend(int from, int to, float t) {
        float f = Math.max(0f, Math.min(1f, t));
        int a = (int) ((((from >>> 24) & 0xFF) * (1 - f)) + (((to >>> 24) & 0xFF) * f));
        int r = (int) ((((from >> 16) & 0xFF) * (1 - f)) + (((to >> 16) & 0xFF) * f));
        int g = (int) ((((from >> 8) & 0xFF) * (1 - f)) + (((to >> 8) & 0xFF) * f));
        int b = (int) (((from & 0xFF) * (1 - f)) + ((to & 0xFF) * f));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Scales the brightness of a colour. {@code factor} above 1 brightens. */
    public static int shade(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, (int) (((argb >> 16) & 0xFF) * factor));
        int g = Math.min(255, (int) (((argb >> 8) & 0xFF) * factor));
        int b = Math.min(255, (int) ((argb & 0xFF) * factor));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
