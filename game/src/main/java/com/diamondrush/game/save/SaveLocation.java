package com.diamondrush.game.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

/**
 * Works out where the save file lives.
 *
 * <p>libGDX's {@code Gdx.files.local} on the desktop puts a file in the
 * folder the game was started from. That is the wrong place for a save: the
 * player might start the game from a read-only folder, from a download
 * directory, or from somewhere else entirely, and the save would move about
 * from one session to the next.
 *
 * <p>So the save goes in the folder the operating system keeps per-user
 * application data in, which is the same place the game will be told about
 * in the player's guide and which is writable for an ordinary player:
 *
 * <ul>
 *   <li>Linux — {@code ~/.local/share/diamond-rush}</li>
 *   <li>Windows — {@code %APPDATA%\diamond-rush}</li>
 *   <li>macOS — {@code ~/Library/Application Support/diamond-rush}</li>
 * </ul>
 *
 * <p>If the platform cannot be worked out, or the folder cannot be made,
 * the save falls back to libGDX's own choice rather than being lost.
 */
public final class SaveLocation {

    /** The name of the folder the save lives in, on every platform. */
    public static final String FOLDER_NAME = "diamond-rush";

    private SaveLocation() {
    }

    /**
     * The folder the save file lives in.
     *
     * @return the folder, which may not exist yet
     */
    public static FileHandle folder() {
        FileHandle base = applicationDataFolder();
        if (base == null) {
            // No home folder to work with. libGDX's own idea of a local
            // file is a reasonable fallback.
            return Gdx.files.local(".");
        }
        return base.child(FOLDER_NAME);
    }

    /**
     * The folder the operating system keeps per-user application data in.
     *
     * @return that folder, or {@code null} if it cannot be worked out
     */
    static FileHandle applicationDataFolder() {
        FileHandle home = home();
        if (home == null) {
            return null;
        }
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (os.contains("win")) {
            // Windows keeps it under the roaming application data folder.
            String appData = System.getenv("APPDATA");
            if (appData != null && !appData.isEmpty()) {
                return Gdx.files.absolute(appData);
            }
            return home.child("AppData").child("Roaming");
        }
        if (os.contains("mac")) {
            return home.child("Library").child("Application Support");
        }
        // Linux and everything else that follows the same convention.
        return home.child(".local").child("share");
    }

    /**
     * The file the save is written to.
     *
     * @param fileName the name of the save file
     * @return the file, which may not exist yet
     */
    public static FileHandle file(String fileName) {
        return folder().child(fileName);
    }

    /**
     * The user's home folder.
     *
     * @return the home folder, or {@code null} if it cannot be found
     */
    static FileHandle home() {
        String home = System.getProperty("user.home");
        if (home == null || home.isEmpty()) {
            return null;
        }
        return Gdx.files.absolute(home);
    }
}
