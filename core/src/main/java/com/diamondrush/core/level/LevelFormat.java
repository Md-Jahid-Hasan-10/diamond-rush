package com.diamondrush.core.level;

import com.diamondrush.core.model.Tile;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The vocabulary of the level file format.
 *
 * <p>Everything a level file can say about the world is defined here: the
 * characters a grid can use, and the keys the settings section understands.
 *
 * <p>Keeping it in one place means the README, the loader and the tests all
 * agree on the same vocabulary. If you add a new tile type, you add it here
 * first.
 */
public final class LevelFormat {

    private LevelFormat() {
    }

    /**
     * The characters a level grid can use, and the tile each one means.
     *
     * <p>Ordered so the README can print them in a sensible order.
     */
    public static final Map<Character, Tile> TILE_LEGEND = new LinkedHashMap<>();

    static {
        TILE_LEGEND.put('#', Tile.WALL);
        TILE_LEGEND.put('.', Tile.FLOOR);
        TILE_LEGEND.put(' ', Tile.PIT);
        TILE_LEGEND.put('^', Tile.SPIKES_ALWAYS);
        TILE_LEGEND.put('%', Tile.SPIKES_TIMED);
        TILE_LEGEND.put('C', Tile.CRACKED_WALL);
        TILE_LEGEND.put('/', Tile.GATE_CLOSED);
        TILE_LEGEND.put('|', Tile.GATE_OPEN);
        TILE_LEGEND.put('D', Tile.DOOR_CLOSED);
        TILE_LEGEND.put('E', Tile.DOOR_OPEN);
        TILE_LEGEND.put('X', Tile.EXIT);
    }

    /** The settings a level file may contain. */
    public static final String KEY_NAME = "name";
    public static final String KEY_PLAYER = "player";
    public static final String KEY_DIAMONDS = "diamonds";
    public static final String KEY_BOULDERS = "boulders";
    public static final String KEY_SNAKES = "snakes";
    public static final String KEY_KEYS = "keys";
    public static final String KEY_DOORS = "doors";
    public static final String KEY_SWITCHES = "switches";
    public static final String KEY_GATES = "gates";
    public static final String KEY_CHECKPOINTS = "checkpoints";
    public static final String KEY_HAMMER = "hammer";
    public static final String KEY_BOSS = "boss";
    public static final String KEY_EXIT = "exit";
    public static final String KEY_TIMED = "timed";
    public static final String KEY_DAMAGE = "damage";
    public static final String KEY_BLOCKS = "blocks";

    /**
     * The marker that starts a comment.
     *
     * <p>Comments run to the end of the line. It is two characters rather
     * than one because {@code #} is the wall character in a grid, and a
     * single character marker would cut every wall row in half.
     */
    public static final String COMMENT = "//";

    /** The character that separates a key from its value. */
    public static final char SEPARATOR = '=';
}
