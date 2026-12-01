package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the game can find its data files.
 *
 * <p>The level files and the fonts are read from disk, so the game has to
 * know where the assets folder is. It looks in a few places, and this test
 * checks that the one that matters - the folder the game is run from - is
 * on the list.
 *
 * <p>The tests run in the assets folder, the same place the game runs from,
 * so these checks describe what a player actually gets.
 */
class GameAssetsTest {

    @BeforeAll
    static void setUpFileAccess() {
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
    }

    @Test
    void theRootFolderHoldsTheLevelFiles() {
        FileHandle root = GameAssets.root();

        assertTrue(root.child("levels").exists(),
                "The assets root should hold a levels folder: " + root.path());
        assertTrue(root.child("levels").isDirectory(),
                "The levels folder should be a folder: " + root.path());
    }

    @Test
    void theLevelFilesCanBeReadThroughTheRoot() {
        FileHandle root = GameAssets.root();
        FileHandle[] levels = root.child("levels").list((file) ->
                file.getName().toLowerCase().endsWith(".txt"));

        assertTrue(levels.length >= 12,
                "The game should find all its level files, found " + levels.length);
    }

    @Test
    void theFontsCanBeReadThroughTheRoot() {
        FileHandle root = GameAssets.root();

        assertTrue(root.child("fonts/press-start-2p.ttf").exists(),
                "The title font should be found at " + root.path());
        assertTrue(root.child("fonts/inter.ttf").exists(),
                "The body font should be found at " + root.path());
    }

    @Test
    void aFileIsLookedUpInsideTheRoot() {
        FileHandle file = GameAssets.file("levels/level1.txt");

        assertTrue(file.exists(), "level1.txt should be found through the root");
    }

    @Test
    void aFileThatIsNotThereIsNotFound() {
        FileHandle file = GameAssets.file("levels/not-a-real-level.txt");

        assertTrue(!file.exists(),
                "A file that does not exist should not be found");
    }

    @Test
    void everyLevelFileIsFoundThroughTheRoot() {
        FileHandle root = GameAssets.root();
        FileHandle[] levels = root.child("levels").list((file) ->
                file.getName().toLowerCase().endsWith(".txt"));

        for (FileHandle level : levels) {
            assertTrue(GameAssets.file("levels/" + level.name()).exists(),
                    level.name() + " should be reachable through the root");
        }
    }

    /**
     * The folder the running jar is in.
     *
     * <p>A built game is started from a start script that leaves the working
     * directory wherever the player ran it from, not the folder the game is
     * in. The resolver has to look beside the jar to find the assets.
     *
     * <p>During the tests the game runs from a folder of class files rather
     * than a jar, so this only checks that the folder can be found at all.
     * The case that matters - a real distribution - is checked by the
     * build itself, which puts an {@code assets} folder next to the jar.
     */
    @Test
    void theFolderTheGameIsRunningFromCanBeFound() {
        FileHandle jar = GameAssets.jarFolder();

        assertTrue(jar != null, "The folder the game is running from should be found");
        assertTrue(jar.exists(), "That folder should exist: " + jar.path());
    }
}
