package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.BossSpec;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Guardian of the Deep: a big armoured enemy that walks a fixed route.
 *
 * <p>The Guardian is armoured while it is walking. Its stone plates are shut,
 * and the hammer bounces off them. When it reaches a waypoint it stops and
 * opens up: its core glows, and for a short window the hammer can hurt it.
 * Then it closes up again and sets off along the route.
 *
 * <p>That is the whole fight. The player cannot hurt the boss at any moment
 * they choose, so the puzzle is not "hit it four times" but "be standing in
 * front of it, facing it, at the moment it stops". The windows come at
 * regular intervals, so the fight is a timing puzzle rather than a scramble.
 *
 * <p>Like the player and the snakes, the Guardian keeps both its current and
 * its previous position, so the renderer can slide it from one tile to the
 * next rather than teleporting it.
 */
public final class Boss {

    private final BossSpec spec;

    /** How much health the boss has left. Zero means it is dead. */
    private int health;

    /** The health the boss started with. */
    private final int maxHealth;

    /**
     * Which waypoint of the route the boss is heading for.
     *
     * <p>It starts at zero, which is the tile it was placed on.
     */
    private int routeIndex;

    /** The tile the boss is on right now. */
    private Pos position;

    /** The tile the boss was on before the current step. */
    private Pos previousPosition;

    /** Which way along the route the boss is walking. */
    private int direction = 1;

    /**
     * Ticks left before the boss takes its next step.
     *
     * <p>The boss slides from one tile to the next over this many ticks,
     * exactly like a boulder or a snake.
     */
    private int moveTicksRemaining;

    /**
     * Ticks left in the current open window.
     *
     * <p>Zero means the boss is closed up and cannot be hurt. The countdown
     * is set when the boss stops at a waypoint.
     */
    private int vulnerableTicksRemaining;

    public Boss(BossSpec spec) {
        this(spec, GameConfig.BOSS_HEALTH);
    }

    public Boss(BossSpec spec, int maxHealth) {
        this.spec = spec;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.position = spec.start();
        this.previousPosition = position;
        this.moveTicksRemaining = GameConfig.BOSS_MOVE_TICKS;
    }

    /** The tile the boss is on right now. */
    public Pos position() {
        return position;
    }

    /** The tile the boss was on before the current step. */
    public Pos previousPosition() {
        return previousPosition;
    }

    /** The waypoints of the route the boss walks. */
    public List<Pos> route() {
        return Collections.unmodifiableList(spec.route());
    }

    /** How much health the boss has left. */
    public int health() {
        return health;
    }

    /** The health the boss started with. */
    public int maxHealth() {
        return maxHealth;
    }

    /** True once the boss has run out of health. */
    public boolean isDefeated() {
        return health <= 0;
    }

    /**
     * True while the boss is open up and can be hurt.
     *
     * <p>The boss is only vulnerable while it is standing still at a
     * waypoint. While it is walking, or after the window has closed, the
     * hammer bounces off its plates.
     */
    public boolean isVulnerable() {
        return !isDefeated() && vulnerableTicksRemaining > 0;
    }

    /**
     * Ticks left in the current open window.
     *
     * <p>Zero means the boss is closed up.
     */
    public int vulnerableTicksRemaining() {
        return vulnerableTicksRemaining;
    }

    /**
     * How far through the current open window we are, from 0 to 1.
     *
     * <p>The renderer uses this to fade the glow, so the player can see the
     * window closing and get ready for the next one.
     */
    public float vulnerableProgress() {
        if (!isVulnerable()) {
            return 0f;
        }
        return 1f - (vulnerableTicksRemaining / (float) GameConfig.BOSS_VULNERABLE_TICKS);
    }

    /** True while the boss is between two tiles. */
    public boolean isMoving() {
        return !previousPosition.equals(position);
    }

    /**
     * Which waypoint the boss is heading for.
     *
     * <p>The checkpoint snapshot records this, so a restored boss carries on
     * from the same place in its route rather than starting it again.
     */
    public int routeIndex() {
        return routeIndex;
    }

    /**
     * The direction the boss is facing.
     *
     * <p>The boss always looks the way it is about to walk. When it is
     * moving that is the way it is travelling, and when it has stopped at a
     * waypoint it is the way it will set off again once the window closes.
     *
     * <p>This matters because it tells the player where to stand. The boss
     * opens up facing one way, and the player has to be on that side to
     * swing at it. If the boss were to turn around when it stopped, the
     * player would have to keep working out which side to be on.
     */
    public Direction facing() {
        if (isMoving()) {
            return directionTowards(position, previousPosition);
        }
        // The boss has stopped, so it looks towards the waypoint it will
        // walk to next.
        Pos next = waypointAt(routeIndex + direction);
        if (next == null) {
            // There is nowhere to go, so it looks where it came from.
            Pos previous = waypointAt(routeIndex - direction);
            if (previous == null) {
                return Direction.DOWN;
            }
            return directionTowards(position, previous);
        }
        return directionTowards(position, next);
    }

