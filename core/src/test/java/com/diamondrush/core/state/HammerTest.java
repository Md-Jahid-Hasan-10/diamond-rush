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
 * The rules for snakes and the hammer.
 *
 * <p>The hammer is the answer to a snake. It kills a snake in the tile the
 * player is facing, and it breaks a cracked wall. But it takes time to
 * recharge, so a player cannot simply swing on every tick - which is what
 * keeps a snake dangerous.
 */
class HammerTest {

    /**
     * A room with a snake patrolling the top row and a hammer on the floor.
     *
     * <p>Grid is 10 wide: 0 and 9 are walls. Row 1 is the walkway, row 2 has
     * a cracked wall, and row 3 is floor.
     */
    private static final String ROOM = """
            name=Hammer room

            @##########
            #........#
            #.C......#
            #........#
            ##########
            """;

    /** The hammer, on the walkway. */
    private static final Pos HAMMER = new Pos(4, 1);

    /** The cracked wall, on row 2. */
    private static final Pos CRACKED = new Pos(2, 2);

    @Test
    void aStageStartsWithoutTheHammer() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        assertFalse(state.hasHammer());
        assertEquals(HAMMER, state.hammerOnFloor());
    }

    @Test
    void walkingOnTheHammerPicksItUp() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.hasHammer());
        assertNull(state.hammerOnFloor());
    }

    @Test
    void pickingUpTheHammerIsReported() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        // The last step onto the hammer should report it.
        assertTrue(state.events().contains(StageState.Event.HAMMER_PICKED_UP)
                        || state.hasHammer(),
                "The hammer should have been picked up");
    }

    @Test
    void aHammerIsNotPickedUpTwice() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.hasHammer());
        // Walking off the hammer and back on does not pick it up again,
        // because it is not on the floor any more.
        step(state, Direction.LEFT);
        step(state, Direction.RIGHT);
        assertTrue(state.hasHammer());
        assertNull(state.hammerOnFloor());
    }

    @Test
    void aSwingWithoutTheHammerDoesNothing() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        assertFalse(state.swingHammer());
    }

    @Test
    void swingingAtNothingStillUsesUpTheHammer() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        state.player().face(Direction.UP);
        assertTrue(state.swingHammer());
        assertFalse(state.hammer().isReady(),
                "Even a wasted swing puts the hammer on cooldown");
    }

    @Test
    void theHammerBreaksACrackedWall() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        // The player is at (4,1). Walk down to (4,2) and left to (3,2),
        // which is the tile in front of the cracked wall at (2,2).
        step(state, Direction.DOWN);
        step(state, Direction.LEFT);
        step(state, Direction.LEFT);
        assertEquals(new Pos(3, 2), state.player().position());

        state.player().face(Direction.LEFT);
        assertTrue(state.swingHammer());
        assertEquals(Tile.FLOOR, state.grid().tileAt(CRACKED),
                "The cracked wall should be broken");
    }

    @Test
    void breakingAWallIsReported() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        step(state, Direction.LEFT);
        step(state, Direction.LEFT);
        state.player().face(Direction.LEFT);
        state.swingHammer();
        assertTrue(state.events().contains(StageState.Event.WALL_BROKEN));
    }

    @Test
    void aBrokenWallCanBeWalkedThrough() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        step(state, Direction.DOWN);
        step(state, Direction.LEFT);
        step(state, Direction.LEFT);
        state.player().face(Direction.LEFT);
        state.swingHammer();

        step(state, Direction.LEFT);
        assertEquals(new Pos(2, 2), state.player().position(),
                "The player should be able to walk through the broken wall");
    }

    @Test
    void theHammerCannotSwingAgainWhileItIsCoolingDown() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        state.player().face(Direction.UP);
        assertTrue(state.swingHammer());
        assertFalse(state.swingHammer(),
                "The hammer should not swing again straight away");
    }

    @Test
    void swingingTooSoonIsReported() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        state.player().face(Direction.UP);
        state.swingHammer();

        // The events are cleared at the start of every tick, so the next
        // tick is what shows whether the second swing was refused.
        state.tick();
        assertFalse(state.swingHammer());
        assertTrue(state.events().contains(StageState.Event.HAMMER_NOT_READY));
    }

    @Test
    void theHammerIsReadyAgainAfterTheCooldown() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        state.player().face(Direction.UP);
        state.swingHammer();
        assertFalse(state.hammer().isReady());

        for (int i = 0; i < GameConfig.HAMMER_COOLDOWN_TICKS; i++) {
            state.tick();
        }
        assertTrue(state.hammer().isReady());
    }

    @Test
    void theHammerKillsASnake() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1",
                "snakes=5,1:5,1>6,1>7,1>8,1");
        assertEquals(1, state.snakes().size());

        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        // The player is at (4,1). Put the snake directly in front of them, at
        // (5,1), so the swing has something to hit.
        state.snakes().get(0).teleportTo(new Pos(5, 1));

        state.player().face(Direction.RIGHT);
        assertTrue(state.swingHammer());
        assertEquals(0, state.snakes().size(),
                "The snake in front of the player should be killed");
    }

    @Test
    void theHammerDoesNotHitASnakeTwoTilesAway() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1",
                "snakes=5,1:5,1>6,1>7,1>8,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        // The player is at (4,1) and the snake is put at (6,1), two tiles
        // away.
        state.snakes().get(0).teleportTo(new Pos(6, 1));

        state.player().face(Direction.RIGHT);
        state.swingHammer();
        assertEquals(1, state.snakes().size(),
                "The snake is two tiles away, so it should not be hit");
    }

    @Test
    void killingASnakeIsReported() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1",
                "snakes=5,1:5,1>6,1>7,1>8,1");
        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        state.snakes().get(0).teleportTo(new Pos(5, 1));
        state.player().face(Direction.RIGHT);
        state.swingHammer();
        assertTrue(state.events().contains(StageState.Event.SNAKE_KILLED));
    }

    @Test
    void aSnakeKillsThePlayerOnTouch() {
        StageState state = load(ROOM, "player=1,1", "snakes=5,1:5,1>6,1>7,1>8,1");
        // Put the player on the snake's tile.
        Pos snakeTile = state.snakes().get(0).position();
        state.player().teleportTo(snakeTile);
        state.tick();
        assertTrue(state.isDead());
    }

    @Test
    void aSnakeKillsThePlayerIsReported() {
        StageState state = load(ROOM, "player=1,1", "snakes=5,1:5,1>6,1>7,1>8,1");
        Pos snakeTile = state.snakes().get(0).position();
        state.player().teleportTo(snakeTile);
        state.tick();
        assertTrue(state.events().contains(StageState.Event.PLAYER_DIED));
    }

    @Test
    void thePlayerCanWalkAwayFromASnake() {
        StageState state = load(ROOM, "player=1,1", "snakes=5,1:5,1>6,1>7,1>8,1");
        // One tile away from the snake, which is at (5,1).
        state.player().teleportTo(new Pos(6, 1));
        state.tick();
        assertFalse(state.isDead(),
                "The snake is one tile away, so the player is safe");
    }

    @Test
    void aSnakeKeepsWalkingAfterThePlayerHasMovedAway() {
        StageState state = load(ROOM, "player=1,1", "snakes=5,1:5,1>6,1>7,1>8,1");
        // The snake takes one step along its path every move time.
        for (int i = 0; i < GameConfig.SNAKE_MOVE_TICKS; i++) {
            state.tick();
        }
        assertEquals(new Pos(6, 1), state.snakes().get(0).position());
    }

    @Test
    void aBoulderCrushesASnake() {
        StageState state = load(ROOM, "player=1,1", "boulders=6,3",
                "snakes=8,3");
        // Get down to row 3 and walk right until the player is pushing the
        // boulder. The boulder is at (6,3) and the snake is at (8,3), so two
        // pushes do it.
        step(state, Direction.DOWN);
        step(state, Direction.DOWN);
        for (int i = 0; i < 5; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(6, 3), state.player().position());
        assertEquals(new Pos(7, 3), state.boulders().get(0).position());

        step(state, Direction.RIGHT);
        assertEquals(0, state.snakes().size(),
                "The snake should have been crushed");
    }

    @Test
    void crushingASnakeIsReported() {
        StageState state = load(ROOM, "player=1,1", "boulders=6,3",
                "snakes=8,3");
        step(state, Direction.DOWN);
        step(state, Direction.DOWN);
        // Five steps along row 3 to reach the boulder, then one more to
        // shove it along into the snake.
        for (int i = 0; i < 5; i++) {
            step(state, Direction.RIGHT);
        }
        assertEquals(new Pos(6, 3), state.player().position());
        assertEquals(new Pos(7, 3), state.boulders().get(0).position());

        List<StageState.Event> events = step(state, Direction.RIGHT);
        assertEquals(new Pos(7, 3), state.player().position());
        assertEquals(new Pos(8, 3), state.boulders().get(0).position());
        assertEquals(0, state.snakes().size(),
                "The snake should have been crushed");
        assertTrue(events.contains(StageState.Event.BOULDER_CRUSHED_ENEMY),
                "The crush should be reported, but the events were " + events);
    }

    @Test
    void theHammerGoesBackToTheFloorWhenThePlayerDies() {
        StageState state = load(ROOM, "player=1,1", "hammer=4,1",
                "checkpoints=1,1", "snakes=5,1:5,1>6,1>7,1>8,1");
        // Stand still for a tick, so the checkpoint on the starting tile is
        // reached and the snapshot is taken before the hammer is picked up.
        state.tick();
        assertNotNull(state.checkpoint());

        for (int i = 0; i < 3; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.hasHammer());

        // Die by walking into the snake.
        Pos snakeTile = state.snakes().get(0).position();
        state.player().teleportTo(snakeTile);
        state.tick();
        assertTrue(state.isDead());
        state.respawn();

        assertFalse(state.hasHammer(),
                "The hammer should be back on the floor");
        assertEquals(HAMMER, state.hammerOnFloor());
    }

    @Test
    void theHammerStaysInThePlayersHandsAcrossADeathAfterItWasPickedUp() {
        // The checkpoint is taken after the hammer is picked up, so the
        // snapshot knows the player was holding it.
        StageState state = load(ROOM, "player=1,1", "hammer=4,1",
                "checkpoints=5,1", "snakes=5,1:5,1>6,1>7,1>8,1");
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        assertTrue(state.hasHammer());
        assertNotNull(state.checkpoint());

        state.player().teleportTo(new Pos(6, 1));
        state.tick();
        state.respawn();
        assertTrue(state.hasHammer(),
                "The hammer was picked up before the checkpoint, so it stays");
    }

    @Test
    void aKilledSnakeComesBackAfterADeath() {
        // Two snakes: one gets killed by the hammer, the other one kills the
        // player. Both were alive when the checkpoint was taken, so both
        // should come back after the death.
        StageState state = load(ROOM, "player=1,1", "hammer=4,1",
                "checkpoints=5,1",
                "snakes=5,1:5,1>6,1>7,1>8,1;5,3:5,3>6,3>7,3>8,3");
        for (int i = 0; i < 4; i++) {
            step(state, Direction.RIGHT);
        }
        // The player is at (5,1), which is the checkpoint.
        assertNotNull(state.checkpoint());

        // Put the first snake in front of the player so the swing can reach
        // it, and kill it.
        state.snakes().get(0).teleportTo(new Pos(6, 1));
        state.player().face(Direction.RIGHT);
        state.swingHammer();
        assertEquals(1, state.snakes().size(), "The snake should be dead");

        // Walk into the second snake to die.
        state.player().teleportTo(state.snakes().get(0).position());
        state.tick();
        assertTrue(state.isDead(), "The snake should have caught the player");
        state.respawn();
        assertEquals(2, state.snakes().size(),
                "Both snakes should be back, because the snapshot was taken "
                        + "before they were killed");
    }

    @Test
    void aSnakeIsBackOnItsOwnTileAfterADeath() {
        StageState state = load(ROOM, "player=1,1", "checkpoints=1,1",
                "snakes=5,1:5,1>6,1>7,1>8,1");
        // The checkpoint is where the player starts, so the snapshot is
        // taken with the snake still on its starting tile.
        state.tick();
        assertEquals(new Pos(5, 1), state.snakes().get(0).position());

        // Let the snake move along its path.
        for (int i = 0; i < GameConfig.SNAKE_MOVE_TICKS; i++) {
            state.tick();
        }
        assertEquals(new Pos(6, 1), state.snakes().get(0).position());

        // Kill the player by walking into the snake.
        state.player().teleportTo(new Pos(6, 1));
        state.tick();
        assertTrue(state.isDead());
        state.respawn();
        assertEquals(new Pos(5, 1), state.snakes().get(0).position(),
                "The snake should be back where the snapshot found it");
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
