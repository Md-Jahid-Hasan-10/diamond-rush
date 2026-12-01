package com.diamondrush.game.save;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.diamondrush.core.save.SaveData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for reading and writing the save file.
 *
 * <p>These use a real file in a temporary folder, because the point of the
 * save is what happens on disk. They need no graphics context.
 */
class SaveStoreTest {

    private static final String FIRST = "The First Seal";
    private static final String SECOND = "The Weeping Vault";

    @BeforeAll
    static void loadNatives() {
        // FileHandle reads the filesystem through native code.
        GdxNativesLoader.load();
    }

    @Test
    void aSaveThatHasNeverBeenWrittenIsAFreshOne(@TempDir File folder) {
        SaveStore store = new SaveStore(new FileHandle(new File(folder, "game.save")));

        SaveData save = store.load();

        assertTrue(save.unlockedLevels().isEmpty(),
                "A new game has nothing unlocked until the game says which level is first");
        assertEquals(0, save.bestDiamonds(FIRST));
    }

    @Test
    void aSaveSurvivesARoundTrip(@TempDir File folder) {
        FileHandle file = new FileHandle(new File(folder, "game.save"));
        SaveStore store = new SaveStore(file);

        SaveData save = new SaveData();
        save.unlockFirstLevel(FIRST);
        save.unlock(SECOND);
        save.record(FIRST, 5, 8, 1200);
        save.record(SECOND, 3, 6, 900);
        store.save(save);

        SaveData loaded = store.load();

        assertTrue(loaded.isUnlocked(FIRST));
        assertTrue(loaded.isUnlocked(SECOND));
        assertEquals(5, loaded.bestDiamonds(FIRST));
        assertEquals(3, loaded.bestDiamonds(SECOND));
        assertEquals(1200, loaded.bestTicks(FIRST));
    }

    @Test
    void aSaveThatCannotBeReadIsAFreshOne(@TempDir File folder) throws Exception {
        File file = new File(folder, "game.save");
        java.nio.file.Files.write(file.toPath(),
                "this is not a save file at all".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        SaveStore store = new SaveStore(new FileHandle(file));

        SaveData save = store.load();

        assertTrue(save.unlockedLevels().isEmpty(),
                "A broken save should be treated as a new game, not a crash");
    }

    @Test
    void writingASaveLeavesNoTemporaryFileBehind(@TempDir File folder) {
        FileHandle file = new FileHandle(new File(folder, "game.save"));
        SaveStore store = new SaveStore(file);

        SaveData save = new SaveData();
        save.unlockFirstLevel(FIRST);
        save.record(FIRST, 4, 8, 600);
        store.save(save);

        File temporary = new File(folder, SaveStore.FILE_NAME + ".tmp");
        assertFalse(temporary.exists(),
                "The temporary file should have been moved into place");
        assertTrue(file.exists(), "The save file should exist after saving");
    }
}
