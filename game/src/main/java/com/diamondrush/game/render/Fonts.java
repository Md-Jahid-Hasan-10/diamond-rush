package com.diamondrush.game.render;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.GdxRuntimeException;

/**
 * Creates the game's fonts.
 *
 * <p>The font that ships inside libGDX is Arial at 15 pixels. It is small,
 * plain and makes any UI look unfinished. Instead we render real TrueType
 * fonts into {@link BitmapFont}s at startup, which means every Scene2D widget
 * works exactly as it would with a normal font - we just get much better
 * looking ones.
 *
 * <p>We load two fonts on purpose:
 * <ul>
 *   <li><b>title</b> - Press Start 2P, a pixel font. It sets the retro
 *       adventure tone and is used for the game title and headings.</li>
 *   <li><b>body</b> - Inter, a clean sans-serif. Pixel fonts are painful to
 *       read in long labels like a level description, so body text uses
 *       this instead.</li>
 * </ul>
 *
 * <p><b>Licences:</b> both fonts are SIL Open Font License 1.1, which allows
 * bundling and commercial use. The licence texts live next to the fonts in
 * {@code assets/fonts/} and are summarised in {@code CREDITS.md}.
 */
public final class Fonts {

    /** Pixel font, used for the title and headings. */
    public static final String TITLE_PATH = "fonts/press-start-2p.ttf";

    /** Clean sans-serif, used for body text and numbers. */
    public static final String BODY_PATH = "fonts/inter.ttf";

    private Fonts() {
    }

    /** The pixel font, for titles and headings. */
    public static BitmapFont title(int size) {
        return create(TITLE_PATH, size, true);
    }

    /** The clean sans-serif, for body text and numbers. */
    public static BitmapFont body(int size) {
        return create(BODY_PATH, size, false);
    }

    private static BitmapFont create(String path, int size, boolean pixelPerfect) {
        FileHandle file = com.diamondrush.game.GameAssets.file(path);
        if (!file.exists()) {
            throw new GdxRuntimeException(
                    "Font not found at " + path + ". It should be in the assets folder.");
        }
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(file);
        try {
            FreeTypeFontParameter parameter = new FreeTypeFontParameter();
            parameter.size = size;
            // `incremental` lets us change the size later without reloading.
            parameter.incremental = true;
            parameter.kerning = true;
            parameter.flip = true;
            parameter.hinting = pixelPerfect
                    ? FreeTypeFontGenerator.Hinting.Medium
                    : FreeTypeFontGenerator.Hinting.Slight;
            parameter.minFilter = Texture.TextureFilter.Linear;
            parameter.magFilter = Texture.TextureFilter.Linear;

            BitmapFont font = generator.generateFont(parameter);
            font.setUseIntegerPositions(false);
            return font;
        } finally {
            generator.dispose();
        }
    }
}
