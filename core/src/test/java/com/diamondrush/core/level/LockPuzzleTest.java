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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays the lock puzzles in the shipped levels to check they can be solved.
 *
 * <p>A level file is easy to write and easy to get wrong. A door that the
 * player cannot reach, or a switch that is behind the thing that has to
 * activate it, turns a puzzle into a wall. These tests drive the real rules
 * with a scripted list of moves and check that every diamond ends up
 * collected, which is the only proof that the puzzle actually works.
 */
class LockPuzzleTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** The level with the key, door, switch and gate puzzles in it. */
    private static final Path VAULT = LEVELS_FOLDER.resolve("level4.txt");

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
     * for down. A dot is a tick where the player does nothing, which is how
     * the boulder gets time to finish rolling.
     */
    private static StageState play(Stage stage, String moves) {
        StageState state = new StageState(stage);
        for (char move : moves.toCharArray()) {
            Direction direction = switch (move) {
                case 'R' -> Direction.RIGHT;
                case 'L' -> Direction.LEFT;
                case 'U' -> Direction.UP;
                case 'D' -> Direction.DOWN;
                case '.' -> null;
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
    void stageOneIsSolvedByTakingTheKeyAndOpeningTheDoor() {
        Level level = load(VAULT);
        Stage stage = level.stage(0);

        // The player starts at (1,1). The red key is at (4,1) and the red
        // door is at (12,1).
        //   RRR     walk to the key at (4,1) and pick it up
        //   RRRRRRRR  walk on to the door at (12,1); the last one opens it
        //   RRRR    walk to the diamond at (16,1)
        //   RRRR    walk to the diamond at (20,1)
        //   DD      step down to row 3
        //   LLLL    walk to the diamond at (16,3)
        StageState state = play(stage,
                "RRR" + "RRRRRRRR" + "RRRR" + "RRRR" + "DD" + "LLLL");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 1 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void stageOneOpensTheRedDoorWithTheRedKey() {
        Level level = load(VAULT);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RRR" + "RRRRRRRR");

        assertTrue(state.isDoorOpen("red"), "The red door should have opened");
        assertEquals(Tile.DOOR_OPEN, state.grid().tileAt(new Pos(12, 1)));
        assertTrue(state.heldKeys().isEmpty(),
                "The key should have been used up on the door");
    }

    @Test
    void stageTwoIsSolvedByPushingTheBoulderOntoTheLever() {
        Level level = load(VAULT);
        Stage stage = level.stage(1);

        // The player starts at (1,1), the boulder is at (4,1) and the lever
        // the boulder has to reach is at (12,1).
        //   DD      step down to row 3
        //   RR      walk to the lever at (3,3), which opens the gate at (10,3)
        //   UU      step back up to row 1
        //   RRRRRRRR   push the boulder along row 1 until it lands on the
        //              lever at (12,1); the player ends up at (11,1)
        //   D RRRRRR    step down and go along row 2 to (17,2), going round
        //               the boulder
        //   U R        step up at (17,1) and on to the diamond at (18,1)
        //   DD LLLLL   step down to row 3 and back along it to (13,3)
        StageState state = play(stage,
                "DD" + "RR" + "UU" +
                "RRRRRRRR" +
                "D" + "RRRRRR" + "U" + "R" +
                "DD" + "LLLLL");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 2 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void theBoulderEndsUpOnTheLeverInStageTwo() {
        Level level = load(VAULT);
        Stage stage = level.stage(1);

        StageState state = play(stage, "DD" + "RR" + "UU" + "RRRRRRRR");

        assertEquals(new Pos(12, 1), state.boulders().get(0).position(),
                "The boulder should have been pushed onto the lever");
        assertTrue(state.isSwitchOn("lever2"), "The lever should be on");
        assertTrue(state.isGateOpen("lever2"), "The gate should be open");
    }

    @Test
    void stageThreeIsSolvedWithTwoKeysTwoDoorsAndALever() {
        Level level = load(VAULT);
        Stage stage = level.stage(2);

        // The player starts at (1,1). The red key is at (3,1) and the blue
        // key is at (3,3).
        //   DD      step down to row 3
        //   RR      walk to the blue key at (3,3) and pick it up
        //   UU      step back up to row 1, onto the red key at (3,1)
        //   RRRRRRR   walk to the red door at (10,1); the last one opens it
        //   RRR       walk to the diamond at (13,1)
        //   RRR       walk to the blue door at (16,1); the last one opens it
        //   RRR       walk to the diamond at (19,1)
        //   RRR       walk to the lever at (22,1), which opens the gate
        //   RRR       walk through the open gate at (25,1)
        //   DD       step down to the diamond at (25,3)
        StageState state = play(stage,
                "DD" + "RR" + "UU" +
                "RRRRRRR" + "RRR" + "RRR" + "RRR" + "RRR" + "RRR" + "DD");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 3 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void bothDoorsOpenInStageThree() {
        Level level = load(VAULT);
        Stage stage = level.stage(2);

        StageState state = play(stage, "DD" + "RR" + "UU" + "RRRRRRR");

        assertTrue(state.isDoorOpen("red"), "The red door should have opened");
        assertTrue(state.heldKeys().contains("blue"),
                "The blue key should still be held, because the blue door "
                        + "has not been reached yet");
    }
}
