package com.diamondrush.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.diamondrush.core.save.SaveData;
import com.diamondrush.game.render.Assets;
import com.diamondrush.game.render.Fonts;
import com.diamondrush.game.level.LevelCatalogue;
import com.diamondrush.game.save.SaveStore;
import com.diamondrush.game.screen.MainMenuScreen;
import com.diamondrush.game.screen.ScreenManager;
import com.diamondrush.game.ui.SkinFactory;

/**
 * The entry point of the game.
 *
 * <p>This class owns the things that live for the whole session: the
 * {@link Assets} (our single art seam) and the {@link SkinFactory} that
 * builds the UI skin from them. Everything else is a {@link Screen} that the
 * {@link ScreenManager} swaps between.
 *
 * <p>Note that this class contains no LWJGL3 or Android specific code, so
 * the same class will work on a phone once we add the Android launcher.
 */
public class DiamondRushGame extends Game {

    private final Assets assets = new Assets();
    private SkinFactory skinFactory;
    private BitmapFont bodyFont;
    private BitmapFont titleFont;
    private ScreenManager screenManager;
    private LevelCatalogue levels;
    private SaveStore saveStore;
    private SaveData saveData;

    @Override
    public void create() {
        // Two fonts: a pixel font for headings and a clean one for body text.
        titleFont = Fonts.title(24);
        bodyFont = Fonts.body(24);

        skinFactory = new SkinFactory(bodyFont, titleFont);

        // Load the sprite atlas if one has been packed. Until you draw real
        // sprites this does nothing and the game uses its procedural art.
        assets.loadAtlas();

        // Find and load the level files. A level that fails to load is
        // reported on the level select screen rather than stopping the game.
        levels = new LevelCatalogue(LevelCatalogue.LEVEL_FOLDER);

        // Read what the game remembers from last time. A save that cannot
        // be read is treated as a new game rather than as a crash.
        saveStore = new SaveStore();
        saveData = saveStore.load();

        // The first level is always playable, whatever the save says.
        if (levels.count() > 0) {
            saveData.unlockFirstLevel(levels.level(0).name());
        }

        screenManager = new ScreenManager(this);

        // The main menu is where the game starts.
        screenManager.setScreen(new MainMenuScreen(screenManager));
    }

    @Override
    public void render() {
        super.render();
    }

    @Override
    public void dispose() {
        if (screenManager != null) {
            screenManager.dispose();
        }
        if (bodyFont != null) {
            bodyFont.dispose();
        }
        if (titleFont != null) {
            titleFont.dispose();
        }
        assets.dispose();
    }

    /**
     * Switches screens through our own {@link ScreenManager} rather than
     * libGDX's built-in one, so that the shared UI stage is disposed along
     * with the screen that was using it.
     */
    @Override
    public void setScreen(Screen screen) {
        if (screenManager != null) {
            screenManager.setScreen(screen);
        } else {
            super.setScreen(screen);
        }
    }

    /** The single art seam. Ask it for art, never load a texture directly. */
    public Assets assets() {
        return assets;
    }

    /** The UI skin, built in code. */
    public SkinFactory skinFactory() {
        return skinFactory;
    }

    public BitmapFont bodyFont() {
        return bodyFont;
    }

    public BitmapFont titleFont() {
        return titleFont;
    }

    /** The screen manager, which owns the shared UI stage. */
    public ScreenManager screenManager() {
        return screenManager;
    }

    /** The levels that were loaded from the levels folder. */
    public LevelCatalogue levels() {
        return levels;
    }

    /** What the game remembers between sessions. */
    public SaveData saveData() {
        return saveData;
    }

    /**
     * Writes the save to disk.
     *
     * <p>Called after a level is finished, so the progress is not lost if
     * the player closes the game straight away.
     */
    public void writeSave() {
        if (saveStore != null) {
            saveStore.save(saveData);
        }
    }
}
