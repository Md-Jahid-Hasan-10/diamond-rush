package com.diamondrush.game.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.diamondrush.core.model.Direction;

/**
 * Turns key presses into game actions.
 *
 * <p>Input lives in its own class so that the rest of the game never asks
 * libGDX about keys directly. When we add touch controls for the Android
 * version we add another source of actions here, and nothing else in the
 * game has to change.
 *
 * <p>Actions are edge triggered: a key press fires the action once, on the
 * frame the key goes down. Holding a key does not repeat the action, which
 * is what we want for tile-by-tile movement - the player has to press again
 * for the next step.
 */
public final class InputRouter extends InputAdapter {

    /** The things the player can ask for. */
    public enum Action {
        MOVE_UP,
        MOVE_DOWN,
        MOVE_LEFT,
        MOVE_RIGHT,
        SWING,
        PAUSE
    }

    private final java.util.EnumSet<Action> pressed = java.util.EnumSet.noneOf(Action.class);

    /** The action that was requested this frame, if any. */
    private Action pending;

    @Override
    public boolean keyDown(int keycode) {
        Action action = actionFor(keycode);
        if (action == null) {
            return false;
        }
        // A key repeat should not fire the action again.
        if (pressed.add(action)) {
            pending = action;
        }
        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        Action action = actionFor(keycode);
        if (action != null) {
            pressed.remove(action);
        }
        return action != null;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        // Touch controls arrive with the Android port. For now a tap is
        // ignored so it does not accidentally swing the hammer.
        return false;
    }

    /**
     * Takes the action requested this frame.
     *
     * @return the action, or null if nothing was pressed
     */
    public Action poll() {
        Action action = pending;
        pending = null;
        return action;
    }

    /** The direction for a movement action, or null if it is not a movement. */
    public static Direction directionOf(Action action) {
        switch (action) {
            case MOVE_UP:
                return Direction.UP;
            case MOVE_DOWN:
                return Direction.DOWN;
            case MOVE_LEFT:
                return Direction.LEFT;
            case MOVE_RIGHT:
                return Direction.RIGHT;
            default:
                return null;
        }
    }

    /** Maps a key code to an action, or null for keys we do not care about. */
    private static Action actionFor(int keycode) {
        switch (keycode) {
            case Input.Keys.UP:
            case Input.Keys.W:
                return Action.MOVE_UP;
            case Input.Keys.DOWN:
            case Input.Keys.S:
                return Action.MOVE_DOWN;
            case Input.Keys.LEFT:
            case Input.Keys.A:
                return Action.MOVE_LEFT;
            case Input.Keys.RIGHT:
            case Input.Keys.D:
                return Action.MOVE_RIGHT;
            case Input.Keys.SPACE:
                return Action.SWING;
            case Input.Keys.ESCAPE:
            case Input.Keys.P:
                return Action.PAUSE;
            default:
                return null;
        }
    }
}
