package com.diamondrush.game.level;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.LevelFormatException;
import com.diamondrush.core.level.LevelLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Finds the level files and loads them.
 *
 * <p>Levels live as plain text files in {@code assets/levels/}. The game does
 * not know their names in advance: it looks at the folder, sorts the files by
 * name and loads them in that order. That means adding a level is literally
 * dropping a text file into the folder - there is no list to edit and no
 * code to change.
 *
 * <p>The loader itself lives in {@code core}, where it can be unit tested
 * without any graphics. This class is only the thin layer that turns files on
 * disk into loaded levels.
 */
public final class LevelCatalogue {

    /** The folder inside the assets that holds the level files. */
    public static final String LEVEL_FOLDER = "levels";

    /** The extension a level file has to have to be picked up. */
    public static final String LEVEL_EXTENSION = ".txt";

    private final List<Level> levels = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();

    /**
     * Loads every level file in the levels folder.
     *
     * <p>A level that fails to load does not stop the game. The problem is
     * recorded and shown on the level select screen, so a typo in one level
     * file cannot make the whole game unplayable.
     *
     * @param folder the folder to look in, relative to the assets root
     */
    public LevelCatalogue(String folder) {
        load(folder);
    }

    private void load(String folder) {
        FileHandle directory = Gdx.files.internal(folder);
        if (!directory.exists() || !directory.isDirectory()) {
            problems.add("No levels folder at '" + folder + "'");
            return;
        }

        // FileHandle.list() hands the filter a java.io.File, so the name is
        // taken from that rather than from the FileHandle.
        FileHandle[] files = directory.list((file) ->
                file.getName().toLowerCase().endsWith(LEVEL_EXTENSION));

        // Sort by the number in the name so level1 comes before level2
        // before level10. A plain string sort would put level10 between
        // level1 and level2, because a string is compared letter by letter
        // and the "0" of "10" sorts before the "2" of "2".
        List<FileHandle> sorted = new ArrayList<>();
        Collections.addAll(sorted, files);
        sorted.sort(Comparator.comparingInt((FileHandle file) ->
                        levelNumber(file.name()))
                .thenComparing(FileHandle::name));

        for (FileHandle file : sorted) {
            try {
                levels.add(LevelLoader.load(file.readString("UTF-8")));
            } catch (LevelFormatException e) {
                problems.add(file.name() + ": " + e.getMessage());
            } catch (Exception e) {
                problems.add(file.name() + ": could not be read (" + e.getMessage() + ")");
            }
        }
    }

    /** The levels that loaded successfully. */
    public List<Level> levels() {
        return Collections.unmodifiableList(levels);
    }

    /**
     * The number in a level file's name, so the files sort into the order a
     * player expects.
     *
     * <p>Level files are called "level1.txt", "level2.txt" and so on, and the
     * number decides which level comes first. Comparing the names as plain
     * text would sort "level10.txt" in the middle, because a string is
     * compared letter by letter and "1" comes before "0".
     *
     * <p>A file with no number in its name sorts after all the numbered ones,
     * so a level can be added with any name at all and still be picked up.
     */
    static int levelNumber(String fileName) {
        String digits = fileName.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            // A number too big to be an int. Sort it after the real levels.
            return Integer.MAX_VALUE;
        }
    }

    public int count() {
        return levels.size();
    }

    public Level level(int index) {
        return levels.get(index);
    }

    /**
     * The files that could not be loaded, with the reason.
     *
     * <p>Empty when everything is fine.
     */
    public List<String> problems() {
        return Collections.unmodifiableList(problems);
    }

    /** True if every level file loaded. */
    public boolean healthy() {
        return problems.isEmpty();
    }
}
