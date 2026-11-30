package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.SnakeSpec;
import com.diamondrush.core.model.Pos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules for how a snake patrols its path.
 *
 * <p>There are two kinds of path. A looping path is a ring, so the snake
 * walks the same way round forever. An open path has ends, so the snake walks
 * to the end and then turns around and walks back.
 */
class SnakeTest {

    /** A straight path of four tiles, from (2,2) to (5,2). */
    private static Snake straight(boolean loops) {
        List<Pos> path = List.of(
                new Pos(2, 2), new Pos(3, 2), new Pos(4, 2), new Pos(5, 2));
        return new Snake(new SnakeSpec(path.get(0), path, loops), 0);
    }

    /** A loop of three tiles: (2,2), (3,2) and (4,2). */
    private static Snake loop() {
        // The level loader drops the closing tile of a loop, so the path the
        // snake walks is the three tiles in between.
        List<Pos> path = List.of(new Pos(2, 2), new Pos(3, 2), new Pos(4, 2));
        return new Snake(new SnakeSpec(path.get(0), path, true), 0);
    }

    @Test
    void aSnakeStartsOnTheFirstTileOfItsPath() {
        Snake snake = straight(false);
        assertEquals(new Pos(2, 2), snake.position());
        assertEquals(new Pos(2, 2), snake.previousPosition());
    }

    @Test
    void aSnakeDoesNotMoveUntilItsMoveTimeIsUp() {
        Snake snake = straight(false);
        tick(snake, GameConfig.SNAKE_MOVE_TICKS - 1);
        assertEquals(new Pos(2, 2), snake.position(),
                "The snake should still be on its starting tile");
    }

    @Test
    void aSnakeMovesOnAfterItsMoveTimeIsUp() {
        Snake snake = straight(false);
        tick(snake, GameConfig.SNAKE_MOVE_TICKS);
        assertEquals(new Pos(3, 2), snake.position());
    }

    @Test
    void aSnakeKeepsMovingDownItsPath() {
        Walker snake = new Walker(straight(false));
        assertEquals(new Pos(3, 2), snake.after(1));
        assertEquals(new Pos(4, 2), snake.after(2));
        assertEquals(new Pos(5, 2), snake.after(3));
    }

    @Test
    void anOpenPathTurnsAroundAtTheEnd() {
        Walker snake = new Walker(straight(false));
        assertEquals(new Pos(5, 2), snake.after(3));
        assertEquals(new Pos(4, 2), snake.after(4),
                "The snake should turn around at the end of the path");
        assertEquals(new Pos(3, 2), snake.after(5));
        assertEquals(new Pos(2, 2), snake.after(6));
    }

    @Test
    void anOpenPathTurnsAroundAgainAtTheOtherEnd() {
        Walker snake = new Walker(straight(false));
        assertEquals(new Pos(2, 2), snake.after(6));
        assertEquals(new Pos(3, 2), snake.after(7),
                "The snake should turn around at the start of the path too");
    }

    @Test
    void aLoopingPathWrapsAroundTheEnd() {
        Walker snake = new Walker(loop());
        assertEquals(new Pos(3, 2), snake.after(1));
        assertEquals(new Pos(4, 2), snake.after(2));
        assertEquals(new Pos(2, 2), snake.after(3),
                "The snake should wrap back to the start of a loop");
    }

    @Test
    void aLoopingPathKeepsGoingRoundForever() {
        Walker snake = new Walker(loop());
        assertEquals(new Pos(3, 2), snake.after(4));
        assertEquals(new Pos(4, 2), snake.after(5));
        assertEquals(new Pos(2, 2), snake.after(6));
    }

    @Test
    void aSnakeWithOneTileStaysPut() {
        Snake snake = new Snake(new SnakeSpec(new Pos(2, 2), List.of(new Pos(2, 2)), false), 0);
        tick(snake, GameConfig.SNAKE_MOVE_TICKS * 10);
        assertEquals(new Pos(2, 2), snake.position());
    }

    @Test
    void aSnakeRemembersWhereItIsOnItsPath() {
        Snake snake = straight(false);
        new Walker(snake).after(2);
        assertEquals(2, snake.pathIndex());
        assertEquals(new Pos(4, 2), snake.position());
    }

    @Test
    void aSnakeCanBePutBackOnItsPath() {
        Snake snake = straight(false);
        new Walker(snake).after(3);
        snake.restoreTo(1, new Pos(3, 2));
        assertEquals(new Pos(3, 2), snake.position());
        assertEquals(1, snake.pathIndex());
    }

    @Test
    void aSnakeRemembersItsIdentity() {
        Snake snake = new Snake(new SnakeSpec(new Pos(2, 2), List.of(new Pos(2, 2)), false), 7);
        assertEquals(7, snake.identity());
    }

    @Test
    void aSnakeKnowsWhenItIsMoving() {
        Snake snake = straight(false);
        assertFalse(snake.isMoving(),
                "A snake that has not stepped yet is standing still");
        tick(snake, GameConfig.SNAKE_MOVE_TICKS);
        assertTrue(snake.isMoving(),
                "The snake is on its way to the next tile");
    }

    @Test
    void aSnakeCarriesOnWalkingAfterItIsPutBackOnItsPath() {
        Snake snake = straight(false);
        snake.teleportTo(new Pos(5, 2));
        assertEquals(new Pos(5, 2), snake.position());
        // The snake waits a whole move before it sets off, and then it is
        // on its way back down the path.
        tick(snake, GameConfig.SNAKE_MOVE_TICKS);
        assertEquals(new Pos(4, 2), snake.position(),
                "The snake should carry on walking after being moved");
    }

    /** Ticks the snake a number of times. */
    private static void tick(Snake snake, int ticks) {
        for (int t = 0; t < ticks; t++) {
            snake.tick();
        }
    }

    /**
     * Drives a snake and keeps count of how many steps it has taken.
     *
     * <p>The snake itself does not count its steps, so the test helper does
     * it instead. That way "wait for step three" means the same thing
     * whether it is asked for on its own or after "wait for step two", and
     * the leftover ticks are never lost.
     */
    private static final class Walker {

        private final Snake snake;
        private int stepsTaken;

        private Walker(Snake snake) {
            this.snake = snake;
        }

        /**
         * Waits until the snake has taken the given number of steps, counted
         * from the start, and returns where it is then.
         */
        private Pos after(int steps) {
            while (stepsTaken < steps) {
                // Wait until the snake is one tick away from stepping.
                while (snake.ticksUntilNextMove() != 1) {
                    snake.tick();
                }
                snake.tick();
                stepsTaken++;
            }
            return snake.position();
        }
    }
}
