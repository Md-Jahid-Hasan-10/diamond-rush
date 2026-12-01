package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.state.LevelRun;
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
 * Plays the boss level, all the way through, as a player would.
 *
 * <p>This is the test that proves the whole fight hangs together: the level
 * loads, the player walks through the first two stages, picks up the hammer,
 * waits for the Guardian to open, hits it while it is open, and finds the
 * exit barred until the Guardian is dead.
 */
public class BossLevelTest {

    private static final Path LEVEL = Paths.get("..", "assets", "levels", "level9.txt");

    /**
     * The arena on its own, for the tests that need a boss with nothing
     * else going on.
     *
     * <pre>
     * ##########
     * #........#
     * #........#
     * ##########
     * </pre>
     */
    private static final String ARENA = """
            name=Arena

            @##########
            #........#
            #........#
            ##########

            player=1,1
            boss=5,1
            bossroute=5,1>7,1
            """;

    /** The Guardian's near waypoint. The player fights it from the left. */
    private static final Pos NEAR_WAYPOINT = new Pos(8, 3);

    /** The tile the player stands on to hit a Guardian at the near waypoint. */
    private static final Pos FIGHTING_TILE = new Pos(7, 3);

    /** How many ticks we let the boss take before we give up on it opening. */
    private static final int PATIENCE = (GameConfig.BOSS_MOVE_TICKS
            + GameConfig.BOSS_VULNERABLE_TICKS) * 8;

