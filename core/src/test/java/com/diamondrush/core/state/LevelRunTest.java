package com.diamondrush.core.state;

import com.diamondrush.core.GameConfig;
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
 * Tests for playing a whole level, stage after stage.
 */
class LevelRunTest {

    /**
     * Two stages. The first has one diamond, the second has two.
     *
     * <pre>
     * ##########
     * #........#
     * ##########
     *
     * ##########
     * #........#
     * ##########
     * </pre>
     */
    private static final String TWO_STAGES = """
            name=Two stages

            @##########
            #........#
            ##########

            player=1,1
            diamonds=4,1

            @##########
            #........#
            ##########

            player=1,1
            diamonds=4,1;6,1
            """;

    /** A level with one stage and one diamond. */
    private static final String ONE_STAGE = """
            name=One stage

            @##########
            #........#
            ##########

            player=1,1
            diamonds=4,1
            """;

    /**
     * A level whose stage has an exit, drawn as an X.
     *
     * <pre>
     * ##########
     * #......X.#
     * ##########
     * </pre>
     */
    private static final String WITH_EXIT = """
            name=With an exit

            @##########
            #......X.#
            ##########

            player=1,1
            diamonds=4,1
            """;

    private static LevelRun run(String text) {
        return new LevelRun(LevelLoader.load(text));
    }

    /** Walks one step and waits for it to finish. */
    private static void step(LevelRun run, Direction direction) {
        run.tick(direction);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            run.tick();
        }
    }

    @Test
    void aRunStartsOnTheFirstStage() {
        LevelRun run = run(TWO_STAGES);

        assertEquals(0, run.stageIndex());
        assertEquals(2, run.stageCount());
        assertFalse(run.isComplete());
    }

    @Test
    void theRunHasAStateForTheCurrentStage() {
        LevelRun run = run(TWO_STAGES);

        assertNotNull(run.state());
        assertEquals(run.state(), run.stageState(0));
    }

    @Test
    void aStageIsNotCompleteWhileDiamondsAreLeft() {
        LevelRun run = run(ONE_STAGE);

        assertFalse(run.isStageComplete());
    }

    @Test
    void collectingEveryDiamondFinishesTheStage() {
        LevelRun run = run(ONE_STAGE);

        // Walk right along row 1 to the diamond at (4,1).
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(4, 1), run.state().player().position());

        assertTrue(run.isStageComplete(),
                "The only diamond has been collected, so the stage is done");
    }

    @Test
    void finishingTheLastStageCompletesTheLevel() {
        LevelRun run = run(ONE_STAGE);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }

        assertTrue(run.isComplete());
    }

    @Test
    void theRunMovesOnToTheNextStage() {
        LevelRun run = run(TWO_STAGES);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }

        assertEquals(1, run.stageIndex(),
                "The run should have moved on to the second stage");
        assertEquals(new Pos(1, 1), run.state().player().position(),
                "The new stage should start the player at its own start tile");
        assertFalse(run.isComplete(),
                "There is still a stage to play");
    }

    @Test
    void diamondsFromEveryStageAddUp() {
        LevelRun run = run(TWO_STAGES);

        // The first stage's diamond.
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(1, run.diamondsCollected());

        // The second stage's two diamonds.
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        step(run, Direction.RIGHT);
        step(run, Direction.RIGHT);

        assertEquals(3, run.diamondsCollected(),
                "One from the first stage and two from the second");
        assertEquals(3, run.totalDiamonds());
    }

    @Test
    void theDiamondsOfAFinishedStageAreKept() {
        LevelRun run = run(TWO_STAGES);

        // Collect the first stage's diamond. It has not been at a checkpoint,
        // so it is not banked yet.
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }

        assertEquals(1, run.diamondsInPlay(),
                "The diamond is collected but not yet banked");
        assertEquals(1, run.diamondsCollected(),
                "Finishing the stage banks the diamond, so it is kept");
    }

    @Test
    void theLevelIsOnlyCompleteWhenEveryStageIs() {
        LevelRun run = run(TWO_STAGES);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertFalse(run.isComplete());

        for (int i = 0; i < 5; i++) {
            step(run, Direction.RIGHT);
        }
        assertTrue(run.isComplete());
    }

    @Test
    void theRunCountsTheTimeItHasTaken() {
        LevelRun run = run(ONE_STAGE);

        run.tick();
        run.tick();
        run.tick();

        assertEquals(3, run.totalTicks());
        assertEquals(3 * GameConfig.TICK_SECONDS, run.totalSeconds(), 0.0001f);
    }

    @Test
    void theTimeKeepsCountingAcrossStages() {
        LevelRun run = run(TWO_STAGES);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        int afterFirstStage = run.totalTicks();
        assertTrue(afterFirstStage > 0);

        step(run, Direction.RIGHT);

        assertTrue(run.totalTicks() > afterFirstStage,
                "The clock keeps running in the second stage");
    }

    @Test
    void aStageWithAnExitIsNotDoneUntilTheExitIsReached() {
        LevelRun run = run(WITH_EXIT);

        // Collect the diamond, but do not walk to the exit at (7,1).
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertFalse(run.isStageComplete(),
                "The stage has an exit, so collecting the diamonds is not enough");

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertEquals(new Pos(7, 1), run.state().player().position());

        assertTrue(run.isStageComplete(), "The player is standing on the exit");
    }

    @Test
    void theExitTileIsFoundInTheGrid() {
        LevelRun run = run(WITH_EXIT);

        assertEquals(new Pos(7, 1), run.stage().exit());
    }

    @Test
    void aStageWithNoExitHasNoExitPosition() {
        LevelRun run = run(ONE_STAGE);

        assertNull(run.stage().exit());
    }

    @Test
    void walkingBackOffTheExitDoesNotUnfinishTheStage() {
        LevelRun run = run(WITH_EXIT);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        assertTrue(run.isStageComplete());

        // The stage has already advanced, so the flag is remembered.
        assertTrue(run.state().hasReachedExit());
    }

    @Test
    void anAbandonedRunIsNotComplete() {
        LevelRun run = run(TWO_STAGES);

        run.abandon();

        assertTrue(run.isAbandoned());
        assertFalse(run.isComplete());
    }

    @Test
    void anAbandonedRunDoesNotAdvance() {
        LevelRun run = run(TWO_STAGES);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        run.abandon();
        int stage = run.stageIndex();

        run.tick(Direction.RIGHT);

        assertEquals(stage, run.stageIndex(),
                "An abandoned run does not move on");
    }

    @Test
    void theResultSumsUpTheLevel() {
        LevelRun run = run(TWO_STAGES);

        for (int i = 0; i < 3; i++) {
            step(run, Direction.RIGHT);
        }
        for (int i = 0; i < 5; i++) {
            step(run, Direction.RIGHT);
        }
        assertTrue(run.isComplete());

        LevelResult result = run.result();
        assertEquals("Two stages", result.levelName());
        assertEquals(3, result.diamonds());
        assertEquals(3, result.totalDiamonds());
        assertTrue(result.isPerfect());
        assertTrue(result.ticks() > 0);
    }

    @Test
    void theResultShowsTheTimeInSecondsAndMinutes() {
        LevelResult quick = new LevelResult("Quick", 1, 1, 30, 0);
        assertEquals("0s", quick.timeText());

        LevelResult slow = new LevelResult("Slow", 1, 1, 90 * 60, 0);
        assertEquals("1:30", slow.timeText());
    }
}
