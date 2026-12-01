package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a level from plain text.
 *
 * <p>The format is designed to be edited by hand in a text editor. It has
 * two parts: the grid of tiles, and a list of {@code key=value} settings.
 *
 * <pre>
 * # Ashen Gate
 * name=Ashen Gate
 *
 * @@@@@@@@@@@@@@@@@@@@&ensp;
 * @..........@.........&ensp;
 * @..........@.........&ensp;
 * @@@@@@@@@@@@@@@@@@@@&ensp;
 *
 * player=1,1
 * diamonds=3,1;5,1
 * keys=red:8,2
 * doors=red:15,2
 * </pre>
 *
 * <p>The grid is one line per row, one character per tile. A leading
 * {@code @} marks the start of the grid, so a level can have as many stages
 * as it likes. Each stage gets its own block of settings, and the settings
 * belong to the stage whose grid they follow.
 *
 * <p>Positions are {@code x,y} and always count from the top left of the
 * grid, which is the same way the grid is written.
 */
public final class LevelLoader {

    /** The character that marks the start of a grid. */
    private static final char GRID_MARKER = '@';

    private LevelLoader() {
    }

    /**
     * Loads a level from a string.
     *
     * <p>The settings may come before or after the grid. The stage is built
     * when the next grid starts, or at the end of the file, whichever comes
     * first. That way the settings are always known before the stage is
     * created, whatever order the author wrote them in.
     *
     * @throws LevelFormatException if the text is not a valid level
     */
    public static Level load(String text) {
        List<String> lines = splitIntoLines(text);

        String levelName = "Unnamed";
        List<Stage> stages = new ArrayList<>();

        // The settings we have read but not yet attached to a stage.
        Map<String, String> pending = new LinkedHashMap<>();
        List<String> gridRows = new ArrayList<>();

        for (String rawLine : lines) {
            // A grid row keeps its spaces, because a space is a pit. Only
            // the settings lines get trimmed, so this happens per branch
            // rather than here.
            String line = stripComment(rawLine);

            if (line.trim().isEmpty()) {
                continue;
            }

            if (line.charAt(0) == GRID_MARKER) {
                // The marker goes on the first row of a grid. Seeing it again
                // means a new stage begins, so the one we have been reading
                // is finished and we can build it.
                if (!gridRows.isEmpty()) {
                    stages.add(buildStage(levelName, stages.size(), gridRows, pending));
                    pending = new LinkedHashMap<>();
                    gridRows = new ArrayList<>();
                }
                // Only the end of the row is trimmed. The start of a grid row
                // can be a pit, and a pit is a space.
                String afterMarker = stripTrailing(line.substring(1));
                if (!afterMarker.isEmpty()) {
                    gridRows.add(afterMarker);
                }
                continue;
            }

            if (isGridRow(line)) {
                gridRows.add(stripTrailing(line));
                continue;
            }

            String setting = line.trim();
            int separator = setting.indexOf(LevelFormat.SEPARATOR);
            if (separator < 0) {
                throw new LevelFormatException(
                        "Expected a key=value line but found: '" + setting + "'");
            }
            String key = setting.substring(0, separator).trim().toLowerCase();
            String value = setting.substring(separator + 1).trim();

            if (key.equals(LevelFormat.KEY_NAME)) {
                levelName = value;
                continue;
            }
            pending.put(key, value);
        }

        // The last stage has no following grid marker to close it.
        if (!gridRows.isEmpty()) {
            stages.add(buildStage(levelName, stages.size(), gridRows, pending));
        }

        if (stages.isEmpty()) {
            throw new LevelFormatException("The level contains no stages");
        }

        Level level = new Level(levelName);
        for (Stage stage : stages) {
            level.addStage(stage);
        }
        return level;
    }

