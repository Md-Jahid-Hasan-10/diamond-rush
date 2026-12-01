package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the procedural art.
 *
 * <p>Painting happens on the CPU through {@link Pixmap}, so these tests need
 * no graphics context and no window. They catch the mistakes that are easy
 * to make when drawing shapes by hand: writing outside the texture bounds,
 * forgetting to fill the background, or painting an object the same colour
 * as the space behind it.
 *
 * <p>Run them with:
 *
 * <pre>
 *   ./gradlew :game:test
 * </pre>
 */
class ProceduralArtTest {

    @BeforeAll
    static void loadNatives() {
        // Pixmap is backed by native code (gdx2d). We need the natives loaded
        // even though we never open a window.
        GdxNativesLoader.load();
    }

    /**
     * Paints a texture with one of the procedural painters and returns it.
     *
     * <p>The painters are exposed through {@link Assets#painters()} so that
     * the test can check the pixels they produce without needing a GL
     * context.
     */
    private Pixmap painted(Assets.Painter painter) {
        Pixmap p = new Pixmap(Assets.TEXTURE_SIZE, Assets.TEXTURE_SIZE, Pixmap.Format.RGBA8888);
        painter.paint(p);
        return p;
    }

    @Test
    void stoneWallIsFullyPainted() {
        Pixmap p = painted(Assets.painters().paintStoneWall);

        // Every pixel must be opaque. A transparent hole would show the
        // background through the wall.
        for (int x = 0; x < Assets.TEXTURE_SIZE; x++) {
            for (int y = 0; y < Assets.TEXTURE_SIZE; y++) {
                assertEquals(0xFF, p.getPixel(x, y) >>> 24,
                        "Pixel (" + x + "," + y + ") is not opaque");
            }
        }
        p.dispose();
    }

    @Test
    void stoneWallHasBevelLightAndShadow() {
        Pixmap p = painted(Assets.painters().paintStoneWall);

        int topLeft = p.getPixel(2, 2);
        int bottomRight = p.getPixel(Assets.TEXTURE_SIZE - 3, 3);

        // The top-left edge catches the light, the bottom-right falls into
        // shadow. That contrast is what makes a flat rectangle look solid.
        assertNotEquals(topLeft, bottomRight,
                "The wall should be lighter at the top-left than the bottom-right");
        p.dispose();
    }

    @Test
    void floorIsDifferentFromWall() {
        Pixmap wall = painted(Assets.painters().paintStoneWall);
        Pixmap floor = painted(Assets.painters().paintStoneFloor);

        assertNotEquals(wall.getPixel(5, 5), floor.getPixel(5, 5),
                "The floor and the wall should not be the same colour");

        wall.dispose();
        floor.dispose();
    }

    @Test
    void diamondIsTranslucentOutsideTheGem() {
        Pixmap p = painted(Assets.painters().paintDiamond);

        // The corner should be empty so the diamond reads as a separate
        // object floating over the floor.
        assertEquals(0, p.getPixel(0, 0) >>> 24,
                "The corner of the diamond texture should be transparent");

        // The middle should be the gem colour.
        int centre = p.getPixel(Assets.TEXTURE_SIZE / 2, Assets.TEXTURE_SIZE / 2);
        assertEquals(0xFF, centre >>> 24, "The diamond itself should be opaque");

        p.dispose();
    }

    @Test
    void diamondHasFacetsNotOneFlatColour() {
        Pixmap p = painted(Assets.painters().paintDiamond);

        int centre = Assets.TEXTURE_SIZE / 2;
        // Sample the left and right extremes of the widest row. Both must be
        // inside the gem, and they must be different colours.
        int highlight = p.getPixel(centre - 24, centre);
        int shadow = p.getPixel(centre + 24, centre);

        assertNotEquals(0, highlight >>> 24, "The left sample should be on the gem");
        assertNotEquals(0, shadow >>> 24, "The right sample should be on the gem");
        assertNotEquals(highlight, shadow,
                "The diamond should have a light side and a dark side");
        p.dispose();
    }

    @Test
    void pitIsDark() {
        Pixmap p = painted(Assets.painters().paintPit);

        int centre = p.getPixel(Assets.TEXTURE_SIZE / 2, Assets.TEXTURE_SIZE / 2);
        int r = (centre >> 16) & 0xFF;
        int g = (centre >> 8) & 0xFF;
        int b = centre & 0xFF;

        assertTrue(r < 40 && g < 40 && b < 40,
                "A pit should be almost black, but was " + Integer.toHexString(centre));
        p.dispose();
    }

