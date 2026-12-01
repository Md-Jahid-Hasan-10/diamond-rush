package com.diamondrush.core.level;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for reading levels from text.
 *
 * <p>The grid marker {@code @} goes on the <i>first</i> row of a grid. The
 * rows below it are plain.
 */
class LevelLoaderTest {

    /** A level with one small stage. */
    private static final String SIMPLE = """
            // Ashen Gate
            name=Ashen Gate

            @#####
            #...#
            #####

            player=1,1
            diamonds=2,1;3,1
            """;

    @Test
    void readsTheLevelName() {
        Level level = LevelLoader.load(SIMPLE);

        assertEquals("Ashen Gate", level.name());
    }

    @Test
    void readsOneStage() {
        Level level = LevelLoader.load(SIMPLE);

        assertEquals(1, level.stageCount());
    }

    @Test
    void readsTheGrid() {
        Level level = LevelLoader.load(SIMPLE);
        Stage stage = level.stage(0);

        assertEquals(5, stage.grid().width());
        assertEquals(3, stage.grid().height());
        assertEquals(Tile.WALL, stage.grid().tileAt(new Pos(0, 0)));
        assertEquals(Tile.FLOOR, stage.grid().tileAt(new Pos(2, 1)));
    }

    @Test
    void readsPitsInTheMiddleOfARow() {
        Level level = LevelLoader.load("""
                name=Pits

                @######
                #.  .#
                ######

                player=1,1
                """);

        Stage stage = level.stage(0);
        assertEquals(Tile.PIT, stage.grid().tileAt(new Pos(2, 1)));
        assertEquals(Tile.PIT, stage.grid().tileAt(new Pos(3, 1)));
        assertEquals(Tile.FLOOR, stage.grid().tileAt(new Pos(4, 1)));
    }

    @Test
    void readsAPitAtTheStartOfARow() {
        Level level = LevelLoader.load("""
                name=Pit

                @#####
                # ..#
                #####

                player=1,1
                """);

        Stage stage = level.stage(0);
        assertEquals(Tile.PIT, stage.grid().tileAt(new Pos(1, 1)),
                "A pit at the start of a row must not be trimmed away");
        assertEquals(Tile.FLOOR, stage.grid().tileAt(new Pos(3, 1)));
    }

    @Test
    void aGridRowKeepsItsWidthEvenWithPitsInIt() {
        Level level = LevelLoader.load("""
                name=Pit

                @######
                #  ..#
                ######

                player=1,1
                """);

        Stage stage = level.stage(0);
        assertEquals(6, stage.grid().width());
        assertEquals(Tile.PIT, stage.grid().tileAt(new Pos(2, 1)));
        assertEquals(Tile.FLOOR, stage.grid().tileAt(new Pos(4, 1)));
    }

    @Test
    void readsThePlayerStart() {
        Level level = LevelLoader.load(SIMPLE);

        assertEquals(new Pos(1, 1), level.stage(0).playerStart());
    }

    @Test
    void readsTheDiamonds() {
        Level level = LevelLoader.load(SIMPLE);
        Stage stage = level.stage(0);

        assertEquals(2, stage.diamonds().size());
        assertEquals(new Pos(2, 1), stage.diamonds().get(0));
        assertEquals(new Pos(3, 1), stage.diamonds().get(1));
        assertEquals(2, stage.totalDiamonds());
    }

    @Test
    void countsTheDiamondsAcrossEveryStage() {
        Level level = LevelLoader.load("""
                name=Two

                @###
                #.#
                ###

                player=1,1
                diamonds=2,1

                @###
                #.#
                ###

                player=1,1
                diamonds=2,1;1,2
                """);

        assertEquals(3, level.totalDiamonds());
    }

    @Test
    void readsSeveralStages() {
        Level level = LevelLoader.load("""
                name=Two

                @###
                #.#
                ###

                player=1,1

                @###
                #.#
                ###

                player=1,1
                """);

        assertEquals(2, level.stageCount());
    }

    @Test
    void eachStageKeepsItsOwnSettings() {
        Level level = LevelLoader.load("""
                name=Two

                @###
                #.#
                ###

                player=1,1
                diamonds=2,1

                @###
                #.#
                ###

                player=2,2
                diamonds=1,1;2,2
                """);

        assertEquals(new Pos(1, 1), level.stage(0).playerStart());
        assertEquals(1, level.stage(0).totalDiamonds());
        assertEquals(new Pos(2, 2), level.stage(1).playerStart());
        assertEquals(2, level.stage(1).totalDiamonds());
    }

