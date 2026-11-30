package com.diamondrush.core.state;

import com.diamondrush.core.GameConfig;

/**
 * How a level went.
 *
 * <p>This is the summary the results screen shows: how many diamonds were
 * found, how long it took and how many times the player died.
 *
 * <p>It is a plain snapshot with no behaviour, so it can be passed around
 * and compared without any of the game state coming with it.
 */
public final class LevelResult {

    private final String levelName;
    private final int diamonds;
    private final int totalDiamonds;
    private final int ticks;
    private final int deaths;

    /**
     * @param levelName the name of the level
     * @param diamonds how many diamonds were collected and kept
     * @param totalDiamonds how many diamonds the level had in total
     * @param ticks how long the level took, in ticks
     * @param deaths how many times the player died
     */
    public LevelResult(String levelName, int diamonds, int totalDiamonds,
                       int ticks, int deaths) {
        this.levelName = levelName;
        this.diamonds = diamonds;
        this.totalDiamonds = totalDiamonds;
        this.ticks = ticks;
        this.deaths = deaths;
    }

    public String levelName() {
        return levelName;
    }

    /** How many diamonds were collected and kept. */
    public int diamonds() {
        return diamonds;
    }

    /** How many diamonds the level had in total. */
    public int totalDiamonds() {
        return totalDiamonds;
    }

    /** How long the level took, in ticks. */
    public int ticks() {
        return ticks;
    }

    /** How long the level took, in seconds. */
    public float seconds() {
        return ticks * GameConfig.TICK_SECONDS;
    }

    /** How many times the player died. */
    public int deaths() {
        return deaths;
    }

    /** True if every diamond in the level was found. */
    public boolean isPerfect() {
        return diamonds >= totalDiamonds && totalDiamonds > 0;
    }

    /**
     * The time, written as minutes and seconds.
     *
     * <p>Times under a minute are shown as seconds, so the results screen
     * does not say "0:04" for a quick level.
     */
    public String timeText() {
        float seconds = seconds();
        int whole = (int) seconds;
        if (whole < 60) {
            return whole + "s";
        }
        return (whole / 60) + ":" + String.format("%02d", whole % 60);
    }

    @Override
    public String toString() {
        return levelName + ": " + diamonds + "/" + totalDiamonds
                + " diamonds in " + timeText();
    }
}
