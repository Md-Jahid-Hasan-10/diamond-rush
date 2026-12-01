package com.diamondrush.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.diamondrush.core.save.SaveData;
import com.diamondrush.game.save.SaveLocation;
import com.diamondrush.game.save.SaveStore;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the game really does write its save where it says it will.
 *
 * <p>The other save test only checks where the path points. This one starts
 * the real game, writes a save through the real store, and then looks at the
 * file on disk. It is the end-to-end proof that a player can find their
 * progress.
 */
class SaveWritesToTheRealPlaceTest {

    @Test
    void aSaveWrittenByTheGameTurnsUpInTheApplicationDataFolder() {
        HeadlessApplicationConfiguration configuration = new HeadlessApplicationConfiguration();
        HeadlessApplication application =
                new HeadlessApplication(new DiamondRushGame(), configuration);

        try {
            File folder = SaveLocation.folder().file().getAbsoluteFile();
            File file = SaveLocation.file(SaveStore.FILE_NAME).file().getAbsoluteFile();
            // Start from nothing so the write is definitely this test's.
            if (file.exists() && !file.delete()) {
                throw new IllegalStateException("Could not clear the old save at " + file);
            }

            SaveStore store = new SaveStore();
            SaveData data = new SaveData();
            data.unlockFirstLevel("The First Seal");
            store.save(data);

            assertTrue(file.exists(),
                    "The save should have been written to " + file);
            assertTrue(folder.exists(),
                    "The folder should have been made at " + folder);

            SaveData read = new SaveStore().load();
            assertTrue(read.isUnlocked("The First Seal"),
                    "The saved level should be unlocked when the save is read back");

            // The save must not also have been left in the working directory.
            FileHandle stray = Gdx.files.local(SaveStore.FILE_NAME);
            assertTrue(!stray.exists(),
                    "The save should not also be written to the working directory");

            // Clean up so the test does not leave a save lying about.
            file.delete();
        } finally {
            application.exit();
        }
    }
}
