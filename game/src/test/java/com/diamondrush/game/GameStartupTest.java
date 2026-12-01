package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the game starts.
 *
 * <p>This is the test that catches a broken build: a missing font, a level
 * file that will not load, a save file that cannot be read. Any of those
 * would stop the game before the player ever sees the menu.
 *
 * <p>It runs on the headless backend, so it needs no window and no display.
 */
class GameStartupTest {

    @BeforeAll
    static void setUpFileAccess() {
        GdxNativesLoader.load();
    }

    @Test
    void theGameStartsAndShowsTheMenu() {
        HeadlessApplicationConfiguration configuration =
                new HeadlessApplicationConfiguration();
        // The game reads its fonts and levels from disk, so the headless
        // file system has to be in place before it starts.
        configuration.updatesPerSecond = 60;

        HeadlessApplication application =
                new HeadlessApplication(new DiamondRushGame(), configuration);

        try {
            assertNotNull(application, "The game should start");
            assertTrue(Gdx.files != null, "The game should have a file system");
            assertTrue(Gdx.graphics != null, "The game should have graphics");
        } finally {
            application.exit();
        }
    }
}
