package com.diamondrush.game.save;

import com.badlogic.gdx.files.FileHandle;
import com.diamondrush.core.save.SaveData;

/**
 * Reads and writes the save file.
 *
 * <p>The save lives in the game's own folder in the operating system's
 * per-user application data area. That is the right place for it: the game
 * can find it without being told where to look, it is not part of the
 * installed game files, and it is still there when the player moves the
 * game itself somewhere else.
 *
 * <p>Reading and writing are both forgiving. A save that cannot be read is
 * treated as a new game rather than as a crash, and a save that cannot be
 * written is dropped silently. Neither should ever stop the player playing.
 */
public final class SaveStore {

    /** The name of the save file. */
    public static final String FILE_NAME = "diamondrush.save";

    private final FileHandle file;

    /**
     * @param file where the save is kept
     */
    public SaveStore(FileHandle file) {
        this.file = file;
    }

    /** A store that keeps the save in the usual place. */
    public SaveStore() {
        this(SaveLocation.file(FILE_NAME));
    }

    /**
     * Reads the save.
     *
     * @return what the game remembers, or a fresh save if there is none
     */
    public SaveData load() {
        if (file == null || !file.exists()) {
            return new SaveData();
        }
        try {
            return SaveData.fromText(file.readString("UTF-8"));
        } catch (Exception e) {
            // A save that cannot be read is not worth crashing over. The
            // player starts again from the first level.
            return new SaveData();
        }
    }

    /**
     * Writes the save.
     *
     * <p>The file is written to a temporary name first and then moved into
     * place. If the game is killed halfway through the write, the old save
     * is still there rather than a half-written one.
     */
    public void save(SaveData data) {
        if (file == null) {
            return;
        }
        try {
            FileHandle parent = file.parent();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            FileHandle temporary = file.sibling(file.name() + ".tmp");
            temporary.writeString(data.toText(), false, "UTF-8");
            temporary.moveTo(file);
        } catch (Exception e) {
            // Losing a save is annoying but not fatal. The game carries on.
        }
    }
}