    /** Builds one stage from its grid rows and settings. */
    private static Stage buildStage(String levelName, int index,
                                    List<String> rows, Map<String, String> settings) {
        Grid grid = buildGrid(levelName, index, rows);

        Pos playerStart = readSinglePosition(settings, LevelFormat.KEY_PLAYER, grid, "the player start");
        if (playerStart == null) {
            throw new LevelFormatException(
                    "Stage " + (index + 1) + " of '" + levelName + "' has no player start");
        }

        Stage stage = new Stage(levelName + " " + (index + 1), grid, playerStart);

        for (Pos pos : readPositionList(settings, LevelFormat.KEY_DIAMONDS)) {
            stage.addDiamond(pos);
        }
        for (Pos pos : readPositionList(settings, LevelFormat.KEY_BOULDERS)) {
            stage.addBoulder(pos);
        }
        for (Pos pos : readPositionList(settings, LevelFormat.KEY_CHECKPOINTS)) {
            stage.addCheckpoint(pos);
        }

        readColoured(settings, LevelFormat.KEY_KEYS, stage::addKey);
        readColoured(settings, LevelFormat.KEY_DOORS, stage::addDoor);
        readColoured(settings, LevelFormat.KEY_SWITCHES, stage::addSwitch);
        readColoured(settings, LevelFormat.KEY_GATES, stage::addGate);

        // The doors and gates in the settings are the ones that count, so
        // the grid is brought into line with them. The settings say where
        // the door is; the grid says what it is made of. Two places to
        // write the same thing is two chances to disagree, so the settings
        // win and the grid is corrected.
        for (Pos pos : stage.doors().values()) {
            grid.setTile(pos, Tile.DOOR_CLOSED);
        }
        for (Pos pos : stage.gates().values()) {
            grid.setTile(pos, Tile.GATE_CLOSED);
        }

        stage.setHammer(readSinglePosition(settings, LevelFormat.KEY_HAMMER, grid, "the hammer"));
        readBoss(stage, settings, grid);

        // The exit can be written two ways: as an X in the grid, or as an
        // "exit=" setting. The setting wins, because it is the more explicit
        // of the two. If neither is there, the stage has no exit and is
        // finished by collecting every diamond instead.
        Pos exit = readSinglePosition(settings, LevelFormat.KEY_EXIT, grid, "the exit");
        if (exit == null) {
            exit = findExit(grid);
        }
        stage.setExit(exit);

        for (SnakeSpec spec : readSnakes(settings, grid)) {
            stage.addSnake(spec);
        }

        return stage;
    }

    /**
     * Builds the grid, turning any complaint into a level format error.
     *
     * <p>The grid itself knows nothing about level files, so it throws a
     * plain argument error. The person reading the message is editing a
     * level file, so we add which stage the problem is in.
     */
    private static Grid buildGrid(String levelName, int index, List<String> rows) {
        try {
            return new Grid(rows, LevelFormat.TILE_LEGEND);
        } catch (IllegalArgumentException e) {
            throw new LevelFormatException(
                    "Stage " + (index + 1) + " of '" + levelName + "': " + e.getMessage());
        }
    }

