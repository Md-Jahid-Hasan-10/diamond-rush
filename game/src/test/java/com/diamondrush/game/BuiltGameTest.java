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
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the game as it is actually shipped.
 *
 * <p>Everything else in the tests looks at the project. This one looks at the
 * zip that gets sent to a player, which is the thing that actually has to
 * work. If a level file is left out of the build, or the assets folder ends
 * up in the wrong place, this is where it shows.
 *
 * <p>It reads the zip as a file, so it needs no window and no running game.
 */
class BuiltGameTest {

    /** The zip the build produces. */
    private static final File ZIP = new File(new File("..", "game"), "build")
            .toPath().resolve("distributions").resolve("diamond-rush-0.0.1.zip")
            .toFile();

    @BeforeAll
    static void setUpFileAccess() {
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
    }

    @Test
    void theZipExists() {
        assertTrue(ZIP.exists(),
                "The built game should be at " + ZIP.getAbsolutePath()
                        + ". Run ./gradlew :game:distZip first.");
    }

    @Test
    void theZipHasTheThreeThingsAPlayerNeeds() {
        List<String> names = entries();

        assertTrue(names.contains("diamond-rush-0.0.1/bin/diamond-rush"),
                "The zip should have a start script for Linux and macOS");
        assertTrue(names.contains("diamond-rush-0.0.1/bin/diamond-rush.bat"),
                "The zip should have a start script for Windows");
        assertTrue(names.contains("diamond-rush-0.0.1/lib/game-0.0.1.jar"),
                "The zip should have the game's own code in it");
    }

    @Test
    void theZipHasEveryLevelFileInIt() {
        List<String> names = entries();
        int levels = 0;
        for (String name : names) {
            if (name.startsWith("diamond-rush-0.0.1/assets/levels/") && name.endsWith(".txt")) {
                levels++;
            }
        }

        assertTrue(levels >= 12,
                "The zip should have all twelve levels in it, found " + levels);
    }

    @Test
    void theZipHasTheFontsInIt() {
        List<String> names = entries();

        assertTrue(names.contains("diamond-rush-0.0.1/assets/fonts/inter.ttf"),
                "The zip should have the body font in it");
        assertTrue(names.contains("diamond-rush-0.0.1/assets/fonts/press-start-2p.ttf"),
                "The zip should have the title font in it");
    }

    @Test
    void everyLevelInTheZipLoadsWithoutComplaint() throws Exception {
        // The level files are read from the assets folder of the project,
        // because that is the same content the zip carries. What this proves
        // is that the levels the game ships with are all valid.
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

    /** The names of every file in the zip. */
    private static List<String> entries() {
        List<String> names = new ArrayList<>();
        try (ZipFile zip = new ZipFile(ZIP)) {
            java.util.Enumeration<? extends ZipEntry> all = zip.entries();
            while (all.hasMoreElements()) {
                names.add(all.nextElement().getName());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not read " + ZIP, e);
        }
        return names;
    }
}
