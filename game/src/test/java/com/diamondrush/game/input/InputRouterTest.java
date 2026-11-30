package com.diamondrush.game.input;

import com.badlogic.gdx.Input;
import com.diamondrush.core.model.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for the input router.
 *
 * <p>These do not need a graphics context, so they run in a normal terminal.
 */
class InputRouterTest {

    @Test
    void arrowKeysMove() {
        InputRouter input = new InputRouter();

        input.keyDown(Input.Keys.UP);
        assertEquals(InputRouter.Action.MOVE_UP, input.poll());

        input.keyDown(Input.Keys.DOWN);
        assertEquals(InputRouter.Action.MOVE_DOWN, input.poll());

        input.keyDown(Input.Keys.LEFT);
        assertEquals(InputRouter.Action.MOVE_LEFT, input.poll());

        input.keyDown(Input.Keys.RIGHT);
        assertEquals(InputRouter.Action.MOVE_RIGHT, input.poll());
    }

    @Test
    void wasdAlsoMoves() {
        InputRouter input = new InputRouter();

        input.keyDown(Input.Keys.W);
        assertEquals(InputRouter.Action.MOVE_UP, input.poll());

        input.keyDown(Input.Keys.S);
        assertEquals(InputRouter.Action.MOVE_DOWN, input.poll());

        input.keyDown(Input.Keys.A);
        assertEquals(InputRouter.Action.MOVE_LEFT, input.poll());

        input.keyDown(Input.Keys.D);
        assertEquals(InputRouter.Action.MOVE_RIGHT, input.poll());
    }

    @Test
    void holdingAKeyDoesNotFireTheActionTwice() {
        InputRouter input = new InputRouter();

        input.keyDown(Input.Keys.RIGHT);
        assertEquals(InputRouter.Action.MOVE_RIGHT, input.poll());

        // The key is still held, so nothing new happens.
        assertNull(input.poll());
    }

    @Test
    void releasingAndPressingAgainFiresTheActionAgain() {
        InputRouter input = new InputRouter();

        input.keyDown(Input.Keys.RIGHT);
        input.poll();

        input.keyUp(Input.Keys.RIGHT);
        input.keyDown(Input.Keys.RIGHT);

        assertEquals(InputRouter.Action.MOVE_RIGHT, input.poll());
    }

    @Test
    void pollReturnsNullWhenNothingWasPressed() {
        assertNull(new InputRouter().poll());
    }

    @Test
    void keysWeDoNotCareAboutAreIgnored() {
        InputRouter input = new InputRouter();

        input.keyDown(Input.Keys.F1);

        assertNull(input.poll());
    }

    @Test
    void spaceSwingsAndEscapePauses() {
        InputRouter input = new InputRouter();

        input.keyDown(Input.Keys.SPACE);
        assertEquals(InputRouter.Action.SWING, input.poll());

        input.keyDown(Input.Keys.ESCAPE);
        assertEquals(InputRouter.Action.PAUSE, input.poll());
    }

    @Test
    void movementActionsMapToDirections() {
        assertEquals(Direction.UP, InputRouter.directionOf(InputRouter.Action.MOVE_UP));
        assertEquals(Direction.DOWN, InputRouter.directionOf(InputRouter.Action.MOVE_DOWN));
        assertEquals(Direction.LEFT, InputRouter.directionOf(InputRouter.Action.MOVE_LEFT));
        assertEquals(Direction.RIGHT, InputRouter.directionOf(InputRouter.Action.MOVE_RIGHT));
    }

    @Test
    void nonMovementActionsHaveNoDirection() {
        assertNull(InputRouter.directionOf(InputRouter.Action.SWING));
        assertNull(InputRouter.directionOf(InputRouter.Action.PAUSE));
    }
}
