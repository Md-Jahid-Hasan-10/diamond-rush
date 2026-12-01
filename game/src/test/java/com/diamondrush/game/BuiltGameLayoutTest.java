package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the game finds its assets in the layout a build actually makes.
 *
 * <p>A built game has three folders side by side:
 *
 * <pre>
 * diamond-rush-0.0.1/
 * ├── assets/     the levels and the fonts
 * ├── bin/        the start scripts
 * └── lib/        the code, including the game's own jar
 * </pre>
 *
 * <p>The game's jar is inside {@code lib/}, so the assets are one level
 * <em>above</em> the jar rather than beside it. The resolver has to walk
 * back up to find them, or a player who unpacks the game and runs it gets a
 * game that cannot find its own levels.
 *
 * <p>These tests build that layout in a temporary folder and check that the
 * resolver finds the assets from it. They need no window.
 */
class BuiltGameLayoutTest {

    @BeforeAll
    static void setUpFileAccess() {
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
    }

    @Test
    void theAssetsAreFoundWhenTheySitBesideTheLibFolder() throws Exception {
        Path build = Files.createTempDirectory("diamond-rush-layout");
        Path assets = build.resolve("assets");
        Path lib = build.resolve("lib");
        Files.createDirectories(assets.resolve("levels"));
        Files.createDirectories(lib);
        Files.writeString(assets.resolve("levels").resolve("level1.txt"), "name=Test\n");

        // The game is "running from" the lib folder, the way it is when the
        // jar inside lib is the one that started.
        FileHandle libFolder = Gdx.files.internal(lib.toAbsolutePath().toString());
        // The player starts the game from wherever they double-clicked it,
        // so the working directory cannot be relied on either.
        FileHandle elsewhere = Gdx.files.internal(
                Files.createTempDirectory("diamond-rush-elsewhere").toAbsolutePath().toString());

        FileHandle found = GameAssets.rootFrom(elsewhere, libFolder);

        assertTrue(found.path().startsWith(build.toAbsolutePath().toString()),
                "The assets should have been found inside the build folder, "
                        + "but they were found at " + found.path());
        assertTrue(found.child("levels").exists(),
                "The level files should have been found at " + found.path());
    }

    @Test
    void theAssetsAreFoundWhenTheySitBesideTheJarItself() throws Exception {
        Path build = Files.createTempDirectory("diamond-rush-flat");
        Path assets = build.resolve("assets");
        Path lib = build.resolve("lib");
        Files.createDirectories(assets.resolve("levels"));
        Files.createDirectories(lib);
        Files.writeString(assets.resolve("levels").resolve("level1.txt"), "name=Test\n");

        // A build that keeps the assets inside the lib folder, next to the
        // jar.
        FileHandle libFolder = Gdx.files.internal(lib.toAbsolutePath().toString());
        Files.createDirectories(lib.resolve("assets").resolve("levels"));
        Files.writeString(lib.resolve("assets").resolve("levels").resolve("level1.txt"),
                "name=Test\n");
        FileHandle elsewhere = Gdx.files.internal(
                Files.createTempDirectory("diamond-rush-elsewhere").toAbsolutePath().toString());

        FileHandle found = GameAssets.rootFrom(elsewhere, libFolder);

        assertTrue(found.child("levels").exists(),
                "The level files should have been found at " + found.path());
    }

    @Test
    void theWorkingDirectoryIsUsedWhenTheGameIsRunFromSource() throws Exception {
        // The source layout: the game runs from the assets folder itself,
        // with the levels folder inside it.
        Path source = Files.createTempDirectory("diamond-rush-source");
        Files.createDirectories(source.resolve("levels"));
        Files.writeString(source.resolve("levels").resolve("level1.txt"), "name=Test\n");

        FileHandle working = Gdx.files.internal(source.toAbsolutePath().toString());

        FileHandle found = GameAssets.rootFrom(working, null);

        assertTrue(found.child("levels").exists(),
                "The level files should have been found at " + found.path());
    }
}
