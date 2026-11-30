package com.diamondrush.game.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the palette.
 *
 * <p>These run without a graphics context because they only deal with
 * arithmetic on colour values.
 */
class PaletteTest {

    @Test
    void toColorSplitsChannelsCorrectly() {
        com.badlogic.gdx.graphics.Color c = Palette.toColor(0xFF4FD6E8);

        assertEquals(1f, c.a, 0.001f);
        assertEquals(0x4F / 255f, c.r, 0.001f);
        assertEquals(0xD6 / 255f, c.g, 0.001f);
        assertEquals(0xE8 / 255f, c.b, 0.001f);
    }

    @Test
    void blendReturnsEndpointsExactly() {
        int from = Palette.STONE;
        int to = Palette.STONE_DARK;

        assertEquals(from, Palette.blend(from, to, 0f));
        assertEquals(to, Palette.blend(from, to, 1f));
    }

    @Test
    void blendInterpolatesEachChannel() {
        int from = 0xFF000000;
        int to = 0xFFFFFFFF;
        int mid = Palette.blend(from, to, 0.5f);

        // 127.5 truncates down to 127 in each colour channel.
        assertEquals(127, (mid >> 16) & 0xFF);
        assertEquals(127, (mid >> 8) & 0xFF);
        assertEquals(127, mid & 0xFF);
        // Alpha must not be interpolated away.
        assertEquals(0xFF, (mid >>> 24) & 0xFF);
    }

    @Test
    void blendClampsOutOfRangeFactors() {
        int from = 0xFF000000;
        int to = 0xFFFFFFFF;

        assertEquals(from, Palette.blend(from, to, -1f));
        assertEquals(to, Palette.blend(from, to, 2f));
    }

    @Test
    void shadeBrightensAndDarkens() {
        int brighter = Palette.shade(Palette.STONE, 1.5f);
        int darker = Palette.shade(Palette.STONE, 0.5f);

        assertTrue(brighter > Palette.STONE, "1.5x should be brighter");
        assertTrue(darker < Palette.STONE, "0.5x should be darker");
        // Alpha must be preserved.
        assertEquals(0xFF, (brighter >>> 24) & 0xFF);
        assertEquals(0xFF, (darker >>> 24) & 0xFF);
    }

    @Test
    void shadeNeverExceedsByteRange() {
        int result = Palette.shade(0xFFFFFFFF, 4f);

        assertEquals(0xFF, (result >> 16) & 0xFF);
        assertEquals(0xFF, (result >> 8) & 0xFF);
        assertEquals(0xFF, result & 0xFF);
    }
}
