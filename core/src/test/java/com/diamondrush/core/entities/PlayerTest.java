package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the player's movement rules. */
class PlayerTest {

    /** A 5x5 room with a wall border and floor inside. */
    private static Grid room() {
        return new Grid(List.of(
                "#####",
                "#...#",
                "#...#",
                "#...#",
                "#####"), Map.of('#', Tile.WALL, '.', Tile.FLOOR));
    }

    @Test
    void startsAtTheGivenPosition() {
        Player player = new Player(new Pos(2, 2));

        assertEquals(new Pos(2, 2), player.position());
        assertFalse(player.isMoving());
    }

    @Test
    void movingRightChangesTheTile() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        assertTrue(player.tryMove(Direction.RIGHT, grid));

        assertEquals(new Pos(3, 2), player.position());
        assertEquals(Direction.RIGHT, player.facing());
    }

    @Test
    void movingUpChangesTheTile() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        assertTrue(player.tryMove(Direction.UP, grid));

        assertEquals(new Pos(2, 1), player.position());
    }

    @Test
    void cannotMoveIntoAWall() {
        Grid grid = room();
        Player player = new Player(new Pos(1, 2));

        // The player is standing next to the left hand wall.
        assertFalse(player.tryMove(Direction.LEFT, grid),
                "Moving left from (1,2) would land on the wall at (0,2)");

        // The player stays exactly where they were.
        assertEquals(new Pos(1, 2), player.position());
    }

    @Test
    void cannotMoveOutsideTheGrid() {
        Grid grid = room();
        Player player = new Player(new Pos(1, 1));

        assertFalse(player.tryMove(Direction.LEFT, grid));
        assertFalse(player.tryMove(Direction.UP, grid));

        assertEquals(new Pos(1, 1), player.position());
    }

    @Test
    void cannotStartASecondStepWhileOneIsInProgress() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        assertTrue(player.tryMove(Direction.RIGHT, grid));
        assertFalse(player.tryMove(Direction.DOWN, grid),
                "The player should not be able to turn mid-step");

        assertEquals(new Pos(3, 2), player.position());
    }

    @Test
    void aStepTakesTheConfiguredNumberOfTicks() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.tryMove(Direction.RIGHT, grid);
        assertTrue(player.isMoving());

        for (int i = 0; i < GameConfig.STEP_TICKS - 1; i++) {
            player.tick();
            assertTrue(player.isMoving(), "The step should still be running at tick " + i);
        }

        player.tick();
        assertFalse(player.isMoving(), "The step should be finished");
    }

    @Test
    void canStartANewStepOnceTheLastOneFinished() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.tryMove(Direction.RIGHT, grid);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            player.tick();
        }

        assertTrue(player.tryMove(Direction.DOWN, grid));
        assertEquals(new Pos(3, 3), player.position());
    }

    @Test
    void thePreviousPositionIsKeptDuringAStepForTheRenderer() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.tryMove(Direction.RIGHT, grid);

        // The renderer lerps between these two while the step is running.
        assertEquals(new Pos(2, 2), player.previousPosition());
        assertEquals(new Pos(3, 2), player.position());
    }

    @Test
    void thePreviousPositionCatchesUpWhenTheStepEnds() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.tryMove(Direction.RIGHT, grid);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            player.tick();
        }

        assertEquals(player.position(), player.previousPosition(),
                "When standing still the two positions should match");
    }

    @Test
    void facingChangesEvenWhenTheMoveIsBlocked() {
        Grid grid = room();
        Player player = new Player(new Pos(1, 1));

        // The player can look at a wall even though they cannot walk into it.
        assertFalse(player.tryMove(Direction.LEFT, grid));
        assertEquals(Direction.LEFT, player.facing());
    }

    @Test
    void stepProgressRunsFromZeroToOne() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.tryMove(Direction.RIGHT, grid);
        assertEquals(0f, player.stepProgress(), 0.001f);

        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            player.tick();
        }

        assertEquals(1f, player.stepProgress(), 0.001f);
    }

    @Test
    void teleportingPlacesThePlayerAndClearsAnyStep() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.tryMove(Direction.RIGHT, grid);
        player.teleportTo(new Pos(1, 1));

        assertEquals(new Pos(1, 1), player.position());
        assertEquals(new Pos(1, 1), player.previousPosition());
        assertFalse(player.isMoving());
    }

    @Test
    void thePlayerCanTurnWithoutMoving() {
        Grid grid = room();
        Player player = new Player(new Pos(2, 2));

        player.face(Direction.UP);

        assertEquals(Direction.UP, player.facing());
        assertEquals(new Pos(2, 2), player.position());
    }
}
