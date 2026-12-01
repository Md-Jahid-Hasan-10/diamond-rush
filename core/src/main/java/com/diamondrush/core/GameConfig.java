package com.diamondrush.core;

/**
 * Every tunable number in the game lives here.
 *
 * <p>Having all the constants in one class means you can change the feel of
 * the game (how fast the player walks, how long a spike stays out, how long
 * the hammer takes to recharge) without hunting through the code for the
 * magic number that controls it.
 *
 * <p>This class lives in {@code core} and has no libGDX dependency, so the
 * rules can be unit tested without a graphics context.
 */
public final class GameConfig {

    private GameConfig() {
    }

    // ---------------------------------------------------------------------
    // Time
    // ---------------------------------------------------------------------

    /**
     * The length of one game tick, in seconds.
     *
     * <p>The game logic runs in fixed steps of this length, no matter what
     * the frame rate is. That keeps the rules deterministic: a snake always
     * moves on the same tick regardless of whether the player's computer is
     * fast or slow.
     */
    public static final float TICK_SECONDS = 1f / 60f;

    /** How many ticks the player takes to walk from one tile to the next. */
    public static final int STEP_TICKS = 10;

    /**
     * How many ticks a boulder takes to roll from one tile to the next.
     *
     * <p>Slower than the player, so a boulder reads as heavy. The player
     * starts walking into it and the boulder follows a moment later.
     */
    public static final int BOULDER_MOVE_TICKS = 14;

    /** Ticks between snake movements. Higher means slower snakes. */
    public static final int SNAKE_MOVE_TICKS = 14;

    /**
     * How long the hammer takes to recharge after a swing.
     *
     * <p>Without a cooldown the player could swing every single tick and
     * kill any snake they stood next to, which makes snakes pointless.
     */
    public static final int HAMMER_COOLDOWN_TICKS = 30;

    /**
     * How long the hammer swing animation lasts, in seconds.
     *
     * <p>This is only about how the swing looks. The swing itself happens
     * the instant the player asks for it, so a slow animation never makes
     * the game feel laggy.
     */
    public static final float HAMMER_SWING_SECONDS = 0.18f;

    // ---------------------------------------------------------------------
    // Death and respawning
    // ---------------------------------------------------------------------

    /**
     * How long the game pauses after the player dies before putting them
     * back at the last checkpoint.
     *
     * <p>The pause is what lets the player see what killed them. Respawning
     * instantly would feel like a glitch, and the camera would jump back
     * before the player could work out what happened.
     */
    public static final int DEATH_PAUSE_TICKS = 70;

    // ---------------------------------------------------------------------
    // Spikes
    // ---------------------------------------------------------------------

    /** The full cycle of a timed spike: out, then away, then out again. */
    public static final int SPIKE_PERIOD_TICKS = 120;

    /**
     * How many ticks before a spike fires it starts to warn the player.
     *
     * <p>A spike that appears with no warning is just a trap the player
     * cannot react to. The warning turns it into a timing puzzle.
     */
    public static final int SPIKE_WARNING_TICKS = 20;

    // ---------------------------------------------------------------------
    // The boss
    // ---------------------------------------------------------------------

    /**
     * How many hits the boss takes before it dies.
     *
     * <p>Four is enough that the player has to wait for several windows,
     * which is what makes the fight a fight rather than a single lucky
     * swing.
     */
    public static final int BOSS_HEALTH = 4;

    /**
     * How many ticks the boss takes to walk from one waypoint to the next.
     *
     * <p>Slower than the player, so the player can get ahead of it and get
     * into position before it stops.
     */
    public static final int BOSS_MOVE_TICKS = 18;

    /**
     * How many ticks the boss stays open at a waypoint.
     *
     * <p>The window has to be long enough for a swing to land and short
     * enough that the player cannot just stand next to the boss and hit it
     * over and over. Twenty ticks is a third of a second: one swing, and
     * not much more.
     */
    public static final int BOSS_VULNERABLE_TICKS = 20;

    // ---------------------------------------------------------------------
    // Stages and levels
    // ---------------------------------------------------------------------

    /**
     * How long the fade between two stages lasts, in seconds.
     *
     * <p>The fade is half out and half in, so this is the time from the start
     * of one stage to the start of the next. It is long enough that the
     * change reads as a deliberate transition rather than a jump cut.
     */
    public static final float STAGE_TRANSITION_SECONDS = 0.8f;

    // ---------------------------------------------------------------------
    // World
    // ---------------------------------------------------------------------

    /** The size of one tile, in world units. */
    public static final float TILE_SIZE = 32f;

    /** The width of the play area in tiles. */
    public static final int STAGE_WIDTH_TILES = 20;

    /** The height of the play area in tiles. */
    public static final int STAGE_HEIGHT_TILES = 12;
}
