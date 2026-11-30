package com.diamondrush.core.save;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What the game remembers between sessions.
 *
 * <p>Three things are worth keeping:
 *
 * <ul>
 *   <li>How many levels are unlocked.</li>
 *   <li>The best number of diamonds found in each level.</li>
 *   <li>The fastest time in each level.</li>
 * </ul>
 *
 * <p>The save is a plain list of records, one per level, so adding a new
 * level does not need a new field. A level that has never been played simply
 * has no record.
 *
 * <p>This class knows nothing about files. It knows how to describe itself
 * as text and how to read that text back, and the {@code game} module does
 * the actual reading and writing.
 */
public final class SaveData {

    /** The number of levels unlocked. The first level is always unlocked. */
    private int unlockedLevels = 1;

    /** The best diamond count and time for each level, by level number. */
    private final Map<Integer, LevelRecord> records = new LinkedHashMap<>();

    /**
     * What is remembered about one level.
     */
    public static final class LevelRecord {

        private final int diamonds;
        private final int ticks;

        /**
         * @param diamonds the most diamonds found in the level
         * @param ticks the fastest time in the level, in ticks
         */
        public LevelRecord(int diamonds, int ticks) {
            this.diamonds = diamonds;
            this.ticks = ticks;
        }

        /** The most diamonds found in the level. */
        public int diamonds() {
            return diamonds;
        }

        /** The fastest time in the level, in ticks. */
        public int ticks() {
            return ticks;
        }
    }

    public SaveData() {
    }

    /** How many levels are unlocked. */
    public int unlockedLevels() {
        return unlockedLevels;
    }

    /**
     * Unlocks a number of levels.
     *
     * <p>The number never goes down. A player who replays a level should not
     * lose access to the ones they have already earned.
     *
     * @param count how many levels should be unlocked
     */
    public void unlock(int count) {
        this.unlockedLevels = Math.max(this.unlockedLevels, Math.max(1, count));
    }

    /** True if the level at an index can be played. */
    public boolean isUnlocked(int levelIndex) {
        return levelIndex < unlockedLevels;
    }

    /** What is remembered about a level, or null if it has never been played. */
    public LevelRecord record(int levelIndex) {
        return records.get(levelIndex);
    }

    /** The most diamonds found in a level, or zero if it has never been played. */
    public int bestDiamonds(int levelIndex) {
        LevelRecord record = records.get(levelIndex);
        return record == null ? 0 : record.diamonds();
    }

    /**
     * The fastest time in a level, in ticks.
     *
     * @return the time, or -1 if the level has never been played
     */
    public int bestTicks(int levelIndex) {
        LevelRecord record = records.get(levelIndex);
        return record == null ? -1 : record.ticks();
    }

    /** The records for every level that has been played. */
    public Map<Integer, LevelRecord> records() {
        return Collections.unmodifiableMap(records);
    }

    /**
     * Records the result of playing a level.
     *
     * <p>Only the better of the two numbers is kept. A worse run does not
     * replace a better one, and a level that was never finished does not
     * unlock the next one.
     *
     * @param levelIndex the level that was played
     * @param diamonds how many diamonds were found
     * @param totalDiamonds how many diamonds the level had
     * @param ticks how long the level took, in ticks
     * @param completed true if the level was finished
     */
    public void record(int levelIndex, int diamonds, int totalDiamonds,
                       int ticks, boolean completed) {
        LevelRecord existing = records.get(levelIndex);

        int bestDiamonds = existing == null ? 0 : existing.diamonds();
        int bestTicks = existing == null ? ticks : existing.ticks();

        if (diamonds > bestDiamonds) {
            bestDiamonds = diamonds;
        }
        if (existing == null || ticks < bestTicks) {
            bestTicks = ticks;
        }

        records.put(levelIndex, new LevelRecord(bestDiamonds, bestTicks));

        if (completed) {
            unlock(levelIndex + 2);
        }
    }

    /**
     * Writes the save as plain text.
     *
     * <p>The format is one {@code key=value} line for the unlocked count, and
     * one line per level that has been played:
     *
     * <pre>
     * unlocked=3
     * level=0,5,1200
     * level=1,3,980
     * </pre>
     */
    public String toText() {
        StringBuilder text = new StringBuilder();
        text.append("unlocked=").append(unlockedLevels).append('\n');
        for (Map.Entry<Integer, LevelRecord> entry : records.entrySet()) {
            LevelRecord record = entry.getValue();
            text.append("level=").append(entry.getKey())
                    .append(',').append(record.diamonds())
                    .append(',').append(record.ticks())
                    .append('\n');
        }
        return text.toString();
    }

    /**
     * Reads a save from plain text.
     *
     * <p>A line that does not make sense is skipped rather than being an
     * error. A save file that has been edited by hand, or written by an
     * older version of the game, should not stop the game from starting.
     *
     * @param text the text to read
     * @return the save that the text describes
     */
    public static SaveData fromText(String text) {
        SaveData save = new SaveData();

        if (text == null) {
            return save;
        }

        for (String rawLine : text.split("\r\n|\n|\r")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            int separator = line.indexOf('=');
            if (separator < 0) {
                continue;
            }
            String key = line.substring(0, separator).trim().toLowerCase();
            String value = line.substring(separator + 1).trim();

            if (key.equals("unlocked")) {
                try {
                    save.unlockedLevels = Math.max(1, Integer.parseInt(value));
                } catch (NumberFormatException e) {
                    // A damaged line is skipped, and the save keeps its
                    // default of one unlocked level.
                }
                continue;
            }

            if (key.equals("level")) {
                String[] parts = value.split(",");
                if (parts.length < 3) {
                    continue;
                }
                try {
                    int index = Integer.parseInt(parts[0].trim());
                    int diamonds = Integer.parseInt(parts[1].trim());
                    int ticks = Integer.parseInt(parts[2].trim());
                    save.records.put(index, new LevelRecord(diamonds, ticks));
                } catch (NumberFormatException e) {
                    // Skip the damaged record.
                }
            }
        }

        return save;
    }
}
