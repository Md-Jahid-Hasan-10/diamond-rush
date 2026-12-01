package com.diamondrush.core.save;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for what the game remembers between sessions.
 *
 * <p>Everything is keyed by the level's name, so the tests use names too.
 */
class SaveDataTest {

    private static final String FIRST = "The First Seal";
    private static final String SECOND = "The Weeping Vault";
    private static final String THIRD = "The Vault of the Last Light";

    /** A save with the first level unlocked, the way the game starts it. */
    private static SaveData freshSave() {
        SaveData save = new SaveData();
        save.unlockFirstLevel(FIRST);
        return save;
    }

    @Test
    void aNewSaveHasTheFirstLevelUnlocked() {
        SaveData save = freshSave();

        assertEquals(1, save.unlockedLevels().size());
        assertTrue(save.isUnlocked(FIRST));
        assertFalse(save.isUnlocked(SECOND));
    }

    @Test
    void theFirstLevelIsUnlockedByName() {
        SaveData save = new SaveData();

        save.unlockFirstLevel(FIRST);

        assertEquals(FIRST, save.firstLevelName());
        assertTrue(save.isUnlocked(FIRST));
    }

    @Test
    void finishingALevelUnlocksTheNextOne() {
        SaveData save = freshSave();

        save.unlock(SECOND);

        assertTrue(save.isUnlocked(SECOND));
        assertFalse(save.isUnlocked(THIRD));
    }

    @Test
    void unlockingNeverGoesBackwards() {
        SaveData save = freshSave();

        save.unlock(THIRD);
        save.unlock(SECOND);

        assertTrue(save.isUnlocked(SECOND));
        assertTrue(save.isUnlocked(THIRD));
        assertEquals(3, save.unlockedLevels().size());
    }

    @Test
    void unlockingTheSameLevelTwiceDoesNotCountItTwice() {
        SaveData save = freshSave();

        save.unlock(SECOND);
        save.unlock(SECOND);

        assertEquals(2, save.unlockedLevels().size());
    }

    @Test
    void theBestDiamondCountIsKept() {
        SaveData save = freshSave();

        save.record(FIRST, 5, 8, 100);
        save.record(FIRST, 3, 8, 90);

        assertEquals(5, save.bestDiamonds(FIRST),
                "A worse run does not replace a better one");
    }

    @Test
    void theFastestTimeIsKept() {
        SaveData save = freshSave();

        save.record(FIRST, 5, 8, 100);
        save.record(FIRST, 8, 8, 200);

        assertEquals(100, save.bestTicks(FIRST),
                "A slower run does not replace a faster one");
    }

    @Test
    void aLevelThatHasNeverBeenPlayedHasNoRecord() {
        SaveData save = freshSave();

        assertNull(save.record(THIRD));
        assertEquals(0, save.bestDiamonds(THIRD));
        assertEquals(-1, save.bestTicks(THIRD));
    }

    @Test
    void theSaveRoundTripsThroughText() {
        SaveData save = freshSave();
        save.unlock(SECOND);
        save.record(FIRST, 4, 6, 500);
        save.record(SECOND, 2, 3, 700);

        SaveData loaded = SaveData.fromText(save.toText());

        assertEquals(save.unlockedLevels(), loaded.unlockedLevels());
        assertEquals(4, loaded.bestDiamonds(FIRST));
        assertEquals(500, loaded.bestTicks(FIRST));
        assertEquals(2, loaded.bestDiamonds(SECOND));
        assertEquals(700, loaded.bestTicks(SECOND));
    }

    @Test
    void anEmptySaveReadsAsAFreshOne() {
        SaveData loaded = SaveData.fromText("");

        assertTrue(loaded.unlockedLevels().isEmpty());
    }

    @Test
    void aMissingSaveReadsAsAFreshOne() {
        SaveData loaded = SaveData.fromText(null);

        assertTrue(loaded.unlockedLevels().isEmpty());
    }

    @Test
    void aDamagedLineIsSkippedRatherThanBreakingTheSave() {
        SaveData loaded = SaveData.fromText("""
                unlocked=The First Seal
                this line is nonsense
                level=The Weeping Vault,4,500
                level=not,a,number
                level=only two
                """);

        assertTrue(loaded.isUnlocked(FIRST));
        assertEquals(4, loaded.bestDiamonds(SECOND));
        assertEquals(500, loaded.bestTicks(SECOND));
        assertEquals(0, loaded.bestDiamonds(THIRD));
    }

    /**
     * A save from an older version of the game listed levels by number.
     *
     * <p>Those lines are skipped, because a number no longer says which
     * level it meant. The game still starts.
     */
    @Test
    void anOldSaveThatListedLevelsByNumberIsSkipped() {
        SaveData loaded = SaveData.fromText("""
                unlocked=3
                level=0,4,500
                level=1,2,700
                """);

        assertTrue(loaded.records().isEmpty(),
                "A level number is not a level name, so the record is dropped");
        assertTrue(loaded.unlockedLevels().isEmpty(),
                "The old unlocked count is not a level name either");
    }

    @Test
    void theTextIsReadable() {
        SaveData save = freshSave();
        save.record(FIRST, 4, 6, 500);

        String text = save.toText();

        assertTrue(text.contains("unlocked=" + FIRST));
        assertTrue(text.contains("level=" + FIRST + ",4,500"));
    }

    @Test
    void aLevelNameWithACommaInItStillRoundTrips() {
        SaveData save = freshSave();
        save.record("A Level, With A Comma", 4, 6, 500);

        SaveData loaded = SaveData.fromText(save.toText());

        assertEquals(4, loaded.bestDiamonds("A Level, With A Comma"));
        assertEquals(500, loaded.bestTicks("A Level, With A Comma"));
    }

    @Test
    void theRecordsAreListed() {
        SaveData save = freshSave();
        save.record(FIRST, 4, 6, 500);
        save.record(SECOND, 2, 3, 700);

        assertEquals(2, save.records().size());
        assertNotNull(save.records().get(FIRST));
        assertEquals(4, save.records().get(FIRST).diamonds());
    }
}
