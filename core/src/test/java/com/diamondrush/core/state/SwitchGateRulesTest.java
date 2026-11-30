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
 * The rules for switches and gates.
 */
class SwitchGateRulesTest {

    /** A room with a lever and a gate that it opens. */
    private static final String LEVER_AND_GATE = """
            name=Lever

            @##########
            #........#
            #........#
            ##########

            player=1,1
            switches=lever1:3,1
            gates=lever1:6,1
            """;

    /** A room with a lever and a boulder that can be pushed onto it. */
    private static final String LEVER_AND_BOULDER = """
            name=Pushed

            @##########
            #........#
            #........#
            ##########

            player=1,1
            boulders=4,1
            switches=lever1:6,1
            gates=lever1:8,1
            """;

    @Test
    void aSwitchStartsOff() {
        StageState state = load(LEVER_AND_GATE);
        assertFalse(state.isSwitchOn("lever1"));
    }

    @Test
    void aClosedGateBlocksThePlayer() {
        StageState state = load(LEVER_AND_GATE);
        assertEquals(Tile.GATE_CLOSED, state.grid().tileAt(new Pos(6, 1)));
        assertFalse(state.grid().isWalkable(new Pos(6, 1)));
    }

    @Test
    void standingOnASwitchFlipsIt() {
        StageState state = load(LEVER_AND_GATE);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.isSwitchOn("lever1"));
    }

    @Test
    void flippingASwitchOpensItsGate() {
        StageState state = load(LEVER_AND_GATE);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.isGateOpen("lever1"));
        assertEquals(Tile.GATE_OPEN, state.grid().tileAt(new Pos(6, 1)));
    }

    @Test
    void flippingASwitchReportsEvents() {
        StageState state = load(LEVER_AND_GATE);
        step(state, Direction.RIGHT);
        List<StageState.Event> events = step(state, Direction.RIGHT);
        assertTrue(events.contains(StageState.Event.SWITCH_FLIPPED));
        assertTrue(events.contains(StageState.Event.GATE_OPENED));
    }

    @Test
    void thePlayerWalksThroughAnOpenGate() {
        StageState state = load(LEVER_AND_GATE);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        // The gate is at x=6, so the third of these steps is the one that
        // opens it. The player ends up on the far side of it.
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(7, 1), state.player().position());
    }

    @Test
    void aSwitchLatchesAndStaysOn() {
        StageState state = load(LEVER_AND_GATE);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.isSwitchOn("lever1"));

        // Step away and come back. The switch must not turn itself off.
        step(state, Direction.DOWN);
        step(state, Direction.RIGHT);
        step(state, Direction.UP);
        step(state, Direction.LEFT);
        assertTrue(state.isSwitchOn("lever1"));
        assertTrue(state.isGateOpen("lever1"));
    }

    @Test
    void flippingASwitchTwiceDoesNothingTheSecondTime() {
        StageState state = load(LEVER_AND_GATE);
        assertTrue(state.flipSwitch("lever1"));
        assertFalse(state.flipSwitch("lever1"));
    }

    @Test
    void aBoulderPushedOntoASwitchFlipsIt() {
        StageState state = load(LEVER_AND_BOULDER);
        assertFalse(state.isSwitchOn("lever1"));

        // The player starts two tiles away from the boulder, so the first
        // step just walks. The second walks up to the boulder, and the
        // third and fourth push it along to the switch at x=6.
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(6, 1), state.boulders().get(0).position());
        assertTrue(state.isSwitchOn("lever1"));
        assertTrue(state.isGateOpen("lever1"));
    }

    @Test
    void aSwitchWithNoGateIsStillFlipped() {
        String text = """
                name=NoGate

                @##########
                #........#
                #........#
                ##########

                player=1,1
                switches=lever1:3,1
                """;
        StageState state = load(text);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.isSwitchOn("lever1"));
        assertTrue(state.openGates().isEmpty());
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
