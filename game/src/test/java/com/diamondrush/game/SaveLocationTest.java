package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.diamondrush.game.save.SaveLocation;
import com.diamondrush.game.save.SaveStore;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the save file goes where the guide says it does.
 *
 * <p>The guide tells players where to find their progress, and how to delete
 * it. If the place changes, the guide is wrong and the player loses their
 * save without knowing why. This test pins the place down.
 */
class SaveLocationTest {

    @BeforeAll
    static void setUpFileAccess() {
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
    }

    @Test
    void theSaveFileIsCalledDiamondRushSave() {
        assertEquals("diamondrush.save", SaveStore.FILE_NAME,
                "The save file should have a name the player can recognise");
    }

    @Test
    void theSaveIsNotInTheWorkingDirectory() {
        // The whole point of choosing a place for the save: it must not
        // move about depending on where the player happens to start the
        // game from.
        File working = new File(".").getAbsoluteFile();
        File save = SaveLocation.file(SaveStore.FILE_NAME).file().getAbsoluteFile();

        assertTrue(!save.getPath().startsWith(working.getPath()),
                "The save should not be written next to the game. It was at " + save);
    }

    @Test
    void theSaveIsInTheApplicationDataFolder() {
        File home = new File(System.getProperty("user.home")).getAbsoluteFile();
        File save = SaveLocation.file(SaveStore.FILE_NAME).file().getAbsoluteFile();

        assertTrue(save.getPath().startsWith(home.getPath()),
                "The save should be under the user's home folder. It was at " + save);
        assertTrue(save.getPath().contains(SaveLocation.FOLDER_NAME),
                "The save should be in a folder named after the game. It was at " + save);
    }

    @Test
    void theFolderIsNamedAfterTheGame() {
        assertEquals("diamond-rush", SaveLocation.FOLDER_NAME,
                "The folder should be named after the game so it is easy to find");
    }
}
