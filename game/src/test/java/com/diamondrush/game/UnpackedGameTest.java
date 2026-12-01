package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.LevelLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unpacks the real built game and checks the game finds its files in it.
 *
 * <p>This is the last check before a player sees the game: the actual zip is
 * unpacked into the layout it will have on disk, and the resolver is asked to
 * find the levels the way it is asked at runtime - from the {@code lib}
 * folder, where the game's own jar sits, with the working directory set
 * somewhere else entirely.
 *
 * <p>It reads files rather than running the game, so it needs no window.
 */
class UnpackedGameTest {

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
    void theGameFindsItsLevelsInTheUnpackedBuild() throws Exception {
        Path build = Files.createTempDirectory("diamond-rush-unpacked");
        unpack(ZIP.toPath(), build);

        Path lib = build.resolve("diamond-rush-0.0.1").resolve("lib");
        Path assets = build.resolve("diamond-rush-0.0.1").resolve("assets");

        assertTrue(Files.isDirectory(lib), "The unpacked build should have a lib folder");
        assertTrue(Files.isDirectory(assets), "The unpacked build should have an assets folder");

        // The game is "running from" the lib folder, the way it is when the
        // jar inside lib is the one that started, and the player started it
        // from somewhere else entirely.
        FileHandle libFolder = Gdx.files.internal(lib.toAbsolutePath().toString());
        FileHandle elsewhere = Gdx.files.internal(
                Files.createTempDirectory("diamond-rush-elsewhere").toAbsolutePath().toString());

        FileHandle found = GameAssets.rootFrom(elsewhere, libFolder);

        assertTrue(found.child("levels").isDirectory(),
                "The level files should have been found at " + found.path());
        assertTrue(found.child("fonts/inter.ttf").exists(),
                "The body font should have been found at " + found.path());
        assertTrue(found.child("fonts/press-start-2p.ttf").exists(),
                "The title font should have been found at " + found.path());

        int levels = 0;
        for (FileHandle level : found.child("levels").list(
                (file) -> file.getName().toLowerCase().endsWith(".txt"))) {
            levels++;
        }
        assertTrue(levels >= 12,
                "The unpacked build should have all twelve levels, found " + levels);
    }

    @Test
    void everyLevelInTheUnpackedBuildIsARealLevel() throws Exception {
        Path build = Files.createTempDirectory("diamond-rush-unpacked-levels");
        unpack(ZIP.toPath(), build);

        Path levels = build.resolve("diamond-rush-0.0.1").resolve("assets").resolve("levels");

        // Read the levels straight out of the unpacked build, through the
        // same loader the game uses.
        List<String> names = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        File[] files = levels.toFile().listFiles(
                (file) -> file.getName().toLowerCase().endsWith(".txt"));
        assertTrue(files != null, "The unpacked build should have a levels folder");

        java.util.Arrays.sort(files, java.util.Comparator.comparing(File::getName));
        for (File file : files) {
            try {
                Level level = LevelLoader.load(
                        java.nio.file.Files.readString(file.toPath()));
                names.add(level.name());
            } catch (Exception e) {
                problems.add(file.getName() + ": " + e.getMessage());
            }
        }

        assertTrue(problems.isEmpty(),
                "Every level in the built game should load: " + problems);
        assertTrue(names.size() >= 12,
                "The built game should have all its levels, found " + names);
        assertTrue(names.get(0).equals("The First Seal"),
                "The first level should be The First Seal, found " + names.get(0));
    }

    /** Unpacks a zip into a folder. */
    private static void unpack(Path zip, Path into) throws Exception {
        try (ZipFile file = new ZipFile(zip.toFile())) {
            java.util.Enumeration<? extends ZipEntry> entries = file.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                Path target = into.resolve(entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                    continue;
                }
                Files.createDirectories(target.getParent());
                Files.copy(file.getInputStream(entry), target);
            }
        }
    }
}