    @Test
    void settingsMayComeBeforeTheGrid() {
        Level level = LevelLoader.load("""
                name=Before

                player=1,1
                diamonds=2,1

                @###
                #.#
                ###
                """);

        assertEquals(1, level.stageCount());
        assertEquals(new Pos(1, 1), level.stage(0).playerStart());
        assertEquals(1, level.stage(0).totalDiamonds());
    }

    @Test
    void readsColouredKeysAndDoors() {
        Level level = LevelLoader.load("""
                name=Keys

                @#####
                #...#
                #####

                player=1,1
                keys=red:2,1;blue:3,1
                doors=red:4,1
                """);
        Stage stage = level.stage(0);

        assertEquals(2, stage.keys().size());
        assertEquals(new Pos(2, 1), stage.keys().get("red"));
        assertEquals(new Pos(3, 1), stage.keys().get("blue"));
        assertEquals(1, stage.doors().size());
        assertEquals(new Pos(4, 1), stage.doors().get("red"));
    }

    @Test
    void readsSwitchesAndGates() {
        Level level = LevelLoader.load("""
                name=Switches

                @#####
                #...#
                #####

                player=1,1
                switches=lever1:2,1
                gates=lever1:4,1
                """);
        Stage stage = level.stage(0);

        assertEquals(new Pos(2, 1), stage.switches().get("lever1"));
        assertEquals(new Pos(4, 1), stage.gates().get("lever1"));
    }

    @Test
    void readsBouldersAndCheckpoints() {
        Level level = LevelLoader.load("""
                name=Things

                @#####
                #...#
                #####

                player=1,1
                boulders=3,1;4,1
                checkpoints=2,1
                """);
        Stage stage = level.stage(0);

        assertEquals(2, stage.boulders().size());
        assertEquals(1, stage.checkpoints().size());
        assertEquals(new Pos(2, 1), stage.checkpoints().get(0));
    }

    @Test
    void readsTheHammerBossAndExit() {
        Level level = LevelLoader.load("""
                name=Things

                @#####
                #...#
                #####

                player=1,1
                hammer=2,1
                boss=3,1
                exit=4,1
                """);
        Stage stage = level.stage(0);

        assertEquals(new Pos(2, 1), stage.hammer());
        assertEquals(new Pos(3, 1), stage.boss());
        assertEquals(new Pos(4, 1), stage.exit());
    }

    @Test
    void theHammerBossAndExitAreOptional() {
        Level level = LevelLoader.load(SIMPLE);
        Stage stage = level.stage(0);

        assertNull(stage.hammer());
        assertNull(stage.boss());
        assertNull(stage.exit());
    }

    @Test
    void readsTheBossHealth() {
        Level level = LevelLoader.load("""
                name=Boss

                @#####
                #...#
                #####

                player=1,1
                boss=3,1
                bossroute=3,1
                bosshealth=7
                """);
        Stage stage = level.stage(0);

        assertEquals(7, stage.bossSpec().maxHealth(),
                "The boss should take seven hits");
    }

    @Test
    void aBossWithNoHealthTakesTheDefaultNumberOfHits() {
        Level level = LevelLoader.load("""
                name=Boss

                @#####
                #...#
                #####

                player=1,1
                boss=3,1
                bossroute=3,1
                """);
        Stage stage = level.stage(0);

        assertEquals(GameConfig.BOSS_HEALTH, stage.bossSpec().maxHealth(),
                "A boss with no health set should use the default");
    }

    @Test
    void aBossHealthOfLessThanOneIsRaisedToOne() {
        Level level = LevelLoader.load("""
                name=Boss

                @#####
                #...#
                #####

                player=1,1
                boss=3,1
                bossroute=3,1
                bosshealth=0
                """);
        Stage stage = level.stage(0);

        assertEquals(1, stage.bossSpec().maxHealth(),
                "A boss that could not be hit would be unwinnable");
    }

    @Test
    void aBossHealthThatIsNotANumberIsAnError() {
        LevelFormatException error = assertThrows(LevelFormatException.class,
                () -> LevelLoader.load("""
                        name=Boss

                        @#####
                        #...#
                        #####

                        player=1,1
                        boss=3,1
                        bossroute=3,1
                        bosshealth=quite a lot
                        """));

        assertTrue(error.getMessage().contains("bosshealth"),
                "The error should say which setting is wrong: " + error.getMessage());
    }

