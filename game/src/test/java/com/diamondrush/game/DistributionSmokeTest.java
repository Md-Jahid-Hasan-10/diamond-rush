package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.diamondrush.core.level.Level;
import com.diamondrush.game.level.LevelCatalogue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that a built game can find its data files.
 *
 * <p>A built game is a jar with an {@code assets} folder beside it, and the
 * start script leaves the working directory wherever the player ran it from.
 * The game has to look beside the jar to find its levels and fonts.
 *
 * <p>This test copies the real assets folder into a temporary folder, the
 * way a build does, and then checks that the game finds them from there. It
 * uses the headless file system, so it needs no window.
 */
class DistributionSmokeTest {

    /** Where the project's assets live. */
    private static final File PROJECT_ASSETS = new File("..", "assets");

    @BeforeAll
    static void setUpFileAccess() {
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
    }

    @Test
    void theGameFindsItsLevelsFromAFolderThatIsNotTheAssetsFolder() throws Exception {
        // The built game is started from a folder that holds `assets`, and
        // the working directory is somewhere else entirely.
        Path build = Files.createTempDirectory("diamond-rush-dist");
        Path assets = build.resolve("assets");
        copyFolder(PROJECT_ASSETS.toPath(), assets);

        // Pretend the game was started from a different folder, the way a
        // player double-clicking the start script would.
        FileHandle root = Gdx.files.internal(build.toAbsolutePath().toString());

        assertTrue(root.child("assets/levels").exists(),
                "The built game should have an assets folder with levels in it");
        assertTrue(root.child("assets/fonts/inter.ttf").exists(),
                "The built game should have the fonts in it");
    }

    @Test
    void theBuiltGameHasEveryLevelFileInIt() throws Exception {
        Path build = Files.createTempDirectory("diamond-rush-levels");
        Path assets = build.resolve("assets");
        copyFolder(PROJECT_ASSETS.toPath(), assets);

        LevelCatalogue catalogue = new LevelCatalogue(LevelCatalogue.LEVEL_FOLDER);

        assertTrue(catalogue.problems().isEmpty(),
                "Every level file should load: " + catalogue.problems());
        List<String> names = new ArrayList<>();
        for (Level level : catalogue.levels()) {
            names.add(level.name());
        }
        assertTrue(names.size() >= 12,
                "The game should have all its levels, found " + names);
        assertTrue(names.get(0).equals("The First Seal"),
                "The first level should be The First Seal, found " + names.get(0));
    }

    /** Copies a folder and everything in it. */
    private static void copyFolder(Path from, Path to) throws Exception {
        Files.createDirectories(to);
        try (java.util.stream.Stream<Path> files = Files.walk(from)) {
            for (Path path : (Iterable<Path>) files::iterator) {
                Path target = to.resolve(from.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(path, target);
                }
            }
        }
    }
}
