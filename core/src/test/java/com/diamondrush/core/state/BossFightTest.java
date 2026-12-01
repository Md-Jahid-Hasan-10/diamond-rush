package com.diamondrush.core.state;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.LevelLoader;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for fighting the Guardian.
 *
 * <p>These go through the rules rather than the boss on its own, because the
 * interesting parts of the fight are the rules around it: the hammer has to
 * be swung at the right tile, and the exit has to stay shut until the boss
 * is dead.
 */
class BossFightTest {

    /**
     * A room with a boss that walks between two tiles.
     *
     * <pre>
     * ##########
     * #........#
     * #........#
     * ##########
     * </pre>
     *
     * <p>The boss starts at (5,1) and walks to (7,1). The player starts at
     * (1,1) with the hammer.
     */
    private static final String ARENA = """
            name=Arena

            @##########
            #........#
            #........#
            ##########

            player=1,1
            hammer=2,1
            boss=5,1
            bossroute=5,1>7,1
            """;

    /**
     * The same room, but with an exit.
     *
     * <pre>
     * ##########
     * #......X.#
     * #........#
     * ##########
     * </pre>
     */
    private static final String ARENA_WITH_EXIT = """
            name=Arena with an exit

            @##########
            #......X.#
            #........#
            ##########

            player=1,1
            hammer=2,1
            boss=5,1
            bossroute=5,1>7,1
            """;

    private static StageState arena() {
        return new StageState(LevelLoader.load(ARENA).stage(0));
    }

    private static StageState arenaWithExit() {
        return new StageState(LevelLoader.load(ARENA_WITH_EXIT).stage(0));
    }

    /** Walks one step and waits for it to finish. */
    private static void step(StageState state, Direction direction) {
        state.tick(direction);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
    }

    /**
     * Runs the stage until the boss opens up at a given tile.
     *
     * <p>The boss only opens when it arrives at a waypoint, so waiting for it
     * to open somewhere is not enough: the player has to know <i>where</i> it
     * will open, because that is where they have to be standing.
     */
    private static void waitForTheBossToOpenAt(StageState state, Pos waypoint) {
        Boss boss = state.boss();
        int patience = (GameConfig.BOSS_MOVE_TICKS + GameConfig.BOSS_VULNERABLE_TICKS) * 6;
        for (int i = 0; i < patience; i++) {
            if (boss.isVulnerable() && boss.position().equals(waypoint)) {
                return;
            }
            state.tick();
        }
        throw new AssertionError("The boss never opened at " + waypoint);
    }

    /**
     * Waits for the next opening, ignoring the one that is already open.
     *
     * <p>The open window is shorter than the hammer's cooldown, so there is
     * only one hit in each opening.
     */
    private static void waitForTheNextOpeningAt(StageState state, Pos waypoint) {
        Boss boss = state.boss();
        while (boss.isVulnerable()) {
            state.tick();
        }
        waitForTheBossToOpenAt(state, waypoint);
    }

    /** Swings the hammer at the tile the player is facing. */
    private static void swing(StageState state) {
        state.swingHammer();
    }

    /**
     * Kills the boss the way the player would.     *
     * <p>The boss can only be hurt while it is open, so each hit has to wait
     * for an opening. Hitting it directly with {@code hurt()} would not
     * work, because that call does nothing while the boss's plates are shut.
     *
     * @param state the stage the boss is in
     * @param waypoint where the boss opens up
     */
    private static void killTheBoss(StageState state, Pos waypoint) {
        Boss boss = state.boss();
        while (!boss.isDefeated()) {
            waitForTheNextOpeningAt(state, waypoint);
            boss.hurt();
        }
    }

    @Test
    void theStageHasABoss() {
        StageState state = arena();

        assertTrue(state.hasBoss());
        assertNotNull(state.boss());
        assertEquals(new Pos(5, 1), state.boss().position());
    }

    @Test
    void aStageWithNoBossHasNoBoss() {
        Level level = LevelLoader.load("""
                name=Plain

                @##########
                #........#
                ##########

                player=1,1
                """);

        StageState state = new StageState(level.stage(0));

        assertFalse(state.hasBoss());
        assertNull(state.boss());
    }

    @Test
    void theBossHasFullHealthAtTheStart() {
        StageState state = arena();

        assertEquals(GameConfig.BOSS_HEALTH, state.boss().health());
        assertFalse(state.bossDefeated());
    }

