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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules for checkpoints, death and respawning.
 *
 * <p>The important rule is the two-counter diamond rule: diamonds collected
 * before a checkpoint survive a death, and diamonds collected after it are
 * lost. Every other test here is about the state being put back exactly as
 * it was.
 */
class CheckpointTest {

    /**
     * A corridor with a checkpoint in the middle and a pit on the second
     * row, so the player can be put somewhere deadly on purpose.
     *
     * <p>Grid is 12 wide: 0 and 11 are the walls. Row 1 is the walkway and
     * row 2 has a pit at column 2.
     */
    private static final String CORRIDOR = """
            name=Corridor

            @############
            #..........#
            #. ........#
            ############
            """;

    /** The pit in the corridor, on row 2. */
    private static final Pos PIT = new Pos(2, 2);

    @Test
    void aStageStartsWithNoCheckpointReached() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=6,1");
        assertTrue(state.activatedCheckpoints().isEmpty());
        assertNull(state.checkpoint());
    }

    @Test
    void standingOnACheckpointReachesIt() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.activatedCheckpoints().contains(new Pos(3, 1)));
        assertNotNull(state.checkpoint());
    }

    @Test
    void reachingACheckpointIsReported() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        step(state, Direction.RIGHT);
        List<StageState.Event> events = step(state, Direction.RIGHT);
        assertTrue(events.contains(StageState.Event.CHECKPOINT_REACHED));
    }

    @Test
    void reachingTheSameCheckpointTwiceOnlyCountsOnce() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        state.diamonds().collect();
        int banked = state.diamonds().banked();

        step(state, Direction.RIGHT);
        step(state, Direction.LEFT);
        assertEquals(banked, state.diamonds().banked(),
                "The diamonds should not be banked a second time");
    }

    @Test
    void walkingIntoAPitKillsThePlayer() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        // Put the player on the pit directly.
        state.player().teleportTo(PIT);
        state.tick();
        assertTrue(state.isDead());
    }

    @Test
    void aDeadPlayerIsReported() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        state.player().teleportTo(PIT);
        state.tick();
        assertTrue(state.events().contains(StageState.Event.PLAYER_DIED));
    }

    @Test
    void aDeadPlayerDoesNotMove() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        state.player().teleportTo(PIT);
        state.tick();
        Pos where = state.player().position();
        state.tick(Direction.RIGHT);
        assertEquals(where, state.player().position());
    }

    @Test
    void aDeadPlayerStaysDeadUntilTheyAreRespawned() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        state.player().teleportTo(PIT);
        state.tick();

        // The stage is frozen until the screen asks for a respawn, so the
        // player can see what killed them.
        for (int i = 0; i < 120; i++) {
            state.tick();
        }
        assertTrue(state.isDead(), "The player should still be waiting to respawn");

        state.respawn();
        assertFalse(state.isDead());
    }

    @Test
    void respawningWhenNotDeadDoesNothing() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        state.respawn();
        assertFalse(state.isDead());
        assertEquals(new Pos(1, 1), state.player().position(),
                "The player should not have moved");
    }

    @Test
    void respawningPutsThePlayerBackAtTheCheckpoint() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertEquals(new Pos(3, 1), state.player().position());

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertEquals(new Pos(3, 1), state.player().position());
        assertFalse(state.isDead());
    }

    @Test
    void respawningIsReported() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertTrue(state.events().contains(StageState.Event.RESPAWNED));
    }

    @Test
    void dyingBeforeAnyCheckpointGoesBackToTheStart() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=6,1");
        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertEquals(new Pos(1, 1), state.player().position());
    }

    @Test
    void diamondsCollectedBeforeTheCheckpointSurviveADeath() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=6,1", "diamonds=2,1");
        step(state, Direction.RIGHT);
        assertEquals(1, state.diamonds().total());

        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertEquals(1, state.diamonds().banked());

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertEquals(1, state.diamonds().total(),
                "The banked diamond should still be counted");
    }

    @Test
    void diamondsCollectedAfterTheCheckpointAreLostOnDeath() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "diamonds=8,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertEquals(0, state.diamonds().total());

        // Walk on to the diamond at (8,1). The player starts at (1,1), so
        // that is seven steps.
        for (int i = 0; i < 5; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(1, state.diamonds().total());
        assertEquals(0, state.diamonds().banked());

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertEquals(0, state.diamonds().total(),
                "The diamond collected after the checkpoint should be lost");
    }

    @Test
    void theDiamondIsBackOnTheFloorAfterARespawn() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "diamonds=8,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        for (int i = 0; i < 5; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.remainingDiamonds().isEmpty());

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertTrue(state.remainingDiamonds().contains(new Pos(8, 1)),
                "The diamond should be back on the floor");
    }

    @Test
    void anOpenDoorIsClosedAgainAfterARespawn() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "keys=red:2,1", "doors=red:9,1");
        // The player starts at (1,1) and the door is at (9,1), so it takes
        // eight steps to reach it.
        for (int i = 0; i < 8; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.isDoorOpen("red"));
        assertEquals(Tile.DOOR_OPEN, state.grid().tileAt(new Pos(9, 1)));

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertFalse(state.isDoorOpen("red"),
                "The door should be shut again, because the snapshot was "
                        + "taken before the door was opened");
    }

    @Test
    void aKeyPickedUpAfterTheCheckpointIsLostOnDeath() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "keys=red:8,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertTrue(state.heldKeys().isEmpty());

        for (int i = 0; i < 5; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.heldKeys().contains("red"));

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertTrue(state.heldKeys().isEmpty(),
                "The key should be back on the floor");
        assertTrue(state.keysOnFloor().containsKey("red"));
    }

    @Test
    void aBoulderIsPutBackWhereItWas() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "boulders=6,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        assertEquals(new Pos(6, 1), state.boulders().get(0).position());

        // Push the boulder along. The player steps into the boulder's tile,
        // so the boulder always leads the player by one tile. Five steps
        // from (3,1) take it from (6,1) to (9,1).
        for (int i = 0; i < 5; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(9, 1), state.boulders().get(0).position());

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertEquals(new Pos(6, 1), state.boulders().get(0).position(),
                "The boulder should be back where the snapshot found it");
    }

    @Test
    void aSwitchTurnedOnAfterTheCheckpointIsTurnedOffAgain() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "switches=lever1:9,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        for (int i = 0; i < 6; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.isSwitchOn("lever1"));

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertFalse(state.isSwitchOn("lever1"));
    }

    @Test
    void theGridIsPutBackAsItWas() {
        StageState state = load(CORRIDOR, "player=1,1",
                "checkpoints=3,1", "keys=red:2,1", "doors=red:9,1");
        for (int i = 0; i < 8; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(Tile.DOOR_OPEN, state.grid().tileAt(new Pos(9, 1)));

        state.player().teleportTo(PIT);
        state.tick();
        state.respawn();
        assertEquals(Tile.DOOR_CLOSED, state.grid().tileAt(new Pos(9, 1)));
    }

    @Test
    void aPitFilledAfterTheCheckpointIsOpenAgain() {
        // A boulder pushed into a pit fills it. That happens after the
        // checkpoint, so the respawn puts the pit back.
        StageState state = load("""
                name=Pit

                @############
                #..........#
                #.. ... ...#
                #..........#
                ############

                player=1,1
                checkpoints=5,1
                boulders=2,2
                """);
        // Walk along the top row to the checkpoint at (5,1), so the
        // snapshot is taken before the boulder is moved.
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(5, 1), state.player().position());
        assertNotNull(state.checkpoint());

        // Go back to the boulder and push it into the pit at (3,2).
        for (int i = 0; i < 4; i++) {
            step(state, Direction.LEFT);
        }
        step(state, Direction.DOWN);
        assertEquals(new Pos(1, 2), state.player().position());

        step(state, Direction.RIGHT);
        assertEquals(Tile.PIT_FILLED, state.grid().tileAt(new Pos(3, 2)));

        // Fall into the other pit and respawn.
        state.player().teleportTo(new Pos(7, 2));
        state.tick();
        assertTrue(state.isDead());
        state.respawn();

        assertEquals(Tile.PIT, state.grid().tileAt(new Pos(3, 2)),
                "The pit should be open again");
        assertEquals(new Pos(5, 1), state.player().position(),
                "The player should be back at the checkpoint");
    }

    @Test
    void twoPlaysOfTheSameStageStartIdentically() {
        Level level = LevelLoader.load(CORRIDOR + "\nplayer=1,1\ncheckpoints=6,1\n");
        StageState first = new StageState(level.stage(0));
        StageState second = new StageState(level.stage(0));

        step(first, Direction.RIGHT);
        step(first, Direction.RIGHT);

        assertEquals(new Pos(3, 1), first.player().position());
        assertEquals(new Pos(1, 1), second.player().position(),
                "The second play should not be affected by the first");
    }

    @Test
    void aSnapshotDoesNotChangeWhenTheStateMovesOn() {
        StageState state = load(CORRIDOR, "player=1,1", "checkpoints=3,1");
        step(state, Direction.RIGHT);
        step(state, Direction.RIGHT);
        CheckpointSnapshot snapshot = state.checkpoint();

        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(3, 1), snapshot.playerPosition(),
                "The snapshot should still hold the position it was taken at");
    }

    private static StageState load(String text, String... settings) {
        StringBuilder full = new StringBuilder(text);
        for (String setting : settings) {
            full.append('\n').append(setting);
        }
        Level level = LevelLoader.load(full.toString());
        return new StageState(level.stages().get(0));
    }

    /**
     * Takes one step in a direction and waits for it to finish.
     *
     * <p>A step takes {@link GameConfig#STEP_TICKS} ticks, and the player
     * cannot start another step until the last one is done.
     *
     * <p>The events are captured before the idle ticks, because the events
     * are cleared at the start of every tick.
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