    @Test
    void readsASnakeWithNoPath() {
        Level level = LevelLoader.load("""
                name=Snake

                @#####
                #...#
                #####

                player=1,1
                snakes=3,1
                """);
        Stage stage = level.stage(0);

        assertEquals(1, stage.snakes().size());
        assertEquals(new Pos(3, 1), stage.snakes().get(0).start());
        assertTrue(stage.snakes().get(0).path().size() >= 1);
    }

    @Test
    void readsASnakeThatWalksBackAndForth() {
        Level level = LevelLoader.load("""
                name=Snake

                @######
                #....#
                ######

                player=1,1
                snakes=2,1:2,1>3,1>4,1
                """);
        SnakeSpec snake = level.stage(0).snakes().get(0);

        assertEquals(3, snake.path().size());
        assertEquals(new Pos(2, 1), snake.path().get(0));
        assertEquals(new Pos(4, 1), snake.path().get(2));
        assertFalse(snake.loops(),
                "A path that does not return to its start walks back and forth");
    }

    @Test
    void readsASnakeThatLoops() {
        Level level = LevelLoader.load("""
                name=Snake

                @#####
                #...#
                #####

                player=1,1
                snakes=2,1:2,1>3,1>2,1
                """);
        SnakeSpec snake = level.stage(0).snakes().get(0);

        assertTrue(snake.loops(), "A path that returns to its start loops");
        assertEquals(2, snake.path().size(),
                "The closing tile should not be repeated at the end");
    }

    @Test
    void commentsAreIgnored() {
        Level level = LevelLoader.load("""
                // The name of the level
                name=Commented  // trailing comment

                @#####
                #...#  // a comment on a grid row
                #####

                player=1,1  // where the player starts
                diamonds=2,1
                """);

        assertEquals("Commented", level.name());
        assertEquals(1, level.stage(0).totalDiamonds());
        assertEquals(5, level.stage(0).grid().width());
    }

    @Test
    void blankLinesAreIgnored() {
        Level level = LevelLoader.load(SIMPLE);

        assertEquals(1, level.stageCount());
    }

    @Test
    void aLevelWithNoGridIsRejected() {
        LevelFormatException error = assertThrows(LevelFormatException.class,
                () -> LevelLoader.load("name=Nothing\n"));

        assertTrue(error.getMessage().toLowerCase().contains("no stages"),
                "The error should say the level has no stages");
    }

    @Test
    void aStageWithNoPlayerStartIsRejected() {
        assertThrows(LevelFormatException.class, () -> LevelLoader.load("""
                name=NoStart

                @###
                #.#
                ###
                """));
    }

    @Test
    void aPlayerStartOutsideTheGridIsRejected() {
        LevelFormatException error = assertThrows(LevelFormatException.class,
                () -> LevelLoader.load("""
                        name=BadStart

                        @###
                        #.#
                        ###

                        player=9,9
                        """));

        assertTrue(error.getMessage().contains("outside"),
                "The error should say the position is outside the grid");
    }

    @Test
    void aMalformedPositionIsRejected() {
        assertThrows(LevelFormatException.class, () -> LevelLoader.load("""
                name=Bad

                @###
                #.#
                ###

                player=1,1
                diamonds=nonsense
                """));
    }

    @Test
    void aLineThatIsNotASettingIsRejected() {
        assertThrows(LevelFormatException.class, () -> LevelLoader.load("""
                name=Bad

                @###
                #.#
                ###

                player=1,1
                this line has no equals sign
                """));
    }

    @Test
    void aKeyWithoutANameIsRejected() {
        assertThrows(LevelFormatException.class, () -> LevelLoader.load("""
                name=Bad

                @###
                #.#
                ###

                player=1,1
                keys=1,1
                """));
    }

    @Test
    void aGridWithRaggedRowsIsRejected() {
        assertThrows(LevelFormatException.class, () -> LevelLoader.load("""
                name=Bad

                @###
                #..#
                ###
                """));
    }

    @Test
    void anUnknownCharacterInTheGridIsRejected() {
        LevelFormatException error = assertThrows(LevelFormatException.class,
                () -> LevelLoader.load("""
                        name=Bad

                        @####
                        #.?#
                        ####
                        """));

        assertTrue(error.getMessage().contains("?"),
                "The error should name the bad character");
    }

    @Test
    void theErrorSaysWhichStageIsBroken() {
        LevelFormatException error = assertThrows(LevelFormatException.class,
                () -> LevelLoader.load("""
                        name=Bad

                        @###
                        #.#
                        ###

                        player=1,1

                        @###
                        #.?#
                        ###
                        """));

        assertTrue(error.getMessage().contains("Stage 2"),
                "The error should say which stage is broken");
    }
}
