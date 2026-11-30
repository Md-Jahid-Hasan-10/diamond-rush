package com.diamondrush.core;

import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Tile;

import java.util.List;
import java.util.Map;

/**
 * Handy grids for the tests.
 *
 * <p>Putting these in one place means a change to the tile legend only has to
 * be made once, and the tests stay short enough to read at a glance.
 */
public final class TestGrids {

    private TestGrids() {
    }

    /** The characters a test grid can use, and what they mean. */
    public static final Map<Character, Tile> LEGEND = Map.of(
            '#', Tile.WALL,
            '.', Tile.FLOOR,
            ' ', Tile.PIT,
            '^', Tile.SPIKES_ALWAYS,
            '%', Tile.SPIKES_TIMED,
            'C', Tile.CRACKED_WALL,
            '/', Tile.GATE_CLOSED,
            '|', Tile.GATE_OPEN,
            'D', Tile.DOOR_CLOSED,
            'E', Tile.DOOR_OPEN);

    /** Builds a grid from rows of characters. */
    public static Grid of(String... rows) {
        return new Grid(List.of(rows), LEGEND);
    }

    /** A 5x5 room with a wall border and floor inside. */
    public static Grid room() {
        return of(
                "#####",
                "#...#",
                "#...#",
                "#...#",
                "#####");
    }

    /** A 7x5 room with a pit in the middle of the floor. */
    public static Grid roomWithPit() {
        return of(
                "#######",
                "#.....#",
                "#.. ..#",
                "#.....#",
                "#######");
    }
}
