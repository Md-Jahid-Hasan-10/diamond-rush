package com.diamondrush.core.state;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.SpikeTrap;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the spike rules.
 *
 * <p>There are two kinds of spike. An always-on spike is dead every time the
 * player stands on it. A timed spike is dead only while it is out, and it
 * warns the player first.
 */
class SpikeRulesTest {

    /**
     * A room with an always-on spike and a timed spike in it.
     *
     * <pre>
     * #########
     * #..^....#      the always-on spike is at (3,1)
     * #...%...#      the timed spike is at (4,2)
     * #########
     * </pre>
     *
     * <p>The two spikes are on different rows, so the player can reach the
     * timed one without walking over the other.
     */
    private static final String ROOM = """
            name=Spike room

            @#########
            #..^....#
            #...%...#
            #########

            player=1,1
            checkpoints=1,2
            """;

    /** Where the always-on spike is. */
    private static final Pos ALWAYS = new Pos(3, 1);

    /** Where the timed spike is. */
    private static final Pos TIMED = new Pos(4, 2);

    private static Stage stage() {
        Level level = LevelLoader.load(ROOM);
        return level.stage(0);
    }

    /** Moves the player to a tile without any step in progress. */
    private static void place(StageState state, Pos pos) {
        state.player().teleportTo(pos);
    }

    @Test
    void theLevelLoaderReadsBothKindsOfSpike() {
        Stage stage = stage();

        assertEquals(Tile.SPIKES_ALWAYS, stage.grid().tileAt(ALWAYS));
        assertEquals(Tile.SPIKES_TIMED, stage.grid().tileAt(TIMED));
    }

    @Test
    void anAlwaysOnSpikeIsWalkableButAlwaysDeadly() {
        assertTrue(Tile.SPIKES_ALWAYS.isWalkable(),
                "The player steps onto an always-on spike, and that is what kills them");
        assertTrue(Tile.SPIKES_ALWAYS.isAlwaysDeadly());
    }

    @Test
    void aTimedSpikeIsWalkableButNotAlwaysDeadly() {
        assertTrue(Tile.SPIKES_TIMED.isWalkable(),
                "A timed spike is walkable while it is down");
        assertFalse(Tile.SPIKES_TIMED.isAlwaysDeadly(),
                "A timed spike is only deadly while it is out");
    }

    @Test
    void aTimedSpikeGetsItsOwnTrap() {
        StageState state = new StageState(stage());

        assertEquals(1, state.spikeTraps().size(),
                "There is one timed spike tile, so there should be one trap");
        assertEquals(TIMED, state.spikeTraps().get(0).position());
        assertNotNull(state.spikeTrapAt(TIMED));
    }

    @Test
    void anAlwaysOnSpikeKillsThePlayer() {
        StageState state = new StageState(stage());
        place(state, ALWAYS);

        state.tick();

        assertTrue(state.isDead(), "The always-on spike should have killed the player");
    }

    @Test
    void aTimedSpikeIsSafeWhileItIsDown() {
        StageState state = new StageState(stage());
        place(state, TIMED);

        // The spike starts down, and stays down for a good while.
        for (int i = 0; i < GameConfig.SPIKE_WARNING_TICKS; i++) {
            state.tick();
        }

        assertFalse(state.isDead(),
                "The player should be safe while the spike is down");
    }

    @Test
    void aTimedSpikeKillsThePlayerWhileItIsOut() {
        StageState state = new StageState(stage());
        place(state, TIMED);

        // Wait for the spike to come out.
        while (!state.spikeTrapAt(TIMED).isOut()) {
            state.tick();
        }
        state.tick();

        assertTrue(state.isDead(),
                "The player should have been killed by the spike");
    }

    @Test
    void theWarningIsNotDeadly() {
        StageState state = new StageState(stage());
        place(state, TIMED);

        // Wait for the warning to start.
        while (!state.spikeTrapAt(TIMED).isWarning()) {
            state.tick();
        }
        // Stay on the spike for the whole warning. The player should survive
        // every tick of it, because the spikes have not come out yet.
        for (int i = 0; i < GameConfig.SPIKE_WARNING_TICKS - 1; i++) {
            state.tick();
            assertFalse(state.isDead(),
                    "The player should survive the warning, but died on tick "
                            + i + " of the warning");
        }
    }

    @Test
    void theWarningLetsThePlayerWalkAwayInTime() {
        StageState state = new StageState(stage());
        place(state, TIMED);

        // Wait for the warning.
        while (!state.spikeTrapAt(TIMED).isWarning()) {
            state.tick();
        }
        // Step off the spike during the warning.
        state.tick(Direction.LEFT);
        for (int i = 0; i < GameConfig.SPIKE_WARNING_TICKS + 5; i++) {
            state.tick();
        }

        assertFalse(state.isDead(),
                "The player should have got off the spike in time");
        assertEquals(new Pos(3, 2), state.player().position());
    }

    @Test
    void aTimedSpikeCanBeWalkedOverWhenItIsDown() {
        StageState state = new StageState(stage());
        place(state, new Pos(3, 2));

        // Step onto the timed spike at (4,2).
        state.tick(Direction.RIGHT);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }

        assertEquals(TIMED, state.player().position(),
                "The player should have stepped onto the spike");
        assertFalse(state.isDead(),
                "The spike was down, so the player should be alive");
    }

    @Test
    void aSpikeIsRestoredToItsPhaseAfterADeath() {
        StageState state = new StageState(stage());

        // Walk onto the checkpoint at (1,2), so the stage takes a snapshot.
        place(state, new Pos(1, 1));
        state.tick(Direction.DOWN);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }
        assertEquals(new Pos(1, 2), state.player().position());
        assertNotNull(state.checkpoint(), "The checkpoint should have been reached");

        // Now let the stage run until the spike is part way through its
        // warning. The snapshot was taken before that, so the spike in the
        // snapshot is still down.
        while (!state.spikeTrapAt(TIMED).isWarning()) {
            state.tick();
        }
        SpikeTrap.Phase snapshotPhase = state.checkpoint().spikePhases().get(0);
        assertEquals(SpikeTrap.Phase.DOWN, snapshotPhase,
                "The snapshot was taken while the spike was still down");

        // Let the spike run on a little, so it is well into its warning,
        // then die and respawn.
        for (int i = 0; i < 5; i++) {
            state.tick();
        }
        assertEquals(SpikeTrap.Phase.WARNING, state.spikeTrapAt(TIMED).phase(),
                "The spike should be warning by now");

        state.die();
        state.respawn();

        SpikeTrap trap = state.spikeTrapAt(TIMED);
        assertEquals(SpikeTrap.Phase.DOWN, trap.phase(),
                "The spike should be back in the phase the snapshot took it in");
        assertEquals(state.checkpoint().spikeTicksRemaining().get(0),
                trap.ticksRemaining(),
                "The spike should be back at the same point in its phase");
    }

    @Test
    void aCheckpointRemembersWhereTheSpikeWas() {
        StageState state = new StageState(stage());

        // Walk onto the checkpoint at (1,2), so the stage takes a snapshot.
        place(state, new Pos(1, 1));
        state.tick(Direction.DOWN);
        for (int i = 0; i < GameConfig.STEP_TICKS; i++) {
            state.tick();
        }

        CheckpointSnapshot snapshot = state.checkpoint();
        assertNotNull(snapshot);
        assertEquals(1, snapshot.spikePositions().size());
        assertEquals(TIMED, snapshot.spikePositions().get(0));
        assertEquals(state.spikeTrapAt(TIMED).phase(),
                snapshot.spikePhases().get(0));
    }
}