    /**
     * Advances the boss by one tick.
     *
     * <p>The boss takes one step along its route every
     * {@link GameConfig#BOSS_MOVE_TICKS} ticks. When it arrives at a
     * waypoint it stops and opens up for
     * {@link GameConfig#BOSS_VULNERABLE_TICKS} ticks, and then sets off
     * again.
     *
     * <p>The step itself is instant, exactly like the player's and the
     * snakes'. The renderer slides the boss across, so it never jumps.
     */
    public void tick() {
        if (isDefeated()) {
            return;
        }

        // The open window runs down first. While it is open the boss does
        // not move, so the player has a fixed target to aim at.
        if (vulnerableTicksRemaining > 0) {
            vulnerableTicksRemaining--;
            if (vulnerableTicksRemaining == 0) {
                // The window closed. The boss sets off again.
                moveTicksRemaining = GameConfig.BOSS_MOVE_TICKS;
            }
            return;
        }

        if (moveTicksRemaining <= 0) {
            return;
        }
        moveTicksRemaining--;
        if (moveTicksRemaining == 0) {
            advance();
        }
    }

    /**
     * Moves the boss on to the next waypoint of its route.
     *
     * <p>When it arrives it stops and opens up. The route is walked back and
     * forth, so the boss keeps coming back to the same places and the
     * windows stay regular.
     */
    private void advance() {
        List<Pos> route = spec.route();
        if (route.size() < 2) {
            // A boss with nowhere to walk just sits and stays open, so it
            // can still be fought.
            vulnerableTicksRemaining = GameConfig.BOSS_VULNERABLE_TICKS;
            return;
        }

        int next = routeIndex + direction;
        if (next < 0 || next >= route.size()) {
            // The end of the route. The boss turns around and walks back.
            direction = -direction;
            next = routeIndex + direction;
            if (next < 0 || next >= route.size()) {
                // A route of a single tile. The boss stays where it is.
                moveTicksRemaining = GameConfig.BOSS_MOVE_TICKS;
                return;
            }
        }

        routeIndex = next;
        previousPosition = position;
        position = route.get(routeIndex);

        // Arriving at a waypoint is what opens the boss up. This is the
        // moment the player is waiting for.
        vulnerableTicksRemaining = GameConfig.BOSS_VULNERABLE_TICKS;
    }

    /**
     * Hurts the boss.
     *
     * <p>Nothing happens unless the boss is open. A swing at a closed boss
     * bounces off the plates.
     *
     * @return true if the boss was hurt
     */
    public boolean hurt() {
        if (!isVulnerable()) {
            return false;
        }
        health--;
        if (health <= 0) {
            health = 0;
            vulnerableTicksRemaining = 0;
        }
        return true;
    }

    /**
     * Puts the boss back on a particular waypoint of its route.
     *
     * <p>Used by the checkpoint snapshot to put the boss back where it was,
     * with the health it had at the time.
     */
    public void restoreTo(int routeIndex, Pos target, int health,
                           int vulnerableTicksRemaining) {
        if (routeIndex >= 0 && routeIndex < spec.route().size()) {
            this.routeIndex = routeIndex;
            this.position = target;
        }
        this.previousPosition = this.position;
        this.health = Math.max(0, Math.min(health, maxHealth));
        this.vulnerableTicksRemaining = Math.max(0, vulnerableTicksRemaining);
        // The boss gets a whole move before it sets off again, so a restored
        // boss does not hop away the instant the player comes back.
        this.moveTicksRemaining = GameConfig.BOSS_MOVE_TICKS;
    }

    /** The waypoint at an index, or null if the index is out of range. */
    private Pos waypointAt(int index) {
        List<Pos> route = spec.route();
        if (index < 0 || index >= route.size()) {
            return null;
        }
        return route.get(index);
    }

    /** The direction that leads from one tile to another. */
    private static Direction directionTowards(Pos from, Pos to) {
        if (to == null) {
            return Direction.DOWN;
        }
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }

    @Override
    public String toString() {
        return "Boss at " + position + " health=" + health
                + (isVulnerable() ? " open" : " closed");
    }
}
