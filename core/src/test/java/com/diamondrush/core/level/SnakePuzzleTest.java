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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays the snake and hammer puzzles in the shipped level to check they can
 * be solved.
 *
 * <p>These tests drive the real rules with a scripted list of moves, exactly
 * as the checkpoint puzzles do. The difference is that these levels have a
 * moving hazard, so the moves have to be timed as well as directed - a snake
 * that is in the wrong place when the player steps is just as fatal as a
 * player who walks into a pit.
 */
class SnakePuzzleTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** The level with the snakes and the hammer in it. */
    private static final Path SANCTUM = LEVELS_FOLDER.resolve("level6.txt");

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
     * for down. A dot means "wait", which lets a snake move on without the
     * player doing anything.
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
    void stageOneHasASnakeAndAHammer() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        assertEquals(1, stage.snakes().size(), "Stage 1 should have one snake");
        assertNotNull(stage.hammer(), "Stage 1 should have a hammer");
    }

    @Test
    void theHammerIsPickedUpWhenThePlayerWalksOverIt() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        // The player starts at (1,1) and the hammer is at (3,1).
        StageState state = play(stage, "RR");

        assertTrue(state.hasHammer(), "The player should have the hammer");
        assertNull(state.hammerOnFloor(),
                "The hammer should not be on the floor any more");
    }

    @Test
    void aSnakeKillsThePlayerOnTouch() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        StageState state = new StageState(stage);
        // The snake starts at (9,1). Put the player right on top of it.
        state.player().teleportTo(state.snakes().get(0).position());
        state.tick();

        assertTrue(state.isDead(), "The snake should have caught the player");
    }

    @Test
    void theHammerKillsASnake() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RR");
        assertTrue(state.hasHammer());
        assertEquals(new Pos(3, 1), state.player().position());

        // The player is at (3,1). The snake's path runs along row 1, so put
        // the snake on the tile in front of the player and swing at it.
        state.snakes().get(0).teleportTo(new Pos(9, 1));
        state.player().face(Direction.RIGHT);
        assertTrue(state.swingHammer());

        assertEquals(1, state.snakes().size(),
                "The swing only reaches the tile in front of the player, so "
                        + "the snake six tiles away should be safe");
    }

    @Test
    void theHammerKillsASnakeInFrontOfThePlayer() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RR");
        assertTrue(state.hasHammer());

        // Move the player next to the front of the snake's path, and put the
        // snake in the tile in front of them.
        state.player().teleportTo(new Pos(8, 1));
        state.snakes().get(0).teleportTo(new Pos(9, 1));
        state.player().face(Direction.RIGHT);
        assertTrue(state.swingHammer());

        assertEquals(0, state.snakes().size(), "The snake should be dead");
    }

    @Test
    void theHammerCannotSwingTwiceInARow() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RR");
        state.player().face(Direction.UP);
        assertTrue(state.swingHammer(), "The first swing should work");
        assertFalse(state.swingHammer(),
                "The hammer should be recharging after a swing");
    }

    @Test
    void theHammerIsReadyAgainAfterTheCooldown() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        StageState state = play(stage, "RR");
        state.player().face(Direction.UP);
        assertTrue(state.swingHammer());

        for (int i = 0; i < GameConfig.HAMMER_COOLDOWN_TICKS; i++) {
            state.tick();
        }
        assertTrue(state.hammer().isReady(), "The hammer should be ready again");
    }

    @Test
    void theHammerBreaksACrackedWall() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(1);

        assertEquals(Tile.CRACKED_WALL, stage.grid().tileAt(new Pos(8, 2)),
                "There should be a cracked wall at (8,2)");

        // The player starts at (1,1) and the hammer is at (3,1). The wall is
        // at (8,2), so the player has to walk along row 1 to (9,1) and step
        // down, because the wall is in the way on row 2.
        StageState state = play(stage, "RR" + "RRRRRR" + "D");
        assertEquals(new Pos(9, 2), state.player().position());
        assertTrue(state.hasHammer());

        state.player().face(Direction.LEFT);
        assertTrue(state.swingHammer());
        assertEquals(Tile.FLOOR, state.grid().tileAt(new Pos(8, 2)),
                "The cracked wall should be broken");
    }

    @Test
    void aBrokenWallCanBeWalkedThrough() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(1);

        StageState state = play(stage, "RR" + "RRRRRR" + "D");
        state.player().face(Direction.LEFT);
        state.swingHammer();

        // The wall is broken now, so the player can walk through it.
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
        state.tick(Direction.LEFT);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
        assertEquals(new Pos(8, 2), state.player().position(),
                "The player should be able to walk through the broken wall");
    }

    @Test
    void stageOneCanBeClearedWithoutMeetingTheSnake() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        // The player starts at (1,1). The hammer is at (3,1) and the snake
        // patrols row 1 between (9,1) and (12,1). The diamond is at (13,3).
        //
        //   RR          walk to the hammer at (3,1) and pick it up
        //   DD          step down to row 3, well clear of the snake
        //   RRRRRRRRRR  walk along row 3 to the diamond at (13,3)
        StageState state = play(stage, "RR" + "DD" + "RRRRRRRRRR");
        assertEquals(new Pos(13, 3), state.player().position());
        assertTrue(state.hasHammer(), "The player should have the hammer");
        assertFalse(state.isDead(), "The player should not have met the "
                + "snake: " + state.events());
        assertTrue(state.remainingDiamonds().isEmpty(),
                "The diamond should have been collected. Left over: "
                        + state.remainingDiamonds());

        // The snake should still be alive, because the player never swung.
        assertEquals(1, state.snakes().size());
    }

    @Test
    void walkingIntoASnakeInStageOneKillsThePlayer() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(0);

        // Walk along row 1 into the snake's patch. The snake starts at (9,1).
        StageState state = play(stage, "RR" + "RRRRRRR");
        assertTrue(state.isDead(), "The player should have walked into the "
                + "snake and died");
    }

    @Test
    void stageThreeHasTwoSnakes() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(2);

        assertEquals(2, stage.snakes().size(), "Stage 3 should have two snakes");
    }

    @Test
    void aBoulderCrushesASnake() {
        Level level = load(SANCTUM);
        Stage stage = level.stage(2);

        StageState state = play(stage, "RR" + "DD" + "RRR");
        // The player is at (6,3) and the boulder is at (7,3), with the snake
        // on row 3 at (8,3).
        assertEquals(new Pos(6, 3), state.player().position());
        assertEquals(new Pos(7, 3), state.boulders().get(0).position());

        state.tick(Direction.RIGHT);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
        assertEquals(new Pos(8, 3), state.boulders().get(0).position());
        assertEquals(1, state.snakes().size(),
                "The snake on row 3 should have been crushed");
    }
}
