package com.diamondrush.core.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the grid and the tile rules. */
class GridTest {

    private static Grid gridOf(String... rows) {
        Map<Character, Tile> legend = Map.of(
                '#', Tile.WALL,
                '.', Tile.FLOOR,
                ' ', Tile.PIT);
        return new Grid(List.of(rows), legend);
    }

    @Test
    void knowsItsSize() {
        Grid grid = gridOf("###", "#.#", "###");

        assertEquals(3, grid.width());
        assertEquals(3, grid.height());
    }

    @Test
    void readsTilesFromTheRows() {
        Grid grid = gridOf("###", "#.#", "###");

        assertEquals(Tile.WALL, grid.tileAt(new Pos(0, 0)));
        assertEquals(Tile.FLOOR, grid.tileAt(new Pos(1, 1)));
        assertEquals(Tile.WALL, grid.tileAt(new Pos(2, 2)));
    }

    @Test
    void positionsOutsideTheGridAreNotWalkable() {
        Grid grid = gridOf("###", "#.#", "###");

        assertFalse(grid.isWalkable(new Pos(-1, 1)));
        assertFalse(grid.isWalkable(new Pos(3, 1)));
        assertFalse(grid.isWalkable(new Pos(1, -1)));
        assertFalse(grid.isWalkable(new Pos(1, 3)));
    }

    @Test
    void wallsAreNotWalkableButFloorIs() {
        Grid grid = gridOf("###", "#.#", "###");

        assertFalse(grid.isWalkable(new Pos(0, 0)));
        assertTrue(grid.isWalkable(new Pos(1, 1)));
    }

    @Test
    void aPitIsNotWalkableBecauseItIsDeadly() {
        // A pit must never be walkable, even though it is a hole in the floor.
        Grid withPit = new Grid(List.of("#####", "#...#", "#####"),
                Map.of('#', Tile.WALL, '.', Tile.PIT));

        assertFalse(withPit.isWalkable(new Pos(2, 1)));
        assertTrue(withPit.tileAt(new Pos(2, 1)).isAlwaysDeadly());
    }

    @Test
    void setTileChangesWhatIsThere() {
        Grid grid = gridOf("###", "#.#", "###");

        grid.setTile(new Pos(1, 1), Tile.WALL);

        assertEquals(Tile.WALL, grid.tileAt(new Pos(1, 1)));
        assertFalse(grid.isWalkable(new Pos(1, 1)));
    }

    @Test
    void readingOutsideTheGridThrows() {
        Grid grid = gridOf("###", "#.#", "###");

        assertThrows(IllegalArgumentException.class, () -> grid.tileAt(new Pos(9, 9)));
    }

    @Test
    void copyIsIndependentOfTheOriginal() {
        Grid grid = gridOf("###", "#.#", "###");
        Grid copy = grid.copy();

        copy.setTile(new Pos(1, 1), Tile.WALL);

        assertEquals(Tile.FLOOR, grid.tileAt(new Pos(1, 1)));
        assertEquals(Tile.WALL, copy.tileAt(new Pos(1, 1)));
    }

    @Test
    void rowsOfDifferentLengthsAreRejected() {
        Map<Character, Tile> legend = Map.of('#', Tile.WALL);

        assertThrows(IllegalArgumentException.class,
                () -> new Grid(List.of("###", "##"), legend));
    }

    @Test
    void unknownCharactersAreRejected() {
        Map<Character, Tile> legend = Map.of('#', Tile.WALL);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new Grid(List.of("###", "#?#", "###"), legend));
        assertTrue(error.getMessage().contains("?"),
                "The error should name the bad character");
    }

    @Test
    void zeroSizedGridsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Grid(0, 5, Tile.WALL));
        assertThrows(IllegalArgumentException.class, () -> new Grid(5, 0, Tile.WALL));
    }

    @Test
    void tileKnowsIfABoulderCanBePushedIntoIt() {
        assertTrue(Tile.FLOOR.acceptsBoulder());
        assertTrue(Tile.PIT.acceptsBoulder());
        assertFalse(Tile.WALL.acceptsBoulder());
    }

    @Test
    void tileKnowsIfItIsAlwaysDeadly() {
        assertTrue(Tile.PIT.isAlwaysDeadly());
        assertTrue(Tile.SPIKES_ALWAYS.isAlwaysDeadly());
        // A timed spike is only deadly while it is out.
        assertFalse(Tile.SPIKES_TIMED.isAlwaysDeadly());
        assertFalse(Tile.FLOOR.isAlwaysDeadly());
    }

    @Test
    void bothKindsOfSpikeAreWalkable() {
        // The player steps onto a spike, and that is what kills them. A
        // timed spike is walked onto while it is down, which is safe.
        assertTrue(Tile.SPIKES_ALWAYS.isWalkable());
        assertTrue(Tile.SPIKES_TIMED.isWalkable());
    }

    @Test
    void onlyATimedSpikeIsATimedSpike() {
        assertTrue(Tile.SPIKES_TIMED.isTimedSpike());
        assertFalse(Tile.SPIKES_ALWAYS.isTimedSpike());
        assertFalse(Tile.FLOOR.isTimedSpike());
    }
}
