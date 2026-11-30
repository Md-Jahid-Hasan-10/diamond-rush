package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.SpikeTrap;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.state.LevelRun;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays the levels that have exits in them.
 *
 * <p>A level with an exit is finished by walking onto it, rather than by
 * collecting every diamond. These tests check that the exits are where the
 * level file says they are, and that a level can be played to the end.
 */
class ExitPuzzleTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** The level with the exits in it. */
    private static final Path HALLS = LEVELS_FOLDER.resolve("level8.txt");

    private static Level load(Path path) {
        try {
            return LevelLoader.load(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Walks one step and waits for it to finish. */
    private static void step(LevelRun run, Direction direction) {
        run.tick(direction);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            run.tick();
        }
    }

    /** Stands still for the given number of ticks. */
    private static void wait(LevelRun run, int ticks) {
        for (int i = 0; i < ticks; i++) {
            run.tick();
        }
    }

    /**
     * Waits for the spikes to be down with enough of the down phase left to
     * walk through them.
     *
     * <p>The down phase is only fifty ticks long and a step takes eleven, so
     * waiting for the phase to *start* is what matters. The spikes begin the
     * stage down, so the first thing to do is wait for them to go out and
     * come back down again.
     */
    private static void waitForASafeWindowToWalkThrough(LevelRun run) {
        SpikeTrap trap = run.state().spikeTraps().get(0);
        // Wait for the spikes to go out first, so that the down phase we
        // wait for is a full one rather than the tail of the first.
        while (trap.phase() != SpikeTrap.Phase.OUT) {
            run.tick();
        }
        while (trap.phase() != SpikeTrap.Phase.DOWN) {
            run.tick();
        }
    }

    /**
     * Where the player is standing in the stage they are playing.
     *
     * <p>The run moves on to the next stage as soon as the player reaches
     * the exit, so by the time a test looks at the player they may already
     * be in the next stage. This asks the stage that is being played, which
     * is the one the player is actually in.
     */
    private static Pos position(LevelRun run) {
        return run.state().player().position();
    }

    @Test
    void theLevelHasFourStages() {
        Level level = load(HALLS);
        assertEquals(4, level.stageCount());
    }

    @Test
    void everyStageHasAnExit() {
        Level level = load(HALLS);

        for (int i = 0; i < level.stageCount(); i++) {
            assertNotNull(level.stage(i).exit(),
                    "Stage " + (i + 1) + " should have an exit");
        }
    }

    @Test
    void theExitsAreWhereTheGridShowsThem() {
        Level level = load(HALLS);

        assertEquals(new Pos(14, 3), level.stage(0).exit());
        assertEquals(new Pos(8, 2), level.stage(1).exit());
        assertEquals(new Pos(14, 4), level.stage(2).exit());
        assertEquals(new Pos(14, 3), level.stage(3).exit());
    }

    @Test
    void aStageWithAnExitIsNotDoneUntilTheExitIsReached() {
        LevelRun run = new LevelRun(load(HALLS));

        // Walk right along row 1 and collect the diamond at (8,2) on the way.
        for (int i = 0; i < 7; i++) {
            step(run, Direction.RIGHT);
        }
        assertFalse(run.isStageComplete(),
                "The stage has an exit, so the diamonds alone do not finish it");

        // Go down to row 2 and walk to the exit at (14,3).
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        for (int i = 0; i < 7; i++) {
            step(run, Direction.RIGHT);
        }

        // The run moves on as soon as the exit is reached, so the stage
        // number is what says the exit was found.
        assertEquals(1, run.stageIndex(),
                "Reaching the exit should have moved the run on");
    }

    @Test
    void reachingTheExitMovesOnToTheNextStage() {
        LevelRun run = new LevelRun(load(HALLS));

        for (int i = 0; i < 7; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        for (int i = 0; i < 7; i++) {
            step(run, Direction.RIGHT);
        }

        assertEquals(1, run.stageIndex(),
                "The run should have moved on to the second stage");
    }

    @Test
    void theFirstStageCanBeCleared() {
        LevelRun run = new LevelRun(load(HALLS));

        // The diamond at (8,2): walk right along row 1, then down.
        for (int i = 0; i < 7; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        assertEquals(new Pos(8, 2), position(run));

        // The diamond at (12,3): back up and along.
        step(run, Direction.UP);
        for (int i = 0; i < 4; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(new Pos(12, 3), position(run));

        // The exit at (14,3).
        for (int i = 0; i < 2; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(1, run.stageIndex(),
                "The exit should have finished the first stage");
    }

    @Test
    void theDoorInTheThirdStageHasToBeOpened() {
        LevelRun run = new LevelRun(load(HALLS));
        // Skip to the third stage by clearing the first two.
        clearFirstTwoStages(run);

        // The door at (7,3) is shut, so the player cannot walk through it.
        step(run, Direction.RIGHT);
        step(run, Direction.RIGHT);
        step(run, Direction.RIGHT);
        step(run, Direction.RIGHT);
        step(run, Direction.RIGHT);
        step(run, Direction.RIGHT);
        assertEquals(new Pos(7, 1), position(run));

        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(new Pos(7, 2), position(run),
                "The player should be standing in front of the door");
    }

    @Test
    void theThirdStageCanBeCleared() {
        LevelRun run = new LevelRun(load(HALLS));
        clearFirstTwoStages(run);

        // The key at (4,3): along the top row, then down to row 3.
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(new Pos(4, 3), position(run),
                "The player should have picked up the key");
        assertTrue(run.state().heldKeys().contains("gold"));

        // The door at (7,3): walk right into it.
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(7, 3), position(run),
                "The door should have opened");

        // The diamond at (13,2): up a row and along.
        step(run, Direction.UP);
        for (int i = 0; i < 6; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(13, 2), position(run));

        // The diamond at (2,4): back to the left and down.
        for (int i = 0; i < 11; i++) {
            step(run, Direction.LEFT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(new Pos(2, 4), position(run));

        // The exit at (14,4): along the bottom row to the right.
        for (int i = 0; i < 12; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(3, run.stageIndex(),
                "Reaching the exit should have moved the run on to the fourth stage");
    }

    @Test
    void theFourthStageHasToWaitForTheSpikes() {
        LevelRun run = new LevelRun(load(HALLS));
        clearFirstThreeStages(run);

        // Walk to (4,2), in front of the spikes at (5,2), (6,2) and (7,2).
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        assertEquals(new Pos(4, 2), position(run));

        // Wait for the spikes to go down, then walk through them.
        waitForASafeWindowToWalkThrough(run);
        for (int i = 0; i < 4; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(8, 2), position(run));
        assertFalse(run.state().isDead(),
                "The player should have crossed the spikes safely");
    }

    @Test
    void theWholeLevelCanBeCleared() {
        LevelRun run = new LevelRun(load(HALLS));

        clearFirstThreeStages(run);

        // The fourth stage: the diamond at (6,4), then the diamond at (14,1),
        // then the exit at (14,3).
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        for (int i = 0; i < 5; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(6, 4), position(run));

        // The diamond at (14,1): up and along the top row. The way up is
        // column 8 rather than column 6, because column 6 goes through the
        // spikes.
        for (int i = 0; i < 2; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.UP);
        step(run, Direction.UP);
        step(run, Direction.UP);
        for (int i = 0; i < 6; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(14, 1), position(run));

        // The exit at (14,3): down two rows.
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(new Pos(14, 3), position(run));

        assertTrue(run.isStageComplete());
        assertTrue(run.isComplete(), "The level should be finished");
    }

    @Test
    void theDiamondsOfEveryStageAddUp() {
        LevelRun run = new LevelRun(load(HALLS));

        clearFirstThreeStages(run);

        // Two diamonds in each of the first three stages, and two in the
        // last one, makes eight. The three finished stages are banked.
        assertEquals(6, run.diamondsCollected(),
                "The first three stages each have two diamonds");

        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        for (int i = 0; i < 5; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(6, 4), position(run));

        // The seventh diamond has been picked up, but it has not been
        // banked yet, because the player has not reached a checkpoint.
        assertEquals(7, run.diamondsInPlay(),
                "The diamond in the fourth stage should have been picked up");
        assertEquals(6, run.diamondsCollected(),
                "A diamond that has not been banked is not counted yet");
    }

    // ---------------------------------------------------------------------
    // Helpers for skipping ahead
    // ---------------------------------------------------------------------

    /** Plays the first two stages of the level to the end. */
    private static void clearFirstTwoStages(LevelRun run) {
        clearFirstStage(run);
        clearSecondStage(run);
    }

    /** Plays the first three stages of the level to the end. */
    private static void clearFirstThreeStages(LevelRun run) {
        clearFirstTwoStages(run);
        clearThirdStage(run);
    }

    /** Walks through the first stage and out of its exit. */
    private static void clearFirstStage(LevelRun run) {
        // The diamond at (8,2).
        for (int i = 0; i < 7; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        // The diamond at (12,3).
        step(run, Direction.UP);
        for (int i = 0; i < 4; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        // The exit at (14,3).
        for (int i = 0; i < 2; i++) {
            step(run, Direction.RIGHT);
        }
    }

    /** Walks through the second stage and out of its exit. */
    private static void clearSecondStage(LevelRun run) {
        // The exit at (8,2) is in the way of the diamond at (14,3), so the
        // player goes round it along the top row and down the far side.
        for (int i = 0; i < 13; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        assertEquals(new Pos(14, 3), position(run));

        // The diamond at (6,2) is on the way back. Row 3 is clear, so the
        // player goes along it and then up into row 2.
        for (int i = 0; i < 8; i++) {
            step(run, Direction.LEFT);
        }
        step(run, Direction.UP);
        assertEquals(new Pos(6, 2), position(run));

        // The exit at (8,2).
        for (int i = 0; i < 2; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(2, run.stageIndex(),
                "Reaching the exit should have moved the run on to the third stage");
    }

    /** Walks through the third stage and out of its exit. */
    private static void clearThirdStage(LevelRun run) {
        // The key at (4,3).
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        // The door at (7,3).
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        // The diamond at (13,2).
        step(run, Direction.UP);
        for (int i = 0; i < 6; i++) {
            step(run, Direction.RIGHT);
        }
        // The diamond at (2,4).
        for (int i = 0; i < 11; i++) {
            step(run, Direction.LEFT);
        }
        step(run, Direction.DOWN);
        step(run, Direction.DOWN);
        // The exit at (14,4).
        for (int i = 0; i < 12; i++) {
            step(run, Direction.RIGHT);
        }
    }
}
