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

    @BeforeAll
    static void loadNatives() {
        // FileHandle reads the filesystem through native code.
        GdxNativesLoader.load();
    }

    @Test
    void aSaveThatHasNeverBeenWrittenIsAFreshOne(@TempDir File folder) {
        SaveStore store = new SaveStore(new FileHandle(new File(folder, "game.save")));

        SaveData save = store.load();

        assertEquals(1, save.unlockedLevels(),
                "A new game should have the first level unlocked");
        assertEquals(0, save.bestDiamonds(0));
    }

    @Test
    void aSaveSurvivesARoundTrip(@TempDir File folder) {
        FileHandle file = new FileHandle(new File(folder, "game.save"));
        SaveStore store = new SaveStore(file);

        SaveData save = new SaveData();
        save.record(0, 5, 8, 1200, true);
        save.record(1, 3, 6, 900, true);
        store.save(save);

        SaveData loaded = store.load();

        assertEquals(3, loaded.unlockedLevels(),
                "Two finished levels should have unlocked three");
        assertEquals(5, loaded.bestDiamonds(0));
        assertEquals(3, loaded.bestDiamonds(1));
        assertEquals(1200, loaded.bestTicks(0));
    }

    @Test
    void aSaveThatCannotBeReadIsAFreshOne(@TempDir File folder) throws Exception {
        File file = new File(folder, "game.save");
        java.nio.file.Files.write(file.toPath(),
                "this is not a save file at all".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        SaveStore store = new SaveStore(new FileHandle(file));

        SaveData save = store.load();

        assertEquals(1, save.unlockedLevels(),
                "A broken save should be treated as a new game, not a crash");
    }

    @Test
    void writingASaveLeavesNoTemporaryFileBehind(@TempDir File folder) {
        FileHandle file = new FileHandle(new File(folder, "game.save"));
        SaveStore store = new SaveStore(file);

        SaveData save = new SaveData();
        save.record(0, 4, 8, 600, true);
        store.save(save);

        File temporary = new File(folder, SaveStore.FILE_NAME + ".tmp");
        assertFalse(temporary.exists(),
                "The temporary file should have been moved into place");
        assertTrue(file.exists(), "The save file should exist after saving");
    }
}
