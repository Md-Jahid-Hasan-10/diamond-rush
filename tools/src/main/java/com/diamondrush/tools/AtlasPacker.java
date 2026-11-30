package com.diamondrush.tools;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.tools.texturepacker.TexturePacker;

import java.io.File;

/**
 * Packs the individual PNG sprites in {@code assets/tiles} into a single
 * texture atlas.
 *
 * <p>Why an atlas at all? Drawing many small textures from one big texture
 * means the GPU changes texture less often, which is much faster than
 * switching textures for every tile. It also means the whole game's art
 * loads as a single file.
 *
 * <p>Run it with:
 *
 * <pre>
 *   ./gradlew :tools:packAtlas
 * </pre>
 *
 * <p>This is a developer tool. It is never shipped to players, and the game
 * runs perfectly well without it - the {@code Assets} class falls back to its
 * procedural art when there is no atlas.
 */
public final class AtlasPacker {

    /** Where the individual sprites live. */
    private static final String INPUT_DIR = "assets/tiles";

    /** Where the packed atlas is written. */
    private static final String OUTPUT_FILE = "assets/atlases/tiles.atlas";

    /** The name of the page image that is produced. */
    private static final String PAGE_NAME = "tiles.png";

    private AtlasPacker() {
    }

    public static void main(String[] args) {
        File input = new File(INPUT_DIR);
        if (!input.isDirectory()) {
            System.out.println("No sprite folder at " + INPUT_DIR + " - nothing to pack.");
            System.out.println("The game uses its procedural art until you add some PNGs there.");
            return;
        }

        TexturePacker.Settings settings = new TexturePacker.Settings();
        // Filtering matters: Nearest keeps pixel art crisp, Linear makes the
        // procedural placeholder art look smooth. Use Nearest for real sprites.
        settings.filterMin = Texture.TextureFilter.Nearest;
        settings.filterMag = Texture.TextureFilter.Nearest;
        settings.pot = false;
        settings.combineSubdirectories = true;
        settings.flattenPaths = true;
        // A generous padding avoids colour bleeding between neighbouring
        // sprites when the GPU samples near the edge of a region.
        settings.paddingX = 4;
        settings.paddingY = 4;

        System.out.println("Packing sprites from " + INPUT_DIR + " into " + OUTPUT_FILE);
        TexturePacker.process(settings, INPUT_DIR, OUTPUT_FILE, PAGE_NAME);
        System.out.println("Done. Page texture: " + PAGE_NAME);
    }
}
