package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.state.StageState;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fights the Guardian in each of the three real levels.
 *
 * <p>The three fights are the same fight with a bigger boss: the Guardian
 * walks a longer route and takes more hits. The rules around it never
 * change, so these tests check the things that do change - the health, the
 * route, and the number of hits it takes to finish the job.
 *
 * <p>Each level is fought on its own here, in the arena stage on its own, so
 * a failure says which fight went wrong rather than which walk went wrong.
 */
class BossCampaignTest {

    private static final Path LEVELS = Paths.get("..", "assets", "levels");

    /** How many ticks we let the boss take before we give up on it opening. */
    private static final int PATIENCE = (GameConfig.BOSS_MOVE_TICKS
            + GameConfig.BOSS_VULNERABLE_TICKS) * 8;

    /**
     * The three arenas, each with the health of its boss and the waypoints
     * it walks between.
     */
    private static final List<Object[]> ARENAS = List.of(
            new Object[]{"level1.txt", 3, List.of(new Pos(8, 3), new Pos(14, 3))},
            new Object[]{"level2.txt", 4, List.of(
                    new Pos(7, 4), new Pos(7, 2), new Pos(13, 2))},
            new Object[]{"level3.txt", 5, List.of(
                    new Pos(6, 5), new Pos(6, 2), new Pos(16, 2), new Pos(16, 5))});

    /** Loads the last stage of a level, which is where the boss is. */
    private static StageState arena(String fileName) {
        Path path = LEVELS.resolve(fileName);
        try {
            String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            Level level = LevelLoader.load(text);
            return new StageState(level.stage(level.stageCount() - 1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Waits until the Guardian is standing still with its plates open.
     */
    private static void waitForTheBossToOpen(StageState state) {
        Boss boss = state.boss();
        for (int ticks = 0; ticks < PATIENCE; ticks++) {
            state.tick();
            if (boss.isVulnerable()) {
                return;
            }
        }
        throw new AssertionError("The boss never opened up");
    }

    /**
     * Waits until the Guardian opens up at a particular waypoint.
     *
     * <p>The player has to know where it will open, because that is where
     * they have to be standing.
     */
    private static void waitForTheBossToOpenAt(StageState state, Pos waypoint) {
        Boss boss = state.boss();
        for (int ticks = 0; ticks < PATIENCE; ticks++) {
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

    @Test
    void everyArenaHasABossWithTheRightHealth() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];
            int health = (Integer) arena[1];

            StageState state = arena(file);

            assertTrue(state.hasBoss(), file + " should have a boss");
            assertEquals(health, state.boss().health(),
                    file + " should have a boss that takes " + health + " hits");
        }
    }

    @Test
    void everyArenaHasTheRightRoute() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];
            @SuppressWarnings("unchecked")
            List<Pos> route = (List<Pos>) arena[2];

            StageState state = arena(file);

            assertEquals(route, state.boss().route(),
                    file + " should walk the route it was given");
        }
    }

    @Test
    void everyArenaBarsItsExitUntilTheBossIsDead() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];

            StageState state = arena(file);

            assertTrue(state.isExitSealed(),
                    file + " should bar the exit while the boss lives");
        }
    }

    @Test
    void everyArenaHasAHammerOnTheFloor() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];

            StageState state = arena(file);

            assertFalse(state.hasHammer(),
                    file + " should start the player empty handed");
            // The hammer is on the floor at the entrance, two tiles along
            // from where the player starts. The player picks it up by
            // standing on it.
            state.player().teleportTo(new Pos(3, 1));
            state.tick();
            assertTrue(state.hasHammer(),
                    file + " should have a hammer the player can pick up");
        }
    }

    @Test
    void aFreshGuardianInEveryArenaIsClosedUp() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];

            StageState state = arena(file);

            assertFalse(state.boss().isVulnerable(),
                    file + " should start with the boss closed up");
        }
    }

    @Test
    void everyGuardianOpensUpSomewhereOnItsRoute() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];
            @SuppressWarnings("unchecked")
            List<Pos> route = (List<Pos>) arena[2];

            StageState state = arena(file);
            Boss boss = state.boss();

            waitForTheBossToOpen(state);

            assertTrue(boss.isVulnerable(), file + " should open the boss up");
            assertTrue(route.contains(boss.position()),
                    file + " should open at one of its waypoints");
        }
    }

    /**
     * Puts the player on the hammer, so the player is holding it.
     *
     * <p>The hammer is the only thing that can hurt the Guardian, so every
     * test that swings at it needs the player to be holding the hammer
     * first.
     */
    private static void takeTheHammer(StageState state) {
        state.player().teleportTo(new Pos(3, 1));
        state.tick();
        assertTrue(state.hasHammer(), "The player should have the hammer");
    }

    @Test
    void aSwingAtAnOpenGuardianHurtsItInEveryArena() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];
            @SuppressWarnings("unchecked")
            List<Pos> route = (List<Pos>) arena[2];
            int health = (Integer) arena[1];

            StageState state = arena(file);
            takeTheHammer(state);
            // The player is put next to the boss rather than walked there,
            // because the boss walks too and the two would never line up by
            // accident.
            Pos waypoint = route.get(0);
            waitForTheBossToOpenAt(state, waypoint);
            Pos fightingTile = waypoint.offset(Direction.LEFT);
            state.player().teleportTo(fightingTile);
            state.player().face(Direction.RIGHT);

            state.swingHammer();

            assertEquals(health - 1, state.boss().health(),
                    file + " should take a hit while the boss is open");
            assertTrue(state.events().contains(StageState.Event.BOSS_HURT),
                    file + " should report the hit landing");
        }
    }

    @Test
    void everyGuardianDiesAndThenItsExitOpens() {
        for (Object[] arena : ARENAS) {
            String file = (String) arena[0];
            @SuppressWarnings("unchecked")
            List<Pos> route = (List<Pos>) arena[2];
            int health = (Integer) arena[1];

            StageState state = arena(file);
            takeTheHammer(state);
            Boss boss = state.boss();

            int hits = 0;
            for (int attempt = 0; attempt < health * 4 && !boss.isDefeated(); attempt++) {
                waitForTheNextOpeningAt(state, route.get(0));
                Pos fightingTile = route.get(0).offset(Direction.LEFT);
                state.player().teleportTo(fightingTile);
                state.player().face(Direction.RIGHT);
                state.swingHammer();
                if (state.events().contains(StageState.Event.BOSS_HURT)) {
                    hits++;
                }
            }

            assertEquals(health, hits, file + " should take " + health + " hits to kill");
            assertTrue(boss.isDefeated(), file + " should end up dead");
            assertFalse(state.isExitSealed(), file + " should open the exit once the boss is dead");
        }
    }
}
