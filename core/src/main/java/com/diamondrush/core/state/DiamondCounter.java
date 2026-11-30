package com.diamondrush.core.state;

/**
 * Counts the diamonds the player has collected.
 *
 * <p>The rule from the brief is: <i>diamonds collected after a checkpoint are
 * restored if the player dies and respawns, so they cannot be counted twice.
 * Diamonds collected before the checkpoint stay collected.</i>
 *
 * <p>That sounds like it needs a list of every diamond ever collected, but
 * it does not. Two counters are enough, and they make the rule automatic:
 *
 * <ul>
 *   <li>{@code banked} - diamonds collected <i>before</i> the last
 *       checkpoint. These survive death.</li>
 *   <li>{@code sinceCheckpoint} - diamonds collected <i>after</i> the last
 *       checkpoint. These are lost on death.</li>
 * </ul>
 *
 * <p>The total collected is the sum of the two. Because a diamond that is
 * banked is moved out of the second counter, no diamond is ever in both at
 * once, so nothing can be counted twice. Restoring on death is just setting
 * the second counter back to zero.
 */
public final class DiamondCounter {

    /** Diamonds collected before the last checkpoint. These survive death. */
    private int banked;

    /** Diamonds collected after the last checkpoint. These are lost on death. */
    private int sinceCheckpoint;

    /**
     * Records that a diamond was collected.
     *
     * @return the new total collected
     */
    public int collect() {
        sinceCheckpoint++;
        return total();
    }

    /**
     * The total number of diamonds collected.
     *
     * <p>This is what the counter in the corner of the screen shows.
     */
    public int total() {
        return banked + sinceCheckpoint;
    }

    /** Diamonds collected before the last checkpoint. */
    public int banked() {
        return banked;
    }

    /** Diamonds collected after the last checkpoint. */
    public int sinceCheckpoint() {
        return sinceCheckpoint;
    }

    /**
     * Called when the player reaches a checkpoint.
     *
     * <p>Everything collected so far becomes banked, so it survives death.
     */
    public void reachCheckpoint() {
        banked += sinceCheckpoint;
        sinceCheckpoint = 0;
    }

    /**
     * Called when the player dies.
     *
     * <p>The diamonds collected since the last checkpoint are lost. The
     * banked ones stay.
     */
    public void onDeath() {
        sinceCheckpoint = 0;
    }

    /**
     * Sets the counters directly.
     *
     * <p>Used when restoring a checkpoint snapshot.
     */
    public void restore(int banked, int sinceCheckpoint) {
        this.banked = banked;
        this.sinceCheckpoint = sinceCheckpoint;
    }

    @Override
    public String toString() {
        return "Diamonds " + total() + " (" + banked + " banked, "
                + sinceCheckpoint + " since checkpoint)";
    }
}
