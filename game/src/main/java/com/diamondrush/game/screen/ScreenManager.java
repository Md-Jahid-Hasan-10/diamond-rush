package com.diamondrush.game.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.diamondrush.game.DiamondRushGame;

/**
 * Keeps track of the screens and the UI stage they share.
 *
 * <p>Every screen gets a {@link Stage} with a {@link FitViewport}. A
 * FitViewport scales the whole UI to fit the window, so the menu looks the
 * same on a small laptop screen and a large monitor, and it keeps the UI
 * square and undistorted.
 *
 * <p>The game world (once we have it) will use its own camera and viewport
 * that scroll with the player. Keeping the UI stage separate means the
 * camera shake we add for impact never wobbles the menus or the HUD.
 */
public class ScreenManager implements Disposable {

    /** The UI is authored as 16 x 9 units. 32 pixels per unit. */
    public static final float WORLD_WIDTH = 16 * 32;
    public static final float WORLD_HEIGHT = 9 * 32;

    private final DiamondRushGame game;
    private final Stage uiStage;
    private Screen current;

    public ScreenManager(DiamondRushGame game) {
        this.game = game;
        Viewport viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT);
        uiStage = new Stage(viewport);
    }

    /** The shared UI stage. Screens add their widgets to it. */
    public Stage uiStage() {
        return uiStage;
    }

    public Skin skin() {
        return game.skinFactory().skin();
    }

    public DiamondRushGame game() {
        return game;
    }

    /**
     * Switches to a screen, hiding and disposing the previous one.
     *
     * <p>Disposing the old screen matters: each screen owns widgets and
     * listeners, and leaving them alive would leak them every time the player
     * opens the pause menu.
     */
    public void setScreen(Screen next) {
        if (current != null) {
            current.hide();
            current.dispose();
        }
        current = next;
        if (current != null) {
            current.show();
            current.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
    }

    @Override
    public void dispose() {
        if (current != null) {
            current.dispose();
            current = null;
        }
        uiStage.dispose();
    }
}
