package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

/**
 * Finds the folder the game's data files live in.
 *
 * <p>The level files and the fonts are read from disk, not from the
 * classpath, because libGDX's {@code Gdx.files.internal(...)} looks in the
 * working directory. That is fine when the game is run from the project
 * folder, but a built game is a jar with an {@code assets} folder beside it,
 * and the working directory is wherever the player happened to double-click
 * from.
 *
 * <p>So the game looks for its assets in a few places, in order:
 *
 * <ol>
 *   <li>the working directory, which is how the game is run from source;</li>
 *   <li>the {@code assets} folder beside the working directory;</li>
 *   <li>the folder the game's code is in, and the {@code assets} folder
 *       beside it - which is how a built game is run, because the code sits
 *       in {@code lib/} and the assets sit next to {@code lib/};</li>
 *   <li>the {@code assets} folder inside the code's own folder, for a build
 *       that keeps everything together.</li>
 * </ol>
 *
 * <p>The first place that actually holds the folder wins. If none of them
 * do, the working directory is used anyway, so the game still starts and
 * says what is missing rather than dying with a stack trace.
 */
public final class GameAssets {

    /** The folder the level files live in, relative to the assets root. */
    public static final String LEVEL_FOLDER = "levels";

    /** The folder the fonts live in, relative to the assets root. */
    public static final String FONT_FOLDER = "fonts";

    private GameAssets() {
    }

    /**
     * The folder the game's data files are in.
     *
     * @return the folder, which may not exist
     */
    public static FileHandle root() {
        FileHandle working = Gdx.files.internal(".");
        return rootFrom(working, jarFolder());
    }

    /**
     * Looks for the assets, given the two places worth looking.
     *
     * <p>Split out from {@link #root()} so that the search can be tested
     * against a layout the test builds itself, rather than against
     * whichever folder the tests happen to run in.
     *
     * @param working the working directory
     * @param jar the folder the game's code is in, or null if it is unknown
     * @return the folder holding the assets
     */
    static FileHandle rootFrom(FileHandle working, FileHandle jar) {
        if (hasLevels(working)) {
            return working;
        }

        FileHandle beside = working.child("assets");
        if (hasLevels(beside)) {
            return beside;
        }

        // The code might be somewhere else entirely, such as when the game
        // is started from a desktop shortcut.
        if (jar != null) {
            if (hasLevels(jar)) {
                return jar;
            }
            // A built game keeps its assets beside its lib folder, and the
            // jar lives inside the lib folder, so the assets are one level
            // further up.
            FileHandle parent = jar.parent();
            if (parent != null) {
                if (hasLevels(parent)) {
                    return parent;
                }
                FileHandle parentAssets = parent.child("assets");
                if (hasLevels(parentAssets)) {
                    return parentAssets;
                }
            }
            FileHandle jarAssets = jar.child("assets");
            if (hasLevels(jarAssets)) {
                return jarAssets;
            }
        }

        // Nothing was found. The working directory is the best guess, and
        // the caller will report what is missing.
        return working;
    }

    /**
     * The folder a file inside the assets should be read from.
     *
     * @param path the path inside the assets, such as {@code fonts/inter.ttf}
     * @return a handle to the file, which may not exist
     */
    public static FileHandle file(String path) {
        return root().child(path);
    }

    /** True if a folder holds the level files. */
    private static boolean hasLevels(FileHandle folder) {
        FileHandle levels = folder.child(LEVEL_FOLDER);
        return levels.exists() && levels.isDirectory();
    }

    /**
     * The folder the running jar is in.
     *
     * @return the folder, or null if the game is not running from a jar
     */
    public static FileHandle jarFolder() {
        try {
            java.net.URL location = GameAssets.class.getProtectionDomain()
                    .getCodeSource().getLocation();
            if (location == null) {
                return null;
            }
            FileHandle handle = Gdx.files.internal(plainPath(location));
            if (handle.isDirectory()) {
                return handle;
            }
            // The location is the jar file itself, so its parent is the
            // folder the jar is in.
            return handle.parent();
        } catch (Exception e) {
            // The game is not running from a jar, or the jar cannot be
            // found. Either way there is nothing to fall back on.
            return null;
        }
    }

    /**
     * Turns a file URL into a plain path.
     *
     * <p>The URL of the running jar looks like
     * {@code file:/home/someone/My%20Game/game.jar}. Two things have to be
     * undone to get at the real path: the {@code file:} scheme has to go,
     * and the percent escapes have to be decoded. A path with a space in it
     * - which this project has - is otherwise looked for under the wrong
     * name and not found.
     *
     * @param location the URL of the running jar
     * @return the path on disk
     */
    private static String plainPath(java.net.URL location) {
        String path = location.getPath();
        if (path == null || path.isEmpty()) {
            // Some platforms give a path that is not a URL at all.
            path = location.toString();
        }
        try {
            // The URL's own path is already decoded, but a path built from
            // the raw string is not.
            return java.net.URLDecoder.decode(path, "UTF-8");
        } catch (Exception e) {
            return path;
        }
    }
}
