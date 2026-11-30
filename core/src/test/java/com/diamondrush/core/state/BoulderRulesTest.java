package com.diamondrush.core.state;

import com.diamondrush.core.entities.Boulder;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.LevelLoader;
import com.diamondrush.core.level.Stage;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the boulder rules.
 *
 * <p>The rules being tested come from the brief: boulders are pushed by
 * walking into them, they cannot be pushed into a wall or into another
 * boulder, they fill pits they are pushed into, and they crush enemies they
 * are pushed into.
 */
class BoulderRulesTest {

    /**
     * A wide open room. The player starts immediately to the left of the
     * boulder, so walking right pushes it.
     */
    private static final String ROOM = """
            name=Room

            @##########
            #........#
            #........#
            ##########

            player=2,1
            boulders=3,1
            """;

    /**
     * A room with a pit in the floor. The boulder sits immediately to the
     * left of the pit, so one push fills it.
     *
     * <p>The row is ten characters wide, like every other row: a wall at
     * each end and eight tiles of floor in between. The pit is at column 4,
     * which is where the boulder lands when it is pushed to the right.
     */
    private static final String PIT_ROOM = """
            name=Pit

            @##########
            #........#
            #... ....#
            ##########

            player=1,1
            boulders=3,2
            """;

    /** A room with a boulder and a snake next to each other. */
    private static final String SNAKE_ROOM = """
            name=Snake

            @##########
            #........#
            #........#
            ##########

            player=1,1
            boulders=3,1
            snakes=4,1
            """;

    private static StageState load(String text) {
        Level level = LevelLoader.load(text);
        Stage stage = level.stage(0);
        return new StageState(stage);
    }

    /**
     * Pushes the first boulder in a direction.
     *
     * <p>The tests call this rather than {@code tryMove} when they want to
     * isolate the pushing rules from the player's own movement.
     */
    private static boolean push(StageState state, Direction direction) {
        return state.tryPushBoulder(state.boulders().get(0), direction);
    }

    // ---------------------------------------------------------------------
    // Pushing
    // ---------------------------------------------------------------------

    @Test
    void theBoulderStartsWhereTheFileSays() {
        StageState state = load(ROOM);

        assertEquals(1, state.boulders().size());
        assertEquals(new Pos(3, 1), state.boulders().get(0).position());
    }

    @Test
    void walkingIntoABoulderPushesIt() {
        StageState state = load(ROOM);

        state.tryMove(Direction.RIGHT);

        assertEquals(new Pos(4, 1), state.boulders().get(0).position(),
                "The boulder should have been pushed along");
        assertEquals(new Pos(3, 1), state.player().position(),
                "The player should have followed the boulder into the tile it left");
    }

    @Test
    void theBoulderKeepsBothPositionsWhileItRolls() {
        StageState state = load(ROOM);

        state.tryMove(Direction.RIGHT);

        Boulder boulder = state.boulders().get(0);
        assertEquals(new Pos(3, 1), boulder.previousPosition());
        assertEquals(new Pos(4, 1), boulder.position());
        assertTrue(boulder.isMoving(), "The boulder should be rolling");
    }

    @Test
    void aBoulderThatCannotMoveBlocksThePlayer() {
        StageState state = load("""
                name=Blocked

                @####
                #..#
                ####

                player=1,1
                boulders=2,1
                """);

        assertFalse(state.tryMove(Direction.RIGHT),
                "The boulder is against the wall, so it cannot move and neither can the player");
        assertEquals(new Pos(1, 1), state.player().position());
        assertEquals(new Pos(2, 1), state.boulders().get(0).position());
    }

    @Test
    void aBoulderStopsAgainstAWall() {
        StageState state = load(ROOM);
        // The room is ten columns wide, so the wall is at column 9 and the
        // boulder can roll no further than column 8.
        for (int i = 0; i < 8; i++) {
            push(state, Direction.RIGHT);
            state.tick();
        }

        assertEquals(new Pos(8, 1), state.boulders().get(0).position(),
                "The boulder should have stopped against the wall");
    }

    @Test
    void aBoulderCannotBePushedIntoAnotherBoulder() {
        StageState state = load("""
                name=Two

                @##########
                #........#
                #........#
                ##########

                player=1,1
                boulders=3,1;4,1
                """);

        assertFalse(push(state, Direction.RIGHT),
                "The second boulder blocks the push");
        assertEquals(new Pos(3, 1), state.boulders().get(0).position());
    }

    @Test
    void aBoulderCannotBePushedOffTheEdgeOfTheStage() {
        StageState state = load("""
                name=Edge

                @####
                #..#
                ####

                player=1,1
                boulders=2,1
                """);

        assertFalse(push(state, Direction.RIGHT));
        assertEquals(new Pos(2, 1), state.boulders().get(0).position());
    }

