package com.diamondrush.core.state;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.LevelLoader;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules for keys and doors.
 *
 * <p>Each test builds a tiny stage from level text, so the whole way from
 * a file to a rule is covered, not just the rule on its own.
 */
class KeyDoorRulesTest {

    /** A room with a red key and a red door. */
    private static final String KEY_AND_DOOR = """
            name=Key

            @##########
            #........#
            #........#
            ##########

            player=1,1
            keys=red:3,1
            doors=red:6,1
            """;

    /** The same room, but with a blue key instead of a red one. */
    private static final String WRONG_COLOUR = """
            name=Wrong

            @##########
            #........#
            #........#
            ##########

            player=1,1
            keys=blue:3,1
            doors=red:6,1
            """;

    @Test
    void aKeyOnTheFloorIsNotHeldYet() {
        StageState state = load(KEY_AND_DOOR);
        assertTrue(state.heldKeys().isEmpty());
        assertEquals(1, state.keysOnFloor().size());
        assertTrue(state.keysOnFloor().containsKey("red"));
    }

    @Test
    void walkingOntoAKeyPicksItUp() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.heldKeys().contains("red"));
        assertFalse(state.keysOnFloor().containsKey("red"));
    }

    @Test
    void pickingUpAKeyReportsAnEvent() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        List<StageState.Event> events = step(state, Direction.RIGHT);
        assertTrue(events.contains(StageState.Event.KEY_PICKED_UP));
    }

    @Test
    void aKeyIsOnlyPickedUpOnce() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertEquals(1, state.heldKeys().size());
    }

    @Test
    void aClosedDoorBlocksThePlayer() {
        StageState state = load(KEY_AND_DOOR);
        Pos door = new Pos(6, 1);
        assertEquals(Tile.DOOR_CLOSED, state.grid().tileAt(door));
        assertFalse(state.grid().isWalkable(door));
    }

    @Test
    void aDoorWithNoKeyStaysShut() {
        StageState state = load(KEY_AND_DOOR);
        // Walk up to the door without picking the key up.
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(5, 1), state.player().position());
        assertEquals(Tile.DOOR_CLOSED, state.grid().tileAt(new Pos(6, 1)));
        assertFalse(state.isDoorOpen("red"));
    }

    @Test
    void theWrongColourKeyDoesNotOpenTheDoor() {
        StageState state = load(WRONG_COLOUR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.heldKeys().contains("blue"));
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(5, 1), state.player().position());
        assertFalse(state.isDoorOpen("red"));
        assertTrue(state.heldKeys().contains("blue"));
    }

    @Test
    void theRightKeyOpensTheDoorAndIsUsedUp() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.heldKeys().contains("red"));

        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.isDoorOpen("red"));
        assertFalse(state.heldKeys().contains("red"));
        assertEquals(Tile.DOOR_OPEN, state.grid().tileAt(new Pos(6, 1)));
    }

    @Test
    void thePlayerWalksThroughAnOpenDoor() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        // The door is at x=6, so the third of these steps is the one that
        // opens it. The player ends up on the far side of it.
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(7, 1), state.player().position());
    }

    @Test
    void openingADoorReportsAnEvent() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        // The door opens on the way in, so the events of every step are
        // collected and checked together.
        List<StageState.Event> events = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            events.addAll(step(state, Direction.RIGHT));
        }
        assertTrue(events.contains(StageState.Event.DOOR_OPENED));
    }

    @Test
    void aKeyUsedOnADoorGoesBackToTheFloorWhenThePlayerDies() {
        StageState state = load(KEY_AND_DOOR);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.heldKeys().contains("red"));

        state.dropHeldKeys();
        assertTrue(state.heldKeys().isEmpty());
        assertEquals(new Pos(3, 1), state.keysOnFloor().get("red"));
    }

    private static StageState load(String text) {
        Level level = LevelLoader.load(text);
        return new StageState(level.stages().get(0));
    }

    /**
     * Takes one step in a direction and waits for it to finish.
     *
     * <p>A step takes {@link GameConfig#STEP_TICKS} ticks, and the player
     * cannot start another step until the last one is done, so a test that
     * wants to walk somewhere has to wait between the moves.
     *
     * <p>The waiting ticks are the ones that clear the event list, so the
     * events from the move itself are collected and returned. A test that
     * wants to know what happened during a step looks at those.
     */
    private static List<StageState.Event> step(StageState state, Direction direction) {
        state.tick(direction);
        List<StageState.Event> events = new ArrayList<>(state.events());
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
        return events;
    }
}
