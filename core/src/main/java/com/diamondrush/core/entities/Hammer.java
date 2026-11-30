package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;

/**
 * The hammer the player picks up.
 *
 * <p>The hammer does two things:
 *
 * <ul>
 *   <li>It kills a snake in the tile the player is facing.</li>
 *   <li>It breaks a cracked wall in the tile the player is facing.</li>
 * </ul>
 *
 * <p>After a swing the hammer needs time to recharge. Without that, the
 * player could swing on every tick and kill any snake they stood next to,
 * which would make snakes pointless. The cooldown is the reason a snake is
 * a threat: by the time the hammer is ready, the snake has moved.
 */
public final class Hammer {

    /** Ticks left before the hammer can be swung again. */
    private int cooldownTicksRemaining;

    /** True once the player has picked the hammer up. */
    private boolean held;

    /**
     * The number of ticks the hammer has left to recharge.
     *
     * <p>Zero means the hammer is ready.
     */
    public int cooldownTicksRemaining() {
        return cooldownTicksRemaining;
    }

    /** True when the hammer is ready to swing. */
    public boolean isReady() {
        return cooldownTicksRemaining <= 0;
    }

    /** True once the player has picked the hammer up. */
    public boolean isHeld() {
        return held;
    }

    /** Picks the hammer up. */
    public void pickUp() {
        held = true;
    }

    /**
     * Tries to swing the hammer.
     *
     * @return true if the swing happened, false if the hammer is still
     *         recharging
     */
    public boolean trySwing() {
        if (!held || !isReady()) {
            return false;
        }
        cooldownTicksRemaining = GameConfig.HAMMER_COOLDOWN_TICKS;
        return true;
    }

    /** Advances the cooldown by one tick. */
    public void tick() {
        if (cooldownTicksRemaining > 0) {
            cooldownTicksRemaining--;
        }
    }

    /** Puts the hammer back where it started, as a checkpoint restore does. */
    public void reset() {
        held = false;
        cooldownTicksRemaining = 0;
    }

    @Override
    public String toString() {
        return "Hammer held=" + held + " cooldown=" + cooldownTicksRemaining;
    }
}
