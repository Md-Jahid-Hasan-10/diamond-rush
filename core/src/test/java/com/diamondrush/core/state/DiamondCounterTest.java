package com.diamondrush.core.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the diamond counter.
 *
 * <p>The rule being tested is from the brief: diamonds collected after a
 * checkpoint are restored if the player dies, so they cannot be counted
 * twice, and diamonds collected before the checkpoint stay collected.
 */
class DiamondCounterTest {

    @Test
    void startsAtZero() {
        DiamondCounter counter = new DiamondCounter();

        assertEquals(0, counter.total());
    }

    @Test
    void collectingADiamondCountsIt() {
        DiamondCounter counter = new DiamondCounter();

        assertEquals(1, counter.collect());
        assertEquals(2, counter.collect());
        assertEquals(2, counter.total());
    }

    @Test
    void aDiamondCollectedBeforeACheckpointIsBanked() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.collect();
        counter.reachCheckpoint();

        assertEquals(2, counter.banked());
        assertEquals(0, counter.sinceCheckpoint());
        assertEquals(2, counter.total());
    }

    @Test
    void aDiamondCollectedAfterACheckpointIsNotBanked() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.reachCheckpoint();
        counter.collect();

        assertEquals(1, counter.banked());
        assertEquals(1, counter.sinceCheckpoint());
        assertEquals(2, counter.total());
    }

    @Test
    void diamondsBeforeACheckpointSurviveDeath() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.collect();
        counter.reachCheckpoint();

        // The player dies and loses what they picked up since the checkpoint.
        counter.onDeath();

        assertEquals(2, counter.total(), "The banked diamonds should survive death");
    }

    @Test
    void diamondsAfterACheckpointAreLostOnDeath() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.reachCheckpoint();
        counter.collect();
        counter.collect();

        counter.onDeath();

        assertEquals(1, counter.total(), "Only the banked diamond should be left");
        assertEquals(1, counter.banked());
        assertEquals(0, counter.sinceCheckpoint());
    }

    @Test
    void aDiamondIsNeverCountedTwice() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.reachCheckpoint();
        counter.collect();

        // The same diamond cannot be in both counters, so the total is the
        // sum and nothing is double counted.
        assertEquals(2, counter.total());
        assertEquals(1, counter.banked());
        assertEquals(1, counter.sinceCheckpoint());
    }

    @Test
    void dyingTwiceDoesNotLoseBankedDiamonds() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.reachCheckpoint();
        counter.collect();
        counter.onDeath();
        counter.collect();
        counter.onDeath();

        assertEquals(1, counter.total());
    }

    @Test
    void reachingACheckpointTwiceDoesNotDoubleCount() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.reachCheckpoint();
        counter.reachCheckpoint();

        assertEquals(1, counter.banked());
        assertEquals(1, counter.total());
    }

    @Test
    void restoringPutsTheCountersBack() {
        DiamondCounter counter = new DiamondCounter();

        counter.collect();
        counter.collect();
        counter.reachCheckpoint();
        counter.collect();

        counter.restore(2, 0);

        assertEquals(2, counter.banked());
        assertEquals(0, counter.sinceCheckpoint());
        assertEquals(2, counter.total());
    }

    @Test
    void aRestoredCounterKeepsWorking() {
        DiamondCounter counter = new DiamondCounter();

        counter.restore(3, 2);
        counter.collect();

        assertEquals(6, counter.total());
    }
}
