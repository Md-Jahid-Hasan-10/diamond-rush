package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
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
 * Plays the checkpoint puzzles in the shipped levels to check they can be
 * solved.
 *
 * <p>These tests do two jobs. The first is the usual one: drive the real
 * rules with a scripted list of moves and check every diamond ends up
 * collected. The second is the interesting one - they prove that dying in the
 * middle of a stage puts the player back at the right place with the right
 * things, which is the whole point of a checkpoint.
 */
class CheckpointPuzzleTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** The level with the checkpoints in it. */
    private static final Path RELIQUARY = LEVELS_FOLDER.resolve("level5.txt");

    private static Level load(Path path) {
        try {
            return LevelLoader.load(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Plays a stage with a scripted list of moves.
     *
     * <p>Each letter is a direction: R for right, L for left, U for up and D
     * for down.
     */
    private static StageState play(Stage stage, String moves) {
        StageState state = new StageState(stage);
        for (char move : moves.toCharArray()) {
            Direction direction = switch (move) {
                case 'R' -> Direction.RIGHT;
                case 'L' -> Direction.LEFT;
                case 'U' -> Direction.UP;
                case 'D' -> Direction.DOWN;
                default -> throw new IllegalArgumentException("Unknown move: " + move);
            };
            state.tick(direction);
            // Wait for the step to finish before the next move, otherwise the
            // player is still walking and cannot start a new one.
            for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
                state.tick();
            }
        }
        return state;
    }

    @Test
    void stageOneIsSolvedByPluggingTheHole() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(0);

        // The player starts at (1,1). The brazier is at (4,1) and the hole
        // is at (8,3).
        //   RRR     walk to the brazier at (4,1) and light it
        //   DD      step down to row 3
        //   RRRRRRRR  push the boulder along row 3; it plugs the hole at
        //              (8,3) and the player walks over the rubble
        //   UU      step back up to row 1
        //   RR      walk to the diamond at (14,1)
        StageState state = play(stage,
                "RRR" + "DD" + "RRRRRRRR" + "UU" + "RR");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 1 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void theBrazierIsLitInStageOne() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RRR");

        assertTrue(state.activatedCheckpoints().contains(new Pos(4, 1)),
                "The brazier should have been lit");
        assertEquals(0, state.diamonds().sinceCheckpoint(),
                "Reaching a checkpoint banks the diamonds collected so far");
    }

    @Test
    void stageTwoIsSolvedByPluggingBothHoles() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(1);

        // The player starts at (1,1). The brazier is at (6,1) and the holes
        // are at (9,3) and (10,3).
        //   RRRRR   walk to the brazier at (6,1) and light it
        //   DD      step down to row 3
        //   RRRRRRRRR  push the boulder along row 3; it plugs both holes
        //   UU      step back up to row 1
        //   R       walk to the diamond at (16,1)
        StageState state = play(stage,
                "RRRRR" + "DD" + "RRRRRRRRR" + "UU" + "R");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 2 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void stageThreeIsSolvedWithAKeyADoorAndAHole() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(2);

        // The player starts at (1,1). The brazier is at (5,1), the red key
        // is at (12,1) and the red door is at (17,1). The holes are at
        // (10,3) and (11,3).
        //   RRRRRRRRRRR  walk along row 1, lighting the brazier at (5,1) and
        //                picking the key up at (12,1)
        //   LLLLL        walk back to (7,1)
        //   DD           step down to row 3
        //   RRRR         push the boulder along row 3; it plugs both holes
        //   UU           step back up to row 1
        //   RRRRRR       walk to the diamond at (14,1) and on to the door at
        //                (17,1), which the key opens
        //   DD           step down to row 3
        //   R            walk to the diamond at (18,3)
        StageState state = play(stage,
                "RRRRRRRRRRR" + "LLLLL" + "DD" + "RRRR" + "UU" + "RRRRRR" + "DD" + "R");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 3 should be collectable. Left over: "
                        + state.remainingDiamonds());
        assertTrue(state.isDoorOpen("red"), "The red door should have opened");
    }

    @Test
    void dyingInStageOnePutsThePlayerBackAtTheBrazier() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(0);

        // Light the brazier, then step down to the row the hole is on. The
        // hole is still open, because the boulder has not been pushed into
        // it yet.
        StageState state = play(stage, "RRR" + "DD");

        state.player().teleportTo(new Pos(8, 3));
        state.tick();
        assertTrue(state.isDead(), "The player should have fallen into the hole");

        state.respawn();
        assertEquals(new Pos(4, 1), state.player().position(),
                "The player should be back at the brazier");
        assertFalse(state.isDead());
    }

    @Test
    void dyingInStageOnePutsTheBoulderBackWhereItWas() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(0);

        // Light the brazier, then push the boulder once. The boulder leads
        // the player by one tile, so it ends up at (7,3).
        StageState state = play(stage, "RRR" + "DD" + "RR");
        assertEquals(new Pos(7, 3), state.boulders().get(0).position());

        // Fall into the hole, which is still open, and respawn.
        state.player().teleportTo(new Pos(8, 3));
        state.tick();
        assertTrue(state.isDead());
        state.respawn();

        assertEquals(new Pos(6, 3), state.boulders().get(0).position(),
                "The boulder should be back where the snapshot found it");
    }

    @Test
    void dyingInStageOnePutsTheHoleBack() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(0);

        // Push the boulder into the hole, which plugs it. The player ends up
        // at (7,3) and the boulder at (8,3), sitting on the rubble.
        StageState state = play(stage, "RRR" + "DD" + "RRR");
        assertEquals(Tile.PIT_FILLED, state.grid().tileAt(new Pos(8, 3)),
                "The hole should have been plugged");

        // Die somewhere else and respawn. The hole was plugged after the
        // checkpoint, so it goes back to being a hole.
        state.player().teleportTo(new Pos(2, 3));
        state.tick();
        assertTrue(state.isDead());
        state.respawn();

        assertEquals(Tile.PIT, state.grid().tileAt(new Pos(8, 3)),
                "The hole should be open again");
    }

    @Test
    void dyingInStageThreeLosesTheKey() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(2);

        // Light the brazier and pick the key up. The key is after the
        // brazier, so the snapshot does not have it.
        StageState state = play(stage, "RRRRRRRRRRR");
        assertTrue(state.heldKeys().contains("red"), "The key should be held");

        state.player().teleportTo(new Pos(10, 3));
        state.tick();
        assertTrue(state.isDead());
        state.respawn();

        assertTrue(state.heldKeys().isEmpty(),
                "The key should be back on the floor");
        assertTrue(state.keysOnFloor().containsKey("red"));
    }

    @Test
    void dyingInStageThreeKeepsTheDiamondsBankedAtTheBrazier() {
        Level level = load(RELIQUARY);
        Stage stage = level.stage(2);

        // Light the brazier first, then pick the key up and walk to the
        // diamond at (14,1), which is after the checkpoint.
        StageState state = play(stage, "RRRRRRRRRRR" + "RR");
        assertEquals(1, state.diamonds().total());
        assertEquals(0, state.diamonds().banked(),
                "The diamond was collected after the checkpoint, so it is not "
                        + "banked yet");

        state.player().teleportTo(new Pos(10, 3));
        state.tick();
        state.respawn();

        assertEquals(0, state.diamonds().total(),
                "The diamond collected after the checkpoint should be lost");
        assertTrue(state.remainingDiamonds().contains(new Pos(14, 1)),
                "The diamond should be back on the floor");
    }
}