    @Test
    void aFilledPitIsLighterThanAnOpenOne() {
        Pixmap pit = painted(Assets.painters().paintPit);
        Pixmap filled = painted(Assets.painters().paintPitFilled);

        int centre = Assets.TEXTURE_SIZE / 2;
        // The rubble is heaped in the middle, so the middle of a filled pit
        // is stone rather than the black of a hole.
        int openColour = pit.getPixel(centre, centre);
        int filledColour = filled.getPixel(centre, centre);

        int openBrightness = (openColour >> 16 & 0xFF) + (openColour >> 8 & 0xFF) + (openColour & 0xFF);
        int filledBrightness = (filledColour >> 16 & 0xFF) + (filledColour >> 8 & 0xFF) + (filledColour & 0xFF);

        assertTrue(filledBrightness > openBrightness,
                "A filled pit should be lighter than an open one, but the rubble was "
                        + Integer.toHexString(filledColour) + " against "
                        + Integer.toHexString(openColour));

        pit.dispose();
        filled.dispose();
    }

    @Test
    void playerAndSnakeLookDifferent() {
        Pixmap player = painted(Assets.painters().paintPlayer);
        Pixmap snake = painted(Assets.painters().paintSnake);

        assertNotEquals(player.getPixel(32, 32), snake.getPixel(32, 32),
                "The player and the snake should not be the same colour");

        player.dispose();
        snake.dispose();
    }

    @Test
    void spikeWarningDiffersFromIdleSpike() {
        Pixmap idle = painted(Assets.painters().paintSpike);
        Pixmap warning = painted(Assets.painters().paintSpikeWarning);

        // The tips of the spikes are the part that changes, so check there.
        assertNotEquals(idle.getPixel(28, 30), warning.getPixel(28, 30),
                "The warning spike should look different from the idle spike");
        assertNotEquals(0, warning.getPixel(28, 30) >>> 24,
                "The warning flash should be on the spike tip");

        idle.dispose();
        warning.dispose();
    }

    @Test
    void checkpointChangesWhenActivated() {
        Pixmap inactive = painted(Assets.painters().paintCheckpoint);
        Pixmap active = painted(Assets.painters().paintCheckpointActive);

        assertNotEquals(inactive.getPixel(32, 38), active.getPixel(32, 38),
                "An activated checkpoint should look different from an inactive one");

        inactive.dispose();
        active.dispose();
    }

    @Test
    void theExitLooksLikeADoorway() {
        Pixmap exit = painted(Assets.painters().paintExit);

        // The doorway is a bright arch in the middle of the tile, and the
        // edges around it are dark. That contrast is what makes the exit
        // stand out from the floor it sits on.
        int centre = exit.getPixel(32, 32);
        int corner = exit.getPixel(2, 2);

        assertNotEquals(centre, corner,
                "The exit should not look the same as the empty space around it");
        assertNotEquals(0, centre >>> 24,
                "The doorway should be painted, not left transparent");

        exit.dispose();
    }

    @Test
    void theExitIsNotTheSameColourAsTheFloor() {
        Pixmap exit = painted(Assets.painters().paintExit);
        Pixmap floor = painted(Assets.painters().paintStoneFloor);

        assertNotEquals(exit.getPixel(32, 32), floor.getPixel(32, 32),
                "The exit should be a different colour from the floor");

        exit.dispose();
        floor.dispose();
    }

    @Test
    void aSealedExitLooksDifferentFromAnOpenOne() {
        Pixmap open = painted(Assets.painters().paintExit);
        Pixmap sealed = painted(Assets.painters().paintExitSealed);

        // The sealed exit has bars across it, so the middle of the doorway
        // is darker than it is when the way is clear.
        assertNotEquals(open.getPixel(32, 32), sealed.getPixel(32, 32),
                "A barred exit should not look the same as an open one");

        open.dispose();
        sealed.dispose();
    }

    @Test
    void theGuardianIsPaintedAndNotTransparent() {
        Pixmap boss = painted(Assets.painters().paintBoss);

        // The middle of the boss is solid stone. The corners are empty,
        // because the boss is a shape and not a square.
        assertEquals(0xFF, boss.getPixel(32, 32) >>> 24,
                "The middle of the Guardian should be opaque");
        assertEquals(0, boss.getPixel(0, 0) >>> 24,
                "The corner of the Guardian texture should be transparent");

        boss.dispose();
    }

    @Test
    void anOpenGuardianShowsItsGlowingCore() {
        Pixmap closed = painted(Assets.painters().paintBoss);
        Pixmap open = painted(Assets.painters().paintBossOpen);

        // The core sits in the seam down the middle of the boss. When the
        // Guardian opens, that seam glows, so the middle of the texture
        // changes colour.
        assertNotEquals(closed.getPixel(32, 32), open.getPixel(32, 32),
                "An open Guardian should look different from a closed one");

        // The core is the brightest thing on the boss, so it should be
        // brighter than the plates either side of it.
        int core = open.getPixel(32, 32);
        int plate = open.getPixel(12, 32);
        int coreBrightness = (core >> 16 & 0xFF) + (core >> 8 & 0xFF) + (core & 0xFF);
        int plateBrightness = (plate >> 16 & 0xFF) + (plate >> 8 & 0xFF) + (plate & 0xFF);
        assertTrue(coreBrightness > plateBrightness,
                "The core should glow brighter than the stone around it");

        closed.dispose();
        open.dispose();
    }
}
