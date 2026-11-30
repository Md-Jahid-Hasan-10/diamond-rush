package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Pos;

/**
 * A timed spike: a trap that comes out of the floor on a cycle.
 *
 * <p>The trap has three phases:
 *
 * <ul>
 *   <li><b>Down</b>. The spikes are in the floor and the tile is safe to
 *       stand on.</li>
 *   <li><b>Warning</b>. The spikes are about to come out. The tile is still
 *       safe, but the renderer flashes it so the player knows to move.</li>
 *   <li><b>Out</b>. The spikes are up and the tile is deadly.</li>
 * </ul>
 *
 * <p>The warning is the whole point. A spike that appeared with no warning
 * would be a trap the player could not react to, which is not a puzzle but
 * an ambush. With the warning, the player has to time the walk.
 *
 * <p>Every timed spike in a stage shares the same clock, so they all go out
 * together. That makes a row of them a rhythm the player learns rather than a
 * set of independent timers.
 *
 * <p>The whole cycle is {@link GameConfig#SPIKE_PERIOD_TICKS} ticks long,
 * and the warning takes the last {@link GameConfig#SPIKE_WARNING_TICKS} of
 * them. The rest is split between the time the spikes are down and the time
 * they are out.
 */
public final class SpikeTrap {

    /** What the trap is doing right now. */
    public enum Phase {
        /** The spikes are in the floor. The tile is safe. */
        DOWN,
        /** The spikes are about to come out. The tile is still safe. */
        WARNING,
        /** The spikes are up. The tile is deadly. */
        OUT
    }

    /** Where the trap is. */
    private final Pos position;

    /** What the trap is doing right now. */
    private Phase phase = Phase.DOWN;

    /**
     * Ticks left in the current phase.
     *
     * <p>This counts down to the end of the phase. When it reaches zero the
     * trap moves on to the next one.
     */
    private int ticksRemaining;

    public SpikeTrap(Pos position) {
        this.position = position;
        // The trap starts down, with the whole down phase still to run.
        this.ticksRemaining = downTicks();
    }

    /** Where the trap is. */
    public Pos position() {
        return position;
    }

    /** What the trap is doing right now. */
    public Phase phase() {
        return phase;
    }

    /**
     * True if the spikes are up right now.
     *
     * <p>This is what kills the player. The warning phase is not deadly: the
     * spikes have not come out yet, and a player who moves during the
     * warning should not be punished for it.
     */
    public boolean isOut() {
        return phase == Phase.OUT;
    }

    /**
     * True if the trap is about to fire.
     *
     * <p>The renderer flashes the spike during this window so the player
     * gets a heads up.
     */
    public boolean isWarning() {
        return phase == Phase.WARNING;
    }

    /**
     * How far through the warning the trap is, from 0 to 1.
     *
     * <p>Zero is the start of the warning and one is the moment before the
     * spikes come out. The renderer uses this to make the flash speed up as
     * the spikes get closer, which reads as urgency.
     */
    public float warningProgress() {
        if (!isWarning()) {
            return 0f;
        }
        return progressOf(GameConfig.SPIKE_WARNING_TICKS);
    }

    /**
     * How far through the current phase the trap is, from 0 to 1.
     *
     * <p>Zero is the start of the phase and one is the end of it.
     */
    public float phaseProgress() {
        return progressOf(phaseTicks(phase));
    }

    /**
     * How far through a phase of the given length the trap is.
     *
     * <p>The phase lasts {@code length} ticks, and the last of those ticks
     * is the one the trap reports as fully through the phase. The renderer
     * relies on that: the warning flash is at its brightest on the tick
     * before the spikes come out.
     */
    private float progressOf(int length) {
        if (length <= 1) {
            // A phase of a single tick is over as soon as it starts.
            return 1f;
        }
        return Math.min(1f, (length - ticksRemaining) / (float) (length - 1));
    }

    /** Ticks left in the current phase. */
    public int ticksRemaining() {
        return ticksRemaining;
    }

    /**
     * Advances the trap by one tick.
     *
     * <p>When the current phase runs out, the trap moves on to the next one
     * and the countdown starts again.
     */
    public void tick() {
        if (ticksRemaining > 0) {
            ticksRemaining--;
        }
        if (ticksRemaining == 0) {
            phase = nextPhase(phase);
            ticksRemaining = phaseTicks(phase);
        }
    }

    /**
     * Works out which phase comes after the given one.
     *
     * <p>The order is down, warning, out, and then back to down.
     */
    private static Phase nextPhase(Phase phase) {
        return switch (phase) {
            case DOWN -> Phase.WARNING;
            case WARNING -> Phase.OUT;
            case OUT -> Phase.DOWN;
        };
    }

    /**
     * How many ticks a phase lasts.
     *
     * <p>The warning has a fixed length. The out phase and the down phase
     * share whatever is left of the period, and they split it evenly. The
     * cycle is down, then warning, then out, so the three lengths always add
     * up to the whole period.
     */
    private static int phaseTicks(Phase phase) {
        return switch (phase) {
            case WARNING -> GameConfig.SPIKE_WARNING_TICKS;
            case OUT, DOWN -> restTicks() / 2;
        };
    }

    /** How many ticks the down and out phases share between them. */
    private static int restTicks() {
        return Math.max(2, GameConfig.SPIKE_PERIOD_TICKS - GameConfig.SPIKE_WARNING_TICKS);
    }

    /** How many ticks the down phase lasts. */
    private static int downTicks() {
        return phaseTicks(Phase.DOWN);
    }

    /**
     * Puts the trap back into a known state.
     *
     * <p>Used when a checkpoint snapshot is restored, so the spikes are
     * exactly where they were when the snapshot was taken.
     *
     * @param phase the phase the trap was in
     * @param ticksRemaining the ticks left in that phase
     */
    public void restoreTo(Phase phase, int ticksRemaining) {
        this.phase = phase;
        int max = phaseTicks(phase);
        this.ticksRemaining = Math.max(0, Math.min(ticksRemaining, max));
    }

    @Override
    public String toString() {
        return "Spike trap at " + position + " " + phase;
    }
}
