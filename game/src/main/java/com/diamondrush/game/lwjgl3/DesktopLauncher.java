package com.diamondrush.game.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.diamondrush.game.DiamondRushGame;

/**
 * Starts the game on the desktop using the LWJGL3 backend.
 *
 * <p>This is the only class in the whole project that knows about LWJGL3.
 * Everything else lives in the {@code game} module and is platform neutral,
 * which is what makes the Android port possible later.
 */
public class DesktopLauncher {

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Diamond Rush");
        // 16:9 matches the UI viewport, so the menu is not letterboxed.
        config.setWindowedMode(1280, 720);
        config.setForegroundFPS(60);
        // VSync keeps the fixed-step game loop in step with the monitor.
        config.useVsync(true);

        new Lwjgl3Application(new DiamondRushGame(), config);
    }
}