    @Test
    void aBoulderCannotBePushedIntoACrackedWall() {
        StageState state = load("""
                name=Cracked

                @######
                #..C.#
                ######

                player=1,1
                boulders=2,1
                """);

        assertFalse(push(state, Direction.RIGHT));
        assertEquals(new Pos(2, 1), state.boulders().get(0).position());
    }

    // ---------------------------------------------------------------------
    // Pits
    // ---------------------------------------------------------------------

    @Test
    void aBoulderPushedIntoAPitFillsIt() {
        StageState state = load(PIT_ROOM);

        // The boulder is at (3,2) and the pit starts at (4,2).
        push(state, Direction.RIGHT);

        assertEquals(new Pos(4, 2), state.boulders().get(0).position());
        assertEquals(Tile.PIT_FILLED, state.grid().tileAt(new Pos(4, 2)),
                "The pit should have been filled");
    }

    @Test
    void fillingAPitIsReportedToTheRenderer() {
        StageState state = load(PIT_ROOM);

        push(state, Direction.RIGHT);

        assertTrue(state.events().contains(StageState.Event.BOULDER_FILLED_PIT));
    }

    @Test
    void aFilledPitCanBeWalkedOn() {
        StageState state = load(PIT_ROOM);

        push(state, Direction.RIGHT);

        assertTrue(state.grid().isWalkable(new Pos(4, 2)),
                "A filled pit should be safe to stand on");
    }

    @Test
    void anUnfilledPitIsStillDeadly() {
        StageState state = load(PIT_ROOM);

        assertFalse(state.grid().isWalkable(new Pos(4, 2)));
        assertEquals(Tile.PIT, state.grid().tileAt(new Pos(4, 2)));
    }

    @Test
    void aBoulderRestingOnAFilledPitStaysThere() {
        StageState state = load(PIT_ROOM);

        push(state, Direction.RIGHT);
        state.tick();
        state.tick();

        assertEquals(new Pos(4, 2), state.boulders().get(0).position(),
                "The boulder should rest on the rubble it filled");
        assertEquals(Tile.PIT_FILLED, state.grid().tileAt(new Pos(4, 2)));
    }

    // ---------------------------------------------------------------------
    // Crushing enemies
    // ---------------------------------------------------------------------

    @Test
    void aBoulderPushedIntoASnakeCrushesIt() {
        StageState state = load(SNAKE_ROOM);

        push(state, Direction.RIGHT);

        assertEquals(new Pos(4, 1), state.boulders().get(0).position());
        assertTrue(state.snakes().isEmpty(), "The snake should have been crushed");
    }

    @Test
    void crushingASnakeIsReportedToTheRenderer() {
        StageState state = load(SNAKE_ROOM);

        push(state, Direction.RIGHT);

        assertTrue(state.events().contains(StageState.Event.BOULDER_CRUSHED_ENEMY));
    }

    @Test
    void aCrushedSnakeStaysDead() {
        StageState state = load(SNAKE_ROOM);

        push(state, Direction.RIGHT);
        state.tick();
        state.tick();

        assertTrue(state.snakes().isEmpty());
    }

    @Test
    void aTickWithADirectionPushesTheBoulder() {
        StageState state = load(ROOM);

        state.tick(Direction.RIGHT);

        assertEquals(new Pos(4, 1), state.boulders().get(0).position());
        assertEquals(new Pos(3, 1), state.player().position());
    }

    @Test
    void aTickWithNoDirectionLeavesEverythingAlone() {
        StageState state = load(ROOM);

        state.tick();

        assertEquals(new Pos(3, 1), state.boulders().get(0).position());
        assertEquals(new Pos(2, 1), state.player().position());
    }

    @Test
    void theEventsAreClearedOnTheNextTick() {
        StageState state = load(PIT_ROOM);

        push(state, Direction.RIGHT);
        assertTrue(state.events().contains(StageState.Event.BOULDER_FILLED_PIT));

        state.tick();

        assertFalse(state.events().contains(StageState.Event.BOULDER_FILLED_PIT),
                "The renderer should only see the events from the current tick");
    }

    // ---------------------------------------------------------------------
    // Finding boulders
    // ---------------------------------------------------------------------

    @Test
    void aBoulderCanBeFoundByItsPosition() {
        StageState state = load(ROOM);

        assertNotNull(state.boulderAt(new Pos(3, 1)));
        assertNull(state.boulderAt(new Pos(5, 1)));
    }

    @Test
    void pushingIsIgnoredWhenThereIsNoBoulderThere() {
        StageState state = load(ROOM);

        assertNull(state.boulderAt(new Pos(2, 2)));
        assertTrue(state.tryMove(Direction.DOWN),
                "There is nothing to push, so the player just moves");
        assertEquals(new Pos(2, 2), state.player().position());
    }
}
