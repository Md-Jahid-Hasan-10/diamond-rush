package com.diamondrush.game.level;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.diamondrush.core.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the level files are put in the order a player expects.
 *
 * <p>The level files are called "level1.txt", "level2.txt" and so on. The
 * number in the name says which level comes first, so the files have to be
 * sorted by that number and not as plain text. A plain text sort would put
 * "level10.txt" between "level1.txt" and "level2.txt", because a string is
 * compared letter by letter and "1" comes before "0".
 *
 * <p>That bug is easy to write and hard to see, because it only shows up
 * once there are ten level files. These tests keep it fixed.
 */
class LevelOrderTest {

    /** The levels folder, relative to the project root. */
    private static final File LEVELS = new File(new File("..", "assets"), "levels");

    @BeforeAll
    static void setUpFileAccess() {
        // The catalogue reads the level files through libGDX, which needs a
        // file system of its own and the natives that go with it. The
        // headless file system does the job without needing a window.
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
    }

    @Test
    void levelTwoComesBeforeLevelTen() {
        // The whole reason the sort exists. If these two ever swap, the
        // player meets the levels in the wrong order.
        assertTrue(LevelCatalogue.levelNumber("level2.txt")
                        < LevelCatalogue.levelNumber("level10.txt"),
                "level2 should come before level10");
        assertTrue(LevelCatalogue.levelNumber("level9.txt")
                        < LevelCatalogue.levelNumber("level10.txt"),
                "level9 should come before level10");
    }

    @Test
    void theNumbersComeOutInOrder() {
        assertEquals(1, LevelCatalogue.levelNumber("level1.txt"));
        assertEquals(9, LevelCatalogue.levelNumber("level9.txt"));
        assertEquals(10, LevelCatalogue.levelNumber("level10.txt"));
        assertEquals(12, LevelCatalogue.levelNumber("level12.txt"));
    }

    @Test
    void aFileWithNoNumberInItSortsAfterTheNumberedOnes() {
        // A level can be added with any name at all and still be picked up.
        assertEquals(Integer.MAX_VALUE, LevelCatalogue.levelNumber("bonus.txt"));
        assertEquals(Integer.MAX_VALUE, LevelCatalogue.levelNumber("level.txt"));
    }

    @Test
    void theRealLevelFilesComeOutInTheRightOrder() {
        LevelCatalogue catalogue = new LevelCatalogue(LEVELS.getPath());

        List<Level> levels = catalogue.levels();
        List<String> names = new ArrayList<>();
        for (Level level : levels) {
            names.add(level.name());
        }

        assertTrue(names.size() >= 12,
                "The game should ship with at least twelve levels, found: " + names);

        // The three real levels come first, then the old ones in the order
        // they were written.
        assertEquals("The First Seal", names.get(0));
        assertEquals("The Weeping Vault", names.get(1));
        assertEquals("The Vault of the Last Light", names.get(2));
    }

    @Test
    void everyLevelFileLoadsWithoutComplaint() {
        LevelCatalogue catalogue = new LevelCatalogue(LEVELS.getPath());

        assertTrue(catalogue.problems().isEmpty(),
                "Some level files could not be read: " + catalogue.problems());
    }

    @Test
    void everyLevelHasARealName() {
        // A level with no `name=` line is called "Unnamed", which shows up
        // on the level select screen as a row of blank buttons.
        LevelCatalogue catalogue = new LevelCatalogue(LEVELS.getPath());

        for (Level level : catalogue.levels()) {
            assertFalse(level.name().isBlank(),
                    "Every level should have a name");
            assertFalse(level.name().equals("Unnamed"),
                    "The level '" + level.name() + "' has no name of its own. "
                            + "It needs a 'name=' line.");
        }
    }
}
