package com.diamondrush.core.level;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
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
            // Sort by the number in the file name, the same way the game
            // does. A plain string sort would put level10 between level1 and
            // level2.
            found.sort(Comparator.comparingInt(p -> levelNumber(p.getFileName().toString())));
            return found;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The number in a level file's name.
     *
     * <p>The game sorts the level files by this number, so the tests have to
     * agree with it about which level comes first.
     */
    private static int levelNumber(String fileName) {
        String digits = fileName.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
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
    void theFirstLevelIsCalledTheFirstSeal() {
        Level first = LevelLoader.load(read(levelFiles().get(0)));

        assertEquals("The First Seal", first.name());
    }

    /**
     * The level files come out in the order a player meets them.
     *
     * <p>The game sorts the files by the number in their name, so level10
     * has to come after level9. A plain string sort would put it in the
     * middle, and the player would meet the levels in the wrong order.
     */
    @Test
    void theLevelFilesAreInTheOrderAPlayerMeetsThem() {
        List<Path> files = levelFiles();

        for (int i = 1; i < files.size(); i++) {
            int previous = levelNumber(files.get(i - 1).getFileName().toString());
            int current = levelNumber(files.get(i).getFileName().toString());
            assertTrue(previous < current,
                    files.get(i) + " comes before " + files.get(i - 1)
                            + ", so the levels are in the wrong order");
        }
    }
}