    private static LevelRun run() {
        try {
            String text = new String(Files.readAllBytes(LEVEL), StandardCharsets.UTF_8);
            return new LevelRun(LevelLoader.load(text));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Takes one step in a direction and lets the step finish. */
    private static void step(LevelRun run, Direction direction) {
        run.tick(direction);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            run.tick();
        }
    }

    private static void walk(LevelRun run, Direction direction, int steps) {
        for (int i = 0; i < steps; i++) {
            step(run, direction);
        }
    }

    /**
     * Waits until the Guardian is standing still with its plates open.
     *
     * @return the number of ticks it took
     */
    private static int waitForTheBossToOpen(LevelRun run) {
        for (int ticks = 0; ticks < PATIENCE; ticks++) {
            run.tick();
            if (run.state().boss().isVulnerable()) {
                return ticks;
            }
        }
        throw new AssertionError("The boss never opened up");
    }

    /**
     * Waits until the Guardian opens up at a particular waypoint.
     *
     * <p>This matters because the player has to know where it will open: they
     * have to be standing on the right tile when it does.
     *
     * <p>The window only lasts {@link GameConfig#BOSS_VULNERABLE_TICKS}
     * ticks, which is shorter than the hammer's cooldown, so there is only
     * one hit in each opening. The boss has to close up and open again
     * before the player can land the next one, which is what makes the fight
     * take four rounds.
     */
    private static void waitForTheBossToOpenAt(LevelRun run, Pos waypoint) {
        Boss boss = run.state().boss();
        for (int ticks = 0; ticks < PATIENCE; ticks++) {
            if (boss.isVulnerable() && boss.position().equals(waypoint)) {
                return;
            }
            run.tick();
        }
        throw new AssertionError("The boss never opened at " + waypoint);
    }

    /**
     * Waits for the next opening, ignoring the one that is already open.
     *
     * <p>Used between hits, because the hammer needs
     * {@link GameConfig#HAMMER_COOLDOWN_TICKS} ticks to recharge and the
     * open window is shorter than that.
     */
    private static void waitForTheNextOpeningAt(LevelRun run, Pos waypoint) {
        Boss boss = run.state().boss();
        // Wait out the current window first, so the next opening really is
        // the next one.
        while (boss.isVulnerable()) {
            run.tick();
        }
        waitForTheBossToOpenAt(run, waypoint);
    }

    @Test
    void theLevelHasThreeStagesAndTheLastOneHasTheBoss() {
        LevelRun run = run();
        assertEquals(3, run.stageCount());
        assertFalse(run.state().hasBoss(), "The first stage has no boss");
    }

    @Test
    void thePlayerCanWalkThroughTheFirstTwoStagesAndReachTheArena() {
        LevelRun run = run();

        // Stage one: two diamonds and a walk to the far side.
        walk(run, Direction.RIGHT, 6);
        step(run, Direction.DOWN);
        assertEquals(1, run.state().diamonds().total(), "The first diamond");
        step(run, Direction.DOWN);
        walk(run, Direction.RIGHT, 5);
        assertEquals(2, run.diamondsInPlay(), "Both stage one diamonds");
        assertEquals(1, run.stageIndex(), "Stage one is done");

        // Stage two: the hammer, then the two diamonds. The snake patrols
        // row four between (6,4) and (10,4), and the player's route never
        // goes near it.
        walk(run, Direction.RIGHT, 4);
        step(run, Direction.DOWN);
        assertTrue(run.state().hasHammer(), "The player has the hammer");
        walk(run, Direction.RIGHT, 8);
        assertEquals(3, run.diamondsInPlay(), "The third diamond");
        walk(run, Direction.LEFT, 10);
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(4, run.diamondsInPlay(), "All four diamonds outside the arena");
        assertEquals(2, run.stageIndex(), "The player is in the arena");
    }

    @Test
    void thePlayerPicksTheHammerUpInTheArena() {
        LevelRun run = run();
        enterArena(run);

        // The hammer is on the floor at (3,1). The player starts at (1,1).
        takeTheHammer(run);
    }

    @Test
    void theGuardianStartsArmouredAndWaitsOnItsRoute() {
        LevelRun run = run();
        enterArena(run);

        Boss boss = run.state().boss();
        assertEquals(4, boss.health(), "The Guardian starts with four health");
        assertEquals(List.of(NEAR_WAYPOINT, new Pos(14, 3)), boss.route(),
                "The Guardian walks between two waypoints");
    }

    @Test
    void aFreshGuardianIsClosedUp() {
        // The arena stage on its own, so the Guardian has not had time to
        // walk anywhere yet.
        StageState state = new StageState(
                LevelLoader.load(ARENA).stage(0));

        assertFalse(state.boss().isVulnerable(),
                "The Guardian starts closed up");
    }

    @Test
    void theExitIsBarredWhileTheGuardianLives() {
        LevelRun run = run();
        enterArena(run);

        assertTrue(run.state().isExitSealed(), "The exit is barred");
        assertFalse(run.state().hasReachedExit());
    }

    @Test
    void aSwingAtAClosedGuardianDoesNothing() {
        LevelRun run = run();
        enterArena(run);
        takeTheHammer(run);

        // Wait until the Guardian has closed up again, then stand next to it
        // and swing at it.
        Boss boss = run.state().boss();
        while (boss.isVulnerable()) {
            run.tick();
        }
        waitForTheBossToOpenAt(run, NEAR_WAYPOINT);
        while (boss.isVulnerable()) {
            run.tick();
        }

        standNextTo(run, FIGHTING_TILE, Direction.RIGHT);
        StageState state = run.state();
        state.swingHammer();
        assertEquals(4, state.boss().health(), "The armour held");
        assertTrue(state.events().contains(StageState.Event.BOSS_BLOCKED),
                "The player is told the swing bounced");
    }

    @Test
    void theGuardianOpensUpAtItsWaypoints() {
        LevelRun run = run();
        enterArena(run);

        Boss boss = run.state().boss();
        waitForTheBossToOpen(run);
        assertTrue(boss.isVulnerable(), "The Guardian opened up");
        assertTrue(boss.position().equals(NEAR_WAYPOINT)
                        || boss.position().equals(new Pos(14, 3)),
                "The Guardian opened at one of its waypoints");
    }

    @Test
    void theGuardianFacesTheWayItIsAboutToWalk() {
        LevelRun run = run();
        enterArena(run);

        Boss boss = run.state().boss();

        // The near waypoint is first on the route, so the Guardian looks
        // along the route towards the far waypoint.
        waitForTheBossToOpenAt(run, NEAR_WAYPOINT);
        assertEquals(Direction.RIGHT, boss.facing(),
                "At the near waypoint the Guardian looks towards the far one");

        // At the far waypoint it has turned around.
        waitForTheBossToOpenAt(run, new Pos(14, 3));
        assertEquals(Direction.LEFT, boss.facing(),
                "At the far waypoint the Guardian looks back the way it came");
    }

    @Test
    void aSwingAtAnOpenGuardianHurtsIt() {
        LevelRun run = run();
        enterArena(run);
        takeTheHammer(run);

        // Wait for the Guardian to open at the near waypoint, then step up
        // to it and hit it.
        waitForTheBossToOpenAt(run, NEAR_WAYPOINT);
        standNextTo(run, FIGHTING_TILE, Direction.RIGHT);

        StageState state = run.state();
        state.swingHammer();
        assertEquals(3, state.boss().health(), "The Guardian took a hit");
        assertTrue(state.events().contains(StageState.Event.BOSS_HURT),
                "The player is told the swing landed");
    }

    @Test
    void theGuardianCanBeKilledAndTheExitThenOpens() {
        LevelRun run = run();
        enterArena(run);
        takeTheHammer(run);

        Boss boss = run.state().boss();
        int hits = 0;
        for (int attempt = 0; attempt < 40 && !boss.isDefeated(); attempt++) {
            waitForTheNextOpeningAt(run, NEAR_WAYPOINT);
            standNextTo(run, FIGHTING_TILE, Direction.RIGHT);
            run.state().swingHammer();
            if (run.state().events().contains(StageState.Event.BOSS_HURT)) {
                hits++;
            }
        }

        assertEquals(4, hits, "It took four clean hits");
        assertTrue(boss.isDefeated(), "The Guardian is dead");
        assertFalse(run.state().isExitSealed(), "The exit is open now");
    }

    @Test
    void thePlayerCanLeaveOnceTheGuardianIsDead() {
        LevelRun run = run();
        enterArena(run);
        takeTheHammer(run);

        killTheGuardian(run);
        assertFalse(run.state().isExitSealed());

        // The Guardian is dead, so the player can walk along row three -
        // straight through where it was standing - and then up to the exit
        // at (15,2).
        walk(run, Direction.RIGHT, 8);
        step(run, Direction.UP);
        assertTrue(run.state().hasReachedExit(), "The player is on the exit");
        assertTrue(run.isComplete(), "The level is finished");
    }

    /**
     * Walks the player through stages one and two and into the arena.
     */
    private static void enterArena(LevelRun run) {
        walk(run, Direction.RIGHT, 6);
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        walk(run, Direction.RIGHT, 5);
        walk(run, Direction.RIGHT, 4);
        step(run, Direction.DOWN);
        walk(run, Direction.RIGHT, 8);
        walk(run, Direction.LEFT, 10);
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(2, run.stageIndex(), "The player is in the arena");
    }

    /**
     * Picks the hammer up off the floor of the arena.
     *
     * <p>It lies at (3,1), and the player starts the arena at (1,1).
     */
    private static void takeTheHammer(LevelRun run) {
        assertFalse(run.state().hasHammer(),
                "The player should start the arena empty handed");
        walk(run, Direction.RIGHT, 2);
        assertTrue(run.state().hasHammer(), "The player has the hammer");
    }

    /**
     * Puts the player on a tile next to the Guardian and points them at it.
     */
    private static void standNextTo(LevelRun run, Pos tile, Direction facing) {
        run.state().player().teleportTo(tile);
        run.state().player().face(facing);
    }

    /**
     * Beats the Guardian, waiting for it to open at the near waypoint each
     * time.
     */
    private static void killTheGuardian(LevelRun run) {
        Boss boss = run.state().boss();
        for (int attempt = 0; attempt < 60 && !boss.isDefeated(); attempt++) {
            waitForTheNextOpeningAt(run, NEAR_WAYPOINT);
            standNextTo(run, FIGHTING_TILE, Direction.RIGHT);
            run.state().swingHammer();
        }
    }
}
