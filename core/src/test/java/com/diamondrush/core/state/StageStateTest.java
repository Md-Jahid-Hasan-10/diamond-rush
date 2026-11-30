package com.diamondrush.core.state;

import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.LevelLoader;
import com.diamondrush.core.level.Stage;
import com.diamondrush.core.model.Pos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the state of a stage that is being played.
 *
 * <p>The stage data says where things start; the state says where they are.
 * These tests check that the state starts off matching the file, and that
 * the rules applied to it do the right thing.
 */
class StageStateTest {

    /** A stage with a few diamonds, a checkpoint and a switch. */
    private static final String LEVEL = """
            name=State

            @#######
            #..C..#
            #.....#
            #######

            player=1,1
            diamonds=2,1;3,1;4,1
            checkpoints=3,2
            switches=lever1:5,1
            """;

    private static StageState newState() {
        Level level = LevelLoader.load(LEVEL);
        Stage stage = level.stage(0);
        return new StageState(stage);
    }

    @Test
    void thePlayerStartsWhereTheFileSays() {
        StageState state = newState();

        assertEquals(new Pos(1, 1), state.player().position());
    }

    @Test
    void allTheDiamondsStartOnTheFloor() {
        StageState state = newState();

        assertEquals(3, state.remainingDiamonds().size());
        assertEquals(0, state.diamonds().total());
    }

    @Test
    void takingADiamondRemovesItFromTheFloorAndCountsIt() {
        StageState state = newState();

        assertTrue(state.collectDiamond(new Pos(2, 1)));

        assertEquals(2, state.remainingDiamonds().size());
        assertEquals(1, state.diamonds().total());
    }

    @Test
    void takingADiamondThatIsNotThereDoesNothing() {
        StageState state = newState();

        assertFalse(state.collectDiamond(new Pos(6, 1)));

        assertEquals(3, state.remainingDiamonds().size());
        assertEquals(0, state.diamonds().total());
    }

    @Test
    void theSameDiamondCannotBeTakenTwice() {
        StageState state = newState();

        assertTrue(state.collectDiamond(new Pos(2, 1)));
        assertFalse(state.collectDiamond(new Pos(2, 1)));

        assertEquals(1, state.diamonds().total());
    }

    @Test
    void droppingADiamondPutsItBackWithoutCountingItAgain() {
        StageState state = newState();

        state.collectDiamond(new Pos(2, 1));
        state.dropDiamond(new Pos(2, 1));

        assertEquals(3, state.remainingDiamonds().size());
        assertEquals(1, state.diamonds().total());
    }

    @Test
    void reachingACheckpointBanksTheDiamonds() {
        StageState state = newState();

        state.collectDiamond(new Pos(2, 1));
        state.activateCheckpoint(new Pos(3, 2));

        assertEquals(1, state.diamonds().banked());
        assertEquals(0, state.diamonds().sinceCheckpoint());
    }

    @Test
    void reachingTheSameCheckpointTwiceDoesNotBankTwice() {
        StageState state = newState();

        state.collectDiamond(new Pos(2, 1));
        state.activateCheckpoint(new Pos(3, 2));
        state.activateCheckpoint(new Pos(3, 2));

        assertEquals(1, state.diamonds().banked());
        assertEquals(1, state.diamonds().total());
    }

    @Test
    void switchesStartOffAndCanBeTurnedOn() {
        StageState state = newState();

        assertFalse(state.isSwitchOn("lever1"));

        state.setSwitch("lever1", true);

        assertTrue(state.isSwitchOn("lever1"));
    }

    @Test
    void keysAreHeldOnlyOnce() {
        StageState state = newState();

        state.addKey("red");
        state.addKey("red");

        assertEquals(1, state.heldKeys().size());
        assertTrue(state.removeKey("red"));
        assertFalse(state.removeKey("red"));
    }

    @Test
    void doorsAndGatesStartClosed() {
        StageState state = newState();

        assertFalse(state.isDoorOpen("red"));
        assertFalse(state.isGateOpen("lever1"));

        state.openDoor("red");
        state.openGate("lever1");

        assertTrue(state.isDoorOpen("red"));
        assertTrue(state.isGateOpen("lever1"));
    }

    @Test
    void theStageKeepsCountingTheTicks() {
        StageState state = newState();

        state.tick();
        state.tick();

        assertEquals(2, state.ticksElapsed());
    }
}
