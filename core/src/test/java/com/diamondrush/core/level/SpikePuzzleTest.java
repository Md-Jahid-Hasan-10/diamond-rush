package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.SpikeTrap;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;
import com.diamondrush.core.state.StageState;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays the spike puzzles in the shipped level to check they can be solved.
 *
 * <p>A timed spike is a clock, so these tests have to wait for the right
 * moment as well as walk in the right direction. The helper below does the
 * waiting: it stands still until the spikes are down, and then it walks.
 */
class SpikePuzzleTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** The level with the spikes in it. */
    private static final Path VAULT = LEVELS_FOLDER.resolve("level7.txt");

    private static Level load(Path path) {
        try {
            return LevelLoader.load(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Walks one step and waits for it to finish. */
    private static void step(StageState state, Direction direction) {
        state.tick(direction);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
    }

    /** Stands still for the given number of ticks. */
    private static void wait(StageState state, int ticks) {
        for (int i = 0; i < ticks; i++) {
            state.tick();
        }
    }

    /**
     * Waits until every timed spike is down.
     *
     * <p>The spikes all share a clock, so waiting for one waits for all of
     * them. The player is told to wait for the <i>start</i> of the safe
     * window rather than the end, so there is as much time as possible left
     * to walk through.
     */
    private static void waitForSpikesToGoDown(StageState state) {
        SpikeTrap trap = state.spikeTraps().get(0);
        while (trap.phase() != SpikeTrap.Phase.DOWN) {
            state.tick();
        }
    }

    @Test
    void theLevelHasThreeStages() {
        Level level = load(VAULT);
        assertEquals(3, level.stageCount());
    }

    @Test
    void stageOneHasBothKindsOfSpike() {
        Level level = load(VAULT);
        Stage stage = level.stage(0);

        assertEquals(Tile.SPIKES_ALWAYS, stage.grid().tileAt(new Pos(3, 2)),
                "There should be an always-on spike at (3,2)");
        assertEquals(Tile.SPIKES_TIMED, stage.grid().tileAt(new Pos(9, 2)),
                "There should be a timed spike at (9,2)");
    }

    @Test
    void everyTimedSpikeGetsATrap() {
        Level level = load(VAULT);

        for (int i = 0; i < level.stageCount(); i++) {
            Stage stage = level.stage(i);
            StageState state = new StageState(stage);

            int expected = 0;
            for (int y = 0; y < stage.grid().height(); y++) {
                for (int x = 0; x < stage.grid().width(); x++) {
                    if (stage.grid().tileAt(new Pos(x, y)) == Tile.SPIKES_TIMED) {
                        expected++;
                    }
                }
            }
            assertEquals(expected, state.spikeTraps().size(),
                    "Stage " + (i + 1) + " should have one trap per timed spike");
        }
    }

    @Test
    void theAlwaysOnSpikeKillsThePlayerInStageOne() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(0));

        // Step down to row 2 and walk into the always-on spike at (3,2).
        step(state, Direction.DOWN);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);

        assertEquals(new Pos(3, 2), state.player().position(),
                "The player should have stepped onto the spike");
        assertTrue(state.isDead(),
                "The always-on spike should have killed the player");
    }

    @Test
    void thePlayerCanWaitForATimedSpikeAndWalkThrough() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(0));

        // Walk along row 1 to (8,1), then step down to the tile in front of
        // the timed spike at (9,2). Row 2 has the always-on spike at (3,2),
        // so the player cannot cross it.
        for (int i = 0; i < 7; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        assertEquals(new Pos(8, 2), state.player().position());

        // Wait for the spikes to go down, then step onto them.
        waitForSpikesToGoDown(state);
        step(state, Direction.RIGHT);

        assertEquals(new Pos(9, 2), state.player().position(),
                "The player should have stepped onto the spike");
        assertFalse(state.isDead(),
                "The spike was down, so the player should be alive");
    }

    @Test
    void walkingIntoATimedSpikeWhileItIsOutKillsThePlayer() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(0));

        for (int i = 0; i < 7; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        assertEquals(new Pos(8, 2), state.player().position());

        // Wait for the spike to come out, then step onto it.
        SpikeTrap trap = state.spikeTraps().get(0);
        while (!trap.isOut()) {
            state.tick();
        }
        step(state, Direction.RIGHT);

        assertTrue(state.isDead(),
                "The player should have walked into a spike that was out");
    }

    @Test
    void stageOneCanBeCleared() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(0));

        // Walk along row 1 to (8,1), then down to (8,2).
        for (int i = 0; i < 7; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        assertEquals(new Pos(8, 2), state.player().position());

        // Cross the spike while it is down.
        waitForSpikesToGoDown(state);
        step(state, Direction.RIGHT);
        assertFalse(state.isDead(), "The player should have crossed safely");

        // On to the diamond at (12,3).
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.DOWN);
        assertEquals(new Pos(12, 3), state.player().position());

        // And the diamond at (14,1).
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.UP);
        step(state, Direction.UP);
        assertEquals(new Pos(14, 1), state.player().position());

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Both diamonds should have been collected. Left over: "
                        + state.remainingDiamonds());
        assertFalse(state.isDead(), "The player should not have died");
    }

    @Test
    void stageTwoHasARowOfThreeTimedSpikes() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(1));

        assertEquals(3, state.spikeTraps().size(),
                "Stage 2 should have three timed spikes");
        // They all share a clock, so they are all in the same phase.
        assertEquals(state.spikeTraps().get(0).phase(),
                state.spikeTraps().get(1).phase());
        assertEquals(state.spikeTraps().get(1).phase(),
                state.spikeTraps().get(2).phase());
    }

    @Test
    void theRowOfSpikesCanBeCrossedInOneGo() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(1));

        // The row of spikes is at (6,2), (7,2) and (8,2). Walk along row 1
        // to (5,1) and step down to (5,2), in front of them.
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        assertEquals(new Pos(5, 2), state.player().position());

        // Wait for the spikes to go down, then cross the whole row. Three
        // steps at ten ticks each is thirty ticks, which is inside the fifty
        // tick window the spikes are down for.
        waitForSpikesToGoDown(state);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);

        assertEquals(new Pos(8, 2), state.player().position(),
                "The player should have crossed the row of spikes");
        assertFalse(state.isDead(),
                "The player should have crossed the row safely");
    }

    @Test
    void theRowOfSpikesCannotBeCrossedWhileTheyAreOut() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(1));

        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        assertEquals(new Pos(5, 2), state.player().position());

        // Wait for the spikes to come out, then try to cross.
        SpikeTrap trap = state.spikeTraps().get(0);
        while (!trap.isOut()) {
            state.tick();
        }
        step(state, Direction.RIGHT);

        assertTrue(state.isDead(),
                "The player should have walked into a spike that was out");
    }

    @Test
    void stageThreeHasAlwaysOnSpikesAndAHole() {
        Level level = load(VAULT);
        Stage stage = level.stage(2);

        assertEquals(Tile.SPIKES_ALWAYS, stage.grid().tileAt(new Pos(3, 2)),
                "There should be an always-on spike at (3,2)");
        assertEquals(Tile.SPIKES_ALWAYS, stage.grid().tileAt(new Pos(4, 2)),
                "There should be an always-on spike at (4,2)");
        assertEquals(Tile.SPIKES_TIMED, stage.grid().tileAt(new Pos(6, 3)),
                "There should be a timed spike at (6,3)");
        assertEquals(Tile.PIT, stage.grid().tileAt(new Pos(9, 4)),
                "There should be a hole at (9,4)");
    }

    @Test
    void aBoulderFillsTheHoleInStageThree() {
        Level level = load(VAULT);
        StageState state = new StageState(level.stage(2));

        // The boulder is at (8,4) and the hole is at (9,4), so the player
        // pushes the boulder right into it.
        assertEquals(new Pos(8, 4), state.boulders().get(0).position());

        // Walk along row 4 to (7,4), in front of the boulder.
        for (int i = 0; i < 3; i++) {
            step(state, Direction.DOWN);
        }
        for (int i = 0; i < 6; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(7, 4), state.player().position());

        // Push the boulder into the hole.
        step(state, Direction.RIGHT);

        assertEquals(new Pos(9, 4), state.boulders().get(0).position(),
                "The boulder should have rolled into the hole");
        assertEquals(Tile.PIT_FILLED, state.grid().tileAt(new Pos(9, 4)),
                "The hole should have been filled in");
    }
}
