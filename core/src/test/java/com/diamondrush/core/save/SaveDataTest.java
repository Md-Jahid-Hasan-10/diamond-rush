package com.diamondrush.core.save;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for what the game remembers between sessions. */
class SaveDataTest {

    @Test
    void aNewSaveHasTheFirstLevelUnlocked() {
        SaveData save = new SaveData();

        assertEquals(1, save.unlockedLevels());
        assertTrue(save.isUnlocked(0));
        assertFalse(save.isUnlocked(1));
    }

    @Test
    void finishingALevelUnlocksTheNextOne() {
        SaveData save = new SaveData();

        save.record(0, 3, 4, 100, true);

        assertEquals(2, save.unlockedLevels());
        assertTrue(save.isUnlocked(1));
        assertFalse(save.isUnlocked(2));
    }

    @Test
    void anUnfinishedLevelDoesNotUnlockTheNextOne() {
        SaveData save = new SaveData();

        save.record(0, 1, 4, 100, false);

        assertEquals(1, save.unlockedLevels(),
                "A level the player gave up on does not unlock the next one");
    }

    @Test
    void unlockingNeverGoesBackwards() {
        SaveData save = new SaveData();

        save.unlock(5);
        save.unlock(2);

        assertEquals(5, save.unlockedLevels());
    }

    @Test
    void unlockingNeverGoesBelowOne() {
        SaveData save = new SaveData();

        save.unlock(0);

        assertEquals(1, save.unlockedLevels(),
                "The first level is always unlocked");
    }

    @Test
    void theBestDiamondCountIsKept() {
        SaveData save = new SaveData();

        save.record(0, 5, 8, 100, true);
        save.record(0, 3, 8, 90, true);

        assertEquals(5, save.bestDiamonds(0),
                "A worse run does not replace a better one");
    }

    @Test
    void theFastestTimeIsKept() {
        SaveData save = new SaveData();

        save.record(0, 5, 8, 100, true);
        save.record(0, 8, 8, 200, true);

        assertEquals(100, save.bestTicks(0),
                "A slower run does not replace a faster one");
    }

    @Test
    void aLevelThatHasNeverBeenPlayedHasNoRecord() {
        SaveData save = new SaveData();

        assertNull(save.record(4));
        assertEquals(0, save.bestDiamonds(4));
        assertEquals(-1, save.bestTicks(4));
    }

    @Test
    void theSaveRoundTripsThroughText() {
        SaveData save = new SaveData();
        save.record(0, 4, 6, 500, true);
        save.record(1, 2, 3, 700, true);

        SaveData loaded = SaveData.fromText(save.toText());

        assertEquals(save.unlockedLevels(), loaded.unlockedLevels());
        assertEquals(4, loaded.bestDiamonds(0));
        assertEquals(500, loaded.bestTicks(0));
        assertEquals(2, loaded.bestDiamonds(1));
        assertEquals(700, loaded.bestTicks(1));
    }

    @Test
    void anEmptySaveReadsAsAFreshOne() {
        SaveData loaded = SaveData.fromText("");

        assertEquals(1, loaded.unlockedLevels());
        assertTrue(loaded.isUnlocked(0));
    }

    @Test
    void aMissingSaveReadsAsAFreshOne() {
        SaveData loaded = SaveData.fromText(null);

        assertEquals(1, loaded.unlockedLevels());
    }

    @Test
    void aDamagedLineIsSkippedRatherThanBreakingTheSave() {
        SaveData loaded = SaveData.fromText("""
                unlocked=3
                this line is nonsense
                level=0,4,500
                level=not,a,number
                level=2
                """);

        assertEquals(3, loaded.unlockedLevels());
        assertEquals(4, loaded.bestDiamonds(0));
        assertEquals(500, loaded.bestTicks(0));
        assertEquals(0, loaded.bestDiamonds(2));
    }

    @Test
    void theTextIsReadable() {
        SaveData save = new SaveData();
        save.record(0, 4, 6, 500, true);

        String text = save.toText();

        assertTrue(text.contains("unlocked=2"));
        assertTrue(text.contains("level=0,4,500"));
    }

    @Test
    void theRecordsAreListed() {
        SaveData save = new SaveData();
        save.record(0, 4, 6, 500, true);
        save.record(1, 2, 3, 700, true);

        assertEquals(2, save.records().size());
        assertNotNull(save.records().get(0));
        assertEquals(4, save.records().get(0).diamonds());
    }
}