    @Test
    void thePlayerPicksTheHammerUp() {
        StageState state = arena();

        step(state, Direction.RIGHT);

        assertTrue(state.hasHammer(), "The player should have the hammer");
    }

    @Test
    void aSwingAtAClosedBossDoesNothing() {
        StageState state = arena();
        step(state, Direction.RIGHT);

        // Wait for the boss to start walking, so it is definitely closed.
        state.tick();
        assertFalse(state.boss().isVulnerable());

        // Stand next to the boss and face it. The player is placed rather
        // than walked there, because the boss walks too and the two would
        // never line up by accident.
        state.player().teleportTo(new Pos(4, 1));
        state.player().face(Direction.RIGHT);

        swing(state);

        assertEquals(GameConfig.BOSS_HEALTH, state.boss().health(),
                "A swing at a closed boss does nothing");
        assertTrue(state.events().contains(StageState.Event.BOSS_BLOCKED));
    }

    @Test
    void aSwingAtAnOpenBossHurtsIt() {
        StageState state = arena();
        step(state, Direction.RIGHT);

        // The boss opens at (7,1), so the player waits there.
        waitForTheBossToOpenAt(state, new Pos(7, 1));
        assertTrue(state.boss().isVulnerable());
        assertEquals(new Pos(7, 1), state.boss().position());

        // The player has to be at (6,1) to swing at it. The boss blocks the
        // way, so the player goes round it: down, along, and up again.
        step(state, Direction.DOWN);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.UP);
        assertEquals(new Pos(6, 1), state.player().position());
        // The player came up from below, so turn them to face the boss.
        state.player().face(Direction.RIGHT);

        // The open window may have run out while the player was walking
        // round, so wait for the next one before swinging. The window is
        // shorter than the hammer's cooldown, so there is only one hit in
        // each opening.
        waitForTheNextOpeningAt(state, new Pos(7, 1));

        swing(state);

        assertEquals(GameConfig.BOSS_HEALTH - 1, state.boss().health(),
                "The swing should have hurt the boss");
        assertTrue(state.events().contains(StageState.Event.BOSS_HURT));
    }

    @Test
    void theBossReportsWhenItOpens() {
        StageState state = arena();

        boolean sawOpening = false;
        for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS + 5; i++) {
            state.tick();
            if (state.events().contains(StageState.Event.BOSS_OPENED)) {
                sawOpening = true;
                break;
            }
        }

        assertTrue(sawOpening, "The stage should report the boss opening");
    }

    @Test
    void theExitIsSealedWhileTheBossIsAlive() {
        StageState state = arenaWithExit();

        assertTrue(state.isExitSealed(), "The exit starts shut");
    }

    @Test
    void aStageWithNoBossIsNeverSealed() {
        Level level = LevelLoader.load("""
                name=Plain

                @##########
                #......X.#
                ##########

                player=1,1
                """);

        StageState state = new StageState(level.stage(0));

        assertFalse(state.isExitSealed());
    }

    @Test
    void theExitOpensWhenTheBossIsDefeated() {
        StageState state = arenaWithExit();

        // Kill the boss by hand, because the test is about the exit and not
        // about how the player lands the hits.
        killTheBoss(state, new Pos(7, 1));
        state.setBossDefeated(true);

        assertFalse(state.isExitSealed(), "The exit opens once the boss is dead");
    }

    @Test
    void theBossBlocksThePlayer() {
        StageState state = arena();
        step(state, Direction.RIGHT);

        // The boss starts at (5,1). The player is put at (4,1) and tries to
        // walk into it. The boss is placed and the player is placed, so the
        // test does not depend on where the boss happens to be walking.
        state.player().teleportTo(new Pos(4, 1));

        step(state, Direction.RIGHT);

        assertEquals(new Pos(4, 1), state.player().position(),
                "The player cannot walk through the boss");
    }

    @Test
    void aDeadBossNoLongerBlocksThePlayer() {
        StageState state = arena();
        step(state, Direction.RIGHT);
        // Kill it outright, the way the player would have to.
        killTheBoss(state, new Pos(7, 1));

        // The boss is dead, so it no longer blocks anybody. The player walks
        // all the way along the row to the far end.
        for (int i = 0; i < 8; i++) {
            step(state, Direction.RIGHT);
        }

        assertEquals(new Pos(8, 1), state.player().position(),
                "Once the boss is dead the player can walk through where it was");
    }
}
