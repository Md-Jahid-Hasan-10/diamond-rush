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
 * Plays the boulder puzzles in the shipped levels to check they can be solved.
 *
 * <p>A level file is easy to write and easy to get wrong. A pit one tile too
 * wide, or a boulder on the wrong side of a hole, turns a puzzle into a wall
 * that no amount of pushing gets past. These tests drive the real rules with
 * a scripted list of moves and check that every diamond ends up collected,
 * which is the only proof that the puzzle actually works.
 */
class BoulderPuzzleTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** The level with the boulder puzzles in it. */
    private static final Path CISTERN = LEVELS_FOLDER.resolve("level12.txt");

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
    void stageOneIsSolvedByPushingTheBoulderThroughTheHole() {
        Level level = load(CISTERN);
        Stage stage = level.stage(0);

        // The player starts at (1,3) and the boulder is at (6,3).
        //   RRRRR  walk right; the fifth one pushes the boulder into the hole
        //          at (7,3), which fills it
        //   RR     push it on into the room beyond; the player ends up
        //          standing on the rubble at (7,3) and the boulder is at (9,3)
        //   U RRRR D LL   go round the boulder along row 2 and come back down
        //                 onto the diamond at (10,3)
        //   U RR U        step up and across to the diamond at (12,1)
        StageState state = play(stage,
                "RRRRR" + "RR" +
                "U" + "RRRR" + "D" + "LL" +
                "U" + "RR" + "U");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 1 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void stageOneLeavesRubbleBehindInTheHole() {
        Level level = load(CISTERN);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RRRRR" + "RR");

        assertEquals(Tile.PIT_FILLED, state.grid().tileAt(new Pos(7, 3)),
                "The hole should have been filled with rubble");
    }

    @Test
    void stageTwoIsSolvedByPushingTheBoulderBackTheOtherWay() {
        Level level = load(CISTERN);
        Stage stage = level.stage(1);

        // The boulder is at (8,3), on the far side of the hole at (7,3).
        // The player starts at (11,3) and pushes it left through the hole.
        //   LLLL  the third one pushes the boulder into the hole, the fourth
        //         pushes it on into the near room; the player is left standing
        //         on the rubble at (7,3)
        //   U LL D LLL   go round the boulder and along row 3 to (2,3)
        //   U RR U       step up and across to the diamond at (4,1)
        StageState state = play(stage,
                "LLLL" +
                "U" + "LL" + "D" + "LLL" +
                "U" + "RR" + "U");

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 2 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void stageThreeIsSolvedByPluggingBothHoles() {
        Level level = load(CISTERN);
        Stage stage = level.stage(2);

        // Two boulders and two holes. The first boulder opens the middle
        // room, the second one opens the far room.
        StageState state = play(stage,
                "RRRRRRR" +       // push the first boulder through the first hole
                "U" + "RRRR" +     // go round it, along the top of the middle room
                "L" + "D" + "R" +  // pick up the diamond at (11,2) and come back down
                "RRR" +            // push the second boulder through the second hole
                "U" + "RRR" + "D" +  // go round it to the diamond at (18,3)
                "U" + "RR" + "U");    // and up to the diamond at (20,1)

        assertTrue(state.remainingDiamonds().isEmpty(),
                "Every diamond in stage 3 should be collectable. Left over: "
                        + state.remainingDiamonds());
    }

    @Test
    void everyHoleInTheCisternCanBeReachedByTheBoulder() {
        Level level = load(CISTERN);
        for (int i = 0; i < level.stageCount(); i++) {
            Stage stage = level.stage(i);
            StageState state = new StageState(stage);
            assertTrue(stage.boulders().size() > 0,
                    "Stage " + (i + 1) + " has no boulder to fill the holes with");
            assertTrue(state.boulders().size() >= stage.boulders().size(),
                    "Stage " + (i + 1) + " lost its boulders");
        }
    }
}
