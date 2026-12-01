package com.diamondrush.core.save;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * What the game remembers between sessions.
 *
 * <p>Three things are worth keeping:
 *
 * <ul>
 *   <li>Which levels are unlocked.</li>
 *   <li>The best number of diamonds found in each level.</li>
 *   <li>The fastest time in each level.</li>
 * </ul>
 *
 * <p>Everything is keyed by the level's **name**, not by its position in the
 * list. A level's name is written by hand in its level file, so it stays the
 * same however the level files are renumbered or reordered. Keying by
 * position would quietly move every saved score onto a different level the
 * first time a level file was renamed.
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

    /**
     * The levels the player has been allowed to play, by name.
     *
     * <p>The first level is always unlocked, so the set starts with the
     * name of the first level in the catalogue. That name is set by
     * {@link #unlockFirstLevel(String)}.
     */
    private final Set<String> unlockedLevels = new LinkedHashSet<>();

    /** The best diamond count and time for each level, by level name. */
    private final Map<String, LevelRecord> records = new LinkedHashMap<>();

    /**
     * The name of the level that is always unlocked.
     *
     * <p>Set when the game starts and the levels are known. Until then the
     * set of unlocked levels is empty, so nothing is playable.
     */
    private String firstLevelName;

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

    /** The names of the levels that are unlocked. */
    public Set<String> unlockedLevels() {
        return Collections.unmodifiableSet(unlockedLevels);
    }

    /**
     * Tells the save which level is the first one.
     *
     * <p>The first level is always unlocked, so it is the one the player
     * starts at. It is unlocked every time the save is loaded, because the
     * player must always be able to play the first level.
     *
     * @param name the name of the first level in the catalogue
     */
    public void unlockFirstLevel(String name) {
        if (name == null || name.isEmpty()) {
            return;
        }
        this.firstLevelName = name;
        this.unlockedLevels.add(name);
    }

    /** The name of the first level, or null if it has not been set yet. */
    public String firstLevelName() {
        return firstLevelName;
    }

    /**
     * Unlocks a level.
     *
     * <p>A level never gets locked again. A player who replays a level should
     * not lose access to the ones they have already earned.
     *
     * @param name the name of the level to unlock
     */
    public void unlock(String name) {
        if (name != null && !name.isEmpty()) {
            unlockedLevels.add(name);
        }
    }

    /** True if the level with this name can be played. */
    public boolean isUnlocked(String levelName) {
        return levelName != null && unlockedLevels.contains(levelName);
    }

    /** What is remembered about a level, or null if it has never been played. */
    public LevelRecord record(String levelName) {
        return records.get(levelName);
    }

    /** The most diamonds found in a level, or zero if it has never been played. */
    public int bestDiamonds(String levelName) {
        LevelRecord record = records.get(levelName);
        return record == null ? 0 : record.diamonds();
    }

    /**
     * The fastest time in a level, in ticks.
     *
     * @return the time, or -1 if the level has never been played
     */
    public int bestTicks(String levelName) {
        LevelRecord record = records.get(levelName);
        return record == null ? -1 : record.ticks();
    }

    /** The records for every level that has been played. */
    public Map<String, LevelRecord> records() {
        return Collections.unmodifiableMap(records);
    }

    /**
     * Records the result of playing a level.
     *
     * <p>Only the better of the two numbers is kept. A worse run does not
     * replace a better one.
     *
     * @param levelName the name of the level that was played
     * @param diamonds how many diamonds were found
     * @param totalDiamonds how many diamonds the level had
     * @param ticks how long the level took, in ticks
     */
    public void record(String levelName, int diamonds, int totalDiamonds,
                       int ticks) {
        LevelRecord existing = records.get(levelName);

        int bestDiamonds = existing == null ? 0 : existing.diamonds();
        int bestTicks = existing == null ? ticks : existing.ticks();

        if (diamonds > bestDiamonds) {
            bestDiamonds = diamonds;
        }
        if (existing == null || ticks < bestTicks) {
            bestTicks = ticks;
        }

        records.put(levelName, new LevelRecord(bestDiamonds, bestTicks));
    }

    /**
     * Writes the save as plain text.
     *
     * <p>The format is one {@code unlocked=} line per unlocked level, and
     * one line per level that has been played:
     *
     * <pre>
     * unlocked=Ashen Gate
     * unlocked=The Hollow Vault
     * level=Ashen Gate,5,1200
     * level=The Hollow Vault,3,980
     * </pre>
     *
     * <p>Every level is named, not numbered. A level file can be renamed or
     * renumbered without the save losing track of it.
     */
    public String toText() {
        StringBuilder text = new StringBuilder();
        for (String name : unlockedLevels) {
            text.append("unlocked=").append(name).append('\n');
        }
        for (Map.Entry<String, LevelRecord> entry : records.entrySet()) {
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
     * <p>Saves from older versions of the game listed levels by number
     * rather than by name. Those lines are skipped, because a number no
     * longer says which level it meant. The player's progress in them is
     * lost, but the game still starts and the first level is still playable.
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
                // An old save wrote a count here rather than a level name.
                // A number is not a level, so it is ignored.
                if (!value.isEmpty() && !isNumber(value)) {
                    save.unlockedLevels.add(value);
                }
                continue;
            }

            if (key.equals("level")) {
                // The level name may itself contain a comma, so only the
                // last two fields are split off as numbers.
                int lastComma = value.lastIndexOf(',');
                if (lastComma < 0) {
                    continue;
                }
                int secondLastComma = value.lastIndexOf(',', lastComma - 1);
                if (secondLastComma < 0) {
                    continue;
                }
                String name = value.substring(0, secondLastComma).trim();
                try {
                    int diamonds = Integer.parseInt(
                            value.substring(secondLastComma + 1, lastComma).trim());
                    int ticks = Integer.parseInt(value.substring(lastComma + 1).trim());
                    if (name.isEmpty() || isNumber(name)) {
                        // An old save listed levels by number rather than by
                        // name. A number is not a level, so the record is
                        // dropped rather than being attached to the wrong
                        // level.
                        continue;
                    }
                    save.records.put(name, new LevelRecord(diamonds, ticks));
                } catch (NumberFormatException e) {
                    // Skip the damaged record.
                }
            }
        }

        return save;
    }

    /**
     * True if the text is just a number.
     *
     * <p>Used to tell an old save line from a new one. The old format
     * counted levels and numbered them; the new one names them. A line
     * holding nothing but digits is from the old format.
     */
    private static boolean isNumber(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (!Character.isDigit(trimmed.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
