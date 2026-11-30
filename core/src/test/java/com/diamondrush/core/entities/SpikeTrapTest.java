package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Pos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the timed spike.
 *
 * <p>The spike is a clock, so most of these tests are about the timing: how
 * long the whole cycle is, when the warning starts, and how long the spikes
 * stay out.
 */
class SpikeTrapTest {

    private static final Pos SPOT = new Pos(4, 2);

    @Test
    void aNewSpikeStartsDown() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        assertEquals(SpikeTrap.Phase.DOWN, trap.phase());
        assertFalse(trap.isOut(), "A spike that has just started is not out");
        assertFalse(trap.isWarning(), "A spike that has just started is not warning");
    }

    @Test
    void theSpikeKnowsWhereItIs() {
        assertEquals(SPOT, new SpikeTrap(SPOT).position());
    }

    @Test
    void theWarningComesBeforeTheSpikesComeOut() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        // Run until the spike warns.
        while (!trap.isWarning()) {
            trap.tick();
        }
        assertFalse(trap.isOut(), "The spike should still be safe during the warning");

        // Run until the spikes come out.
        while (!trap.isOut()) {
            trap.tick();
        }
        assertTrue(trap.isOut(), "The spikes should be out by now");
    }

    @Test
    void theWarningLastsForTheConfiguredNumberOfTicks() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        while (!trap.isWarning()) {
            trap.tick();
        }
        int ticksLeft = trap.ticksRemaining();
        assertEquals(GameConfig.SPIKE_WARNING_TICKS, ticksLeft,
                "The warning should start with the full warning length");

        // The warning runs out after exactly that many ticks.
        for (int i = 0; i < ticksLeft; i++) {
            trap.tick();
        }
        assertTrue(trap.isOut(), "The spikes should be out after the warning");
    }

    @Test
    void theWarningProgressRunsFromZeroToOne() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        while (!trap.isWarning()) {
            trap.tick();
        }
        assertEquals(0f, trap.warningProgress(), 0.001f,
                "The warning should start at zero");

        // Tick until the warning is over. The last tick of the warning
        // still counts as the warning, and is the moment it reads as one.
        int ticksLeft = trap.ticksRemaining();
        for (int i = 0; i < ticksLeft - 1; i++) {
            trap.tick();
        }
        assertEquals(1f, trap.warningProgress(), 0.001f,
                "The warning should end at one");
    }

    @Test
    void theWarningProgressIsZeroWhenTheSpikeIsNotWarning() {
        SpikeTrap trap = new SpikeTrap(SPOT);
        assertEquals(0f, trap.warningProgress(), 0.001f);

        while (!trap.isOut()) {
            trap.tick();
        }
        assertEquals(0f, trap.warningProgress(), 0.001f,
                "A spike that is out is not warning any more");
    }

    @Test
    void theWholeCycleTakesTheConfiguredPeriod() {
        SpikeTrap trap = new SpikeTrap(SPOT);
        assertEquals(SpikeTrap.Phase.DOWN, trap.phase());

        // Run until the trap is back in the down phase again. It starts
        // there, so the loop has to see it leave first.
        int ticks = 0;
        boolean leftTheStart = false;
        while (ticks <= GameConfig.SPIKE_PERIOD_TICKS * 2) {
            trap.tick();
            ticks++;
            if (trap.phase() != SpikeTrap.Phase.DOWN) {
                leftTheStart = true;
            } else if (leftTheStart) {
                // It has come back round.
                break;
            }
        }

        assertEquals(GameConfig.SPIKE_PERIOD_TICKS, ticks,
                "The spike should be back where it started after one period");
    }

    @Test
    void theCycleGoesDownThenWarningThenOut() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        // Down.
        assertEquals(SpikeTrap.Phase.DOWN, trap.phase());

        // Warning.
        while (trap.phase() == SpikeTrap.Phase.DOWN) {
            trap.tick();
        }
        assertEquals(SpikeTrap.Phase.WARNING, trap.phase());

        // Out.
        while (trap.phase() == SpikeTrap.Phase.WARNING) {
            trap.tick();
        }
        assertEquals(SpikeTrap.Phase.OUT, trap.phase());

        // And back down again.
        while (trap.phase() == SpikeTrap.Phase.OUT) {
            trap.tick();
        }
        assertEquals(SpikeTrap.Phase.DOWN, trap.phase());
    }

    @Test
    void theSpikesStayOutLongEnoughToBeAHazard() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        while (!trap.isOut()) {
            trap.tick();
        }
        int ticksLeft = trap.ticksRemaining();
        assertTrue(ticksLeft > 0, "The spikes should stay out for a while");

        for (int i = 0; i < ticksLeft; i++) {
            trap.tick();
        }
        assertFalse(trap.isOut(), "The spikes should have gone back down");
        assertEquals(SpikeTrap.Phase.DOWN, trap.phase());
    }

    @Test
    void thePhaseProgressRunsFromZeroToOne() {
        SpikeTrap trap = new SpikeTrap(SPOT);

        assertEquals(0f, trap.phaseProgress(), 0.001f,
                "The phase should start at zero");

        int ticksLeft = trap.ticksRemaining();
        for (int i = 0; i < ticksLeft - 1; i++) {
            trap.tick();
        }
        assertEquals(1f, trap.phaseProgress(), 0.001f,
                "The phase should end at one");
    }

    @Test
    void aRestoredSpikeKeepsItsPhaseAndItsCountdown() {
        SpikeTrap trap = new SpikeTrap(SPOT);
        while (!trap.isWarning()) {
            trap.tick();
        }

        int ticksLeft = trap.ticksRemaining();
        SpikeTrap restored = new SpikeTrap(SPOT);
        restored.restoreTo(SpikeTrap.Phase.WARNING, ticksLeft);

        assertEquals(SpikeTrap.Phase.WARNING, restored.phase());
        assertEquals(ticksLeft, restored.ticksRemaining());
    }

    @Test
    void aRestoredSpikeCannotBePutPastTheEndOfItsPhase() {
        SpikeTrap trap = new SpikeTrap(SPOT);
        trap.restoreTo(SpikeTrap.Phase.WARNING, 9999);

        assertEquals(SpikeTrap.Phase.WARNING, trap.phase());
        assertEquals(GameConfig.SPIKE_WARNING_TICKS, trap.ticksRemaining(),
                "The countdown should be clipped to the length of the phase");
    }
}