    /**
     * Finds the exit tile in a grid.
     *
     * <p>The exit is drawn into the grid as an {@code X}, so the level author
     * can see it while they are drawing the room.
     *
     * @return the position of the exit, or null if the grid has no exit
     */
    private static Pos findExit(Grid grid) {
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Pos pos = new Pos(x, y);
                if (grid.tileAt(pos) == Tile.EXIT) {
                    return pos;
                }
            }
        }
        return null;
    }

    /**
     * Reads the boss and the route it walks.
     *
     * <p>The boss is written as {@code boss=x,y}. Its route is written as
     * {@code bossroute=x,y>x,y>x,y}, with the waypoints separated by
     * {@code >} and the entries separated by {@code ;}.
     *
     * <p>The route does not have to include the starting tile. If it does
     * not, the start is put at the front, because the boss has to begin
     * somewhere and the route is walked from the beginning.
     *
     * <p>A stage with a route but no {@code boss=} is an error, because
     * there would be nowhere for the route to start.
     */
    private static void readBoss(Stage stage, Map<String, String> settings, Grid grid) {
        Pos start = readSinglePosition(settings, LevelFormat.KEY_BOSS, grid, "the boss");
        List<Pos> route = readBossRoute(settings, grid);
        int health = readInt(settings, LevelFormat.KEY_BOSS_HEALTH, GameConfig.BOSS_HEALTH);

        if (start == null) {
            if (route.isEmpty()) {
                // No boss and no route. The stage simply has no boss.
                return;
            }
            throw new LevelFormatException(
                    "The boss route needs a 'boss=' line saying where the boss starts");
        }

        if (route.isEmpty()) {
            // A boss with no route just sits where it was put.
            stage.setBossSpec(new BossSpec(start, List.of(start), health));
            return;
        }

        // The start goes at the front of the route, unless the author has
        // already put it there themselves.
        if (!route.get(0).equals(start)) {
            route.add(0, start);
        }
        stage.setBossSpec(new BossSpec(start, route, health));
    }

    /**
     * Reads a plain number from a setting.
     *
     * <p>Used for the settings that tune a fight rather than place something
     * in the world, like how many hits the boss takes.
     *
     * @param fallback what to use when the setting is not there
     * @return the number in the setting, or the fallback
     */
    private static int readInt(Map<String, String> settings, String key, int fallback) {
        String value = settings.get(key);
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new LevelFormatException(
                    "Expected " + key + " to be a number but found: '" + value + "'");
        }
    }

    /**
     * Reads the boss's route.
     *
     * <p>The route is written as {@code x,y>x,y>x,y}: the waypoints are
     * separated by {@code >}, unlike everything else in the format, which
     * uses {@code ;}. The {@code >} is the same separator the snake paths
     * use, and it is the one that reads as "then goes to".
     */
    private static List<Pos> readBossRoute(Map<String, String> settings, Grid grid) {
        List<Pos> route = new ArrayList<>();
        String value = settings.get(LevelFormat.KEY_BOSS_ROUTE);
        if (value == null || value.isEmpty()) {
            return route;
        }
        for (String part : value.split(">")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                route.add(parsePosition(trimmed, LevelFormat.KEY_BOSS_ROUTE));
            }
        }
        return route;
    }

    /**
     * Reads a list of positions, separated by semicolons.
     *
     * @return the positions, or an empty list if the key is missing
     */
    private static List<Pos> readPositionList(Map<String, String> settings, String key) {
        List<Pos> positions = new ArrayList<>();
        String value = settings.get(key);
        if (value == null || value.isEmpty()) {
            return positions;
        }
        for (String part : value.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                positions.add(parsePosition(trimmed, key));
            }
        }
        return positions;
    }

    /**
     * Reads a single position, checking that it is on the grid.
     *
     * @return the position, or null if the key is missing
     */
    private static Pos readSinglePosition(Map<String, String> settings, String key,
                                          Grid grid, String what) {
        String value = settings.get(key);
        if (value == null || value.isEmpty()) {
            return null;
        }
        Pos pos = parsePosition(value.trim(), key);
        if (!grid.contains(pos)) {
            throw new LevelFormatException(
                    "The position for " + what + " (" + pos + ") is outside the grid");
        }
        return pos;
    }

    /**
     * Reads positions that have a name in front of them, like
     * {@code red:4,2}. The name is a colour for keys and doors, and an id
     * for switches and gates.
     */
    private static void readColoured(Map<String, String> settings, String key,
                                     java.util.function.BiConsumer<String, Pos> sink) {
        String value = settings.get(key);
        if (value == null || value.isEmpty()) {
            return;
        }
        for (String part : value.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int colon = trimmed.indexOf(':');
            if (colon < 0) {
                throw new LevelFormatException(
                        "Expected " + key + " entries to look like 'name:x,y' but found: '"
                                + trimmed + "'");
            }
            String name = trimmed.substring(0, colon).trim();
            Pos pos = parsePosition(trimmed.substring(colon + 1).trim(), key);
            sink.accept(name, pos);
        }
    }

    /**
     * Reads the snakes.
     *
     * <p>Each snake is written as {@code x,y} for its start, optionally
     * followed by {@code :} and a patrol path made of {@code >} separated
     * tiles. A path that returns to its starting tile loops.
     */
    private static List<SnakeSpec> readSnakes(Map<String, String> settings, Grid grid) {
        List<SnakeSpec> snakes = new ArrayList<>();
        String value = settings.get(LevelFormat.KEY_SNAKES);
        if (value == null || value.isEmpty()) {
            return snakes;
        }
        for (String part : value.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int colon = trimmed.indexOf(':');
            if (colon < 0) {
                // A snake with no path just sits where it was put, but it
                // still needs a path of at least one tile.
                Pos start = parsePosition(trimmed, LevelFormat.KEY_SNAKES);
                snakes.add(new SnakeSpec(start, List.of(start), false));
                continue;
            }
            Pos start = parsePosition(trimmed.substring(0, colon).trim(),
                    LevelFormat.KEY_SNAKES);
            List<Pos> path = new ArrayList<>();
            for (String step : trimmed.substring(colon + 1).split(">")) {
                String trimmedStep = step.trim();
                if (!trimmedStep.isEmpty()) {
                    path.add(parsePosition(trimmedStep, LevelFormat.KEY_SNAKES));
                }
            }
            // A snake with no path just sits where it was put.
            if (path.isEmpty()) {
                path.add(start);
            }
            boolean loops = path.get(path.size() - 1).equals(start) && path.size() > 1;
            if (loops) {
                // The closing tile is the start again, so we do not need it
                // twice.
                path.remove(path.size() - 1);
            }
            snakes.add(new SnakeSpec(start, path, loops));
        }
        return snakes;
    }

    /** Parses a position written as {@code x,y}. */
    private static Pos parsePosition(String text, String key) {
        int comma = text.indexOf(',');
        if (comma < 0) {
            throw new LevelFormatException(
                    "Expected a position like 'x,y' for " + key + " but found: '" + text + "'");
        }
        try {
            int x = Integer.parseInt(text.substring(0, comma).trim());
            int y = Integer.parseInt(text.substring(comma + 1).trim());
            return new Pos(x, y);
        } catch (NumberFormatException e) {
            throw new LevelFormatException(
                    "Expected a position like 'x,y' for " + key + " but found: '" + text + "'");
        }
    }

    /** Splits the text into lines, handling both kinds of line ending. */
    private static List<String> splitIntoLines(String text) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\r\n|\n|\r", -1)) {
            lines.add(line);
        }
        return lines;
    }

    /**
     * True if a line looks like a row of tiles rather than a setting.
     *
     * <p>Settings always have an equals sign, so a line without one is a
     * grid row. We do not check that every character is a known tile here,
     * because a bad character should be reported by the grid itself, which
     * can say which stage and which tile it was.
     */
    private static boolean isGridRow(String line) {
        return line.indexOf(LevelFormat.SEPARATOR) < 0;
    }

    /**
     * Removes the whitespace at the end of a grid row.
     *
     * <p>Trailing spaces are the one thing we can safely strip, because a
     * well-formed grid ends with a wall and never with a pit. Leading spaces
     * are kept, because a pit at the start of a row is a real pit.
     */
    private static String stripTrailing(String line) {
        int end = line.length();
        while (end > 0 && line.charAt(end - 1) == ' ') {
            end--;
        }
        return line.substring(0, end);
    }

    /**
     * Removes a comment from a line.
     *
     * <p>Comments run to the end of the line. There are no escape sequences,
     * because a level file never needs one.
     */
    private static String stripComment(String line) {
        int comment = line.indexOf(LevelFormat.COMMENT);
        if (comment < 0) {
            return line;
        }
        return line.substring(0, comment);
    }
}
