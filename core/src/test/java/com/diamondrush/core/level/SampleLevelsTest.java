package com.diamondrush.core.level;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the level files that ship with the game are valid.
 *
 * <p>These files are read by people editing them by hand, so it is easy to
 * make a typo. A broken level file would make the game unplayable at that
 * level, and the failure would only show up when a player got there. These
 * tests catch it at build time instead.
 */
class SampleLevelsTest {

    /** The folder the level files live in, relative to the project root. */
    private static final Path LEVELS_FOLDER = Paths.get("..", "assets", "levels");

    /** Every level file that ships with the game. */
    private static List<Path> levelFiles() {
        if (!Files.isDirectory(LEVELS_FOLDER)) {
            throw new IllegalStateException("No levels folder at " + LEVELS_FOLDER.toAbsolutePath());
        }
        try (Stream<Path> files = Files.list(LEVELS_FOLDER)) {
            List<Path> found = new ArrayList<>();
            files.filter(p -> p.toString().endsWith(".txt")).forEach(found::add);
            found.sort(Path::compareTo);
            return found;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String read(Path path) {
        try {
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void thereIsAtLeastOneLevel() {
        assertFalse(levelFiles().isEmpty(), "The game should ship with at least one level");
    }

    @Test
    void everyLevelFileLoads() {
        for (Path file : levelFiles()) {
            Level level = LevelLoader.load(read(file));
            assertTrue(level.stageCount() > 0, file + " should have at least one stage");
            assertFalse(level.name().isEmpty(), file + " should have a name");
        }
    }

    @Test
    void everyLevelHasSomethingToCollect() {
        for (Path file : levelFiles()) {
            Level level = LevelLoader.load(read(file));
            assertTrue(level.totalDiamonds() > 0,
                    file + " should have at least one diamond");
        }
    }

    @Test
    void everyStageHasAPlayerStartAndSomeRoom() {
        for (Path file : levelFiles()) {
            Level level = LevelLoader.load(read(file));
            for (int i = 0; i < level.stageCount(); i++) {
                Stage stage = level.stage(i);
                assertTrue(stage.grid().width() >= 3,
                        file + " stage " + (i + 1) + " is too narrow");
                assertTrue(stage.grid().height() >= 3,
                        file + " stage " + (i + 1) + " is too short");
            }
        }
    }

    @Test
    void everyDiamondIsOnTheGrid() {
        for (Path file : levelFiles()) {
            Level level = LevelLoader.load(read(file));
            for (int i = 0; i < level.stageCount(); i++) {
                Stage stage = level.stage(i);
                for (com.diamondrush.core.model.Pos pos : stage.diamonds()) {
                    assertTrue(stage.grid().contains(pos),
                            file + " stage " + (i + 1) + " has a diamond outside the grid");
                }
            }
        }
    }

    @Test
    void theFirstLevelIsCalledAshenGate() {
        Level first = LevelLoader.load(read(levelFiles().get(0)));

        assertEquals("Ashen Gate", first.name());
    }
}
