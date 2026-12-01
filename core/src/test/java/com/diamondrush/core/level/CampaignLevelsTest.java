package com.diamondrush.core.level;

import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the three real levels at the start of the game.
 *
 * <p>Levels one to three are the ones a player meets first, and they are the
 * ones that have to teach the game. Each of them has three stages, a boss at
 * the end, and a difficulty curve that goes up a step at a time: the first
 * stage is a simple room, the second adds one more thing, and the third is
 * the fight.
 */
class CampaignLevelsTest {

    private static final Path LEVELS = Paths.get("..", "assets", "levels");

    /** The three levels a player meets first, with the health of each boss. */
    private static final List<String[]> CAMPAIGN = List.of(
            new String[]{"level1.txt", "The First Seal", "3"},
            new String[]{"level2.txt", "The Weeping Vault", "4"},
            new String[]{"level3.txt", "The Vault of the Last Light", "5"});

    private static Level load(String fileName) {
        Path path = LEVELS.resolve(fileName);
        try {
            String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            return LevelLoader.load(text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** True if any tile of the grid is one of the given kinds. */
    private static boolean hasTile(Grid grid, Tile... kinds) {
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Tile tile = grid.tileAt(new Pos(x, y));
                for (Tile kind : kinds) {
                    if (tile == kind) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void everyCampaignLevelHasThreeStages() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);

            assertEquals(3, level.stageCount(),
                    entry[1] + " should have three stages");
        }
    }

    @Test
    void everyCampaignLevelIsNamedAfterItself() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);

            assertEquals(entry[1], level.name(),
                    entry[0] + " should be called " + entry[1]);
        }
    }

    @Test
    void theBossIsInTheLastStageAndNowhereElse() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);

            for (int i = 0; i < level.stageCount(); i++) {
                Stage stage = level.stage(i);
                boolean last = i == level.stageCount() - 1;

                assertEquals(last, stage.hasBoss(),
                        entry[1] + " stage " + (i + 1)
                                + (last ? " should have" : " should not have") + " a boss");
            }
        }
    }

    @Test
    void eachBossHasTheHealthItsLevelAsksFor() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);
            Stage stage = level.stage(level.stageCount() - 1);

            assertNotNull(stage.bossSpec(), entry[1] + " should have a boss");
            assertEquals(Integer.parseInt(entry[2]), stage.bossSpec().maxHealth(),
                    entry[1] + " should have a boss that takes " + entry[2] + " hits");
        }
    }

    @Test
    void theBossesGetHarderAsTheLevelsGoOn() {
        int previous = 0;
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);
            Stage stage = level.stage(level.stageCount() - 1);

            assertTrue(stage.bossSpec().maxHealth() > previous,
                    entry[1] + " should be a harder fight than the level before it");
            previous = stage.bossSpec().maxHealth();
        }
    }

    @Test
    void theBossRoutesGetLongerAsTheLevelsGoOn() {
        int previous = 0;
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);
            Stage stage = level.stage(level.stageCount() - 1);

            assertTrue(stage.bossSpec().route().size() > previous,
                    entry[1] + " should have a longer route than the level before it");
            previous = stage.bossSpec().route().size();
        }
    }

    @Test
    void everyCampaignLevelHasSomethingToCollect() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);

            assertTrue(level.totalDiamonds() > 0,
                    entry[1] + " should have at least one diamond");
        }
    }

    @Test
    void everyCampaignStageHasACheckpoint() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);

            for (int i = 0; i < level.stageCount(); i++) {
                Stage stage = level.stage(i);

                assertFalse(stage.checkpoints().isEmpty(),
                        entry[1] + " stage " + (i + 1) + " should have a checkpoint");
            }
        }
    }

    @Test
    void thePlayerCanPickUpTheHammerBeforeTheFight() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);
            Stage stage = level.stage(level.stageCount() - 1);

            assertNotNull(stage.hammer(),
                    entry[1] + " should have a hammer in the arena, because it is "
                            + "the only thing that can hurt the boss");
        }
    }

    @Test
    void everyCampaignLevelHasAnExit() {
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);
            Stage stage = level.stage(level.stageCount() - 1);

            assertNotNull(stage.exit(),
                    entry[1] + " should have an exit to walk out of");
        }
    }

    @Test
    void theFirstStageOfEachLevelIsASimpleRoom() {
        // The first stage of a level teaches one thing in a room with
        // nothing dangerous in it. Each level does teach a different thing
        // there - the boulder in level two, the key and door in level three -
        // but none of them put a trap or a snake in front of the player
        // before they have learned what the room is for.
        for (String[] entry : CAMPAIGN) {
            Level level = load(entry[0]);
            Stage stage = level.stage(0);

            assertFalse(stage.hasBoss(),
                    entry[1] + " stage one should not have a boss in it");
            assertTrue(stage.snakes().isEmpty(),
                    entry[1] + " stage one should not have a snake in it");
            assertFalse(hasTile(stage.grid(), Tile.SPIKES_ALWAYS, Tile.SPIKES_TIMED),
                    entry[1] + " stage one should not have spikes in it");
        }
    }
}
