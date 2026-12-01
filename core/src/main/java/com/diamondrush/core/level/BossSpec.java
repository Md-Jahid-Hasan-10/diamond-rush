package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where a boss starts and where it walks.
 *
 * <p>A boss patrols a route of waypoints. It walks from one to the next and
 * stops at each one, which is when it opens up and can be hurt. The route is
 * walked back and forth, so the windows come at regular intervals and the
 * fight is a timing puzzle rather than a chase.
 *
 * <p>A boss with no route just sits where it was put and stays open, so a
 * level author can write a simple stand-and-hit fight if they want one.
 */
public final class BossSpec {

    private final Pos start;
    private final List<Pos> route;

    /** How many hits the boss takes to kill it. */
    private final int maxHealth;

    public BossSpec(Pos start, List<Pos> route) {
        this(start, route, GameConfig.BOSS_HEALTH);
    }

    public BossSpec(Pos start, List<Pos> route, int maxHealth) {
        this.start = start;
        this.route = new ArrayList<>(route);
        // The route always has at least the starting tile in it, so the boss
        // always knows where it is.
        if (this.route.isEmpty()) {
            this.route.add(start);
        }
        // A boss with no health could never be killed, so one is the floor.
        this.maxHealth = Math.max(1, maxHealth);
    }

    /**
     * How many hits the boss takes to kill it.
     *
     * <p>This is the same for the whole fight. The boss is never healed, so
     * this is both its starting health and its maximum.
     */
    public int maxHealth() {
        return maxHealth;
    }

    /** The tile the boss starts on. */
    public Pos start() {
        return start;
    }

    /**
     * The waypoints of the route, in order.
     *
     * <p>The first one is the tile the boss starts on. The route is walked
     * back and forth.
     */
    public List<Pos> route() {
        return Collections.unmodifiableList(route);
    }

    /** True if the boss has anywhere to walk. */
    public boolean hasRoute() {
        return route.size() > 1;
    }
}
