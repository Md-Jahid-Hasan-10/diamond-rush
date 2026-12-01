package com.diamondrush.game.render;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * THE ONE PLACE WHERE ART IS LOADED.
 *
 * <p><b>The rule of this project:</b> no file other than this one may refer to
 * a texture file by name. Every renderer asks this class for art by a
 * <i>semantic</i> name - {@code assets.player()}, {@code assets.diamond()} -
 * and this class decides what that name looks like.
 *
 * <p>Right now art is <b>procedural</b>: textures are painted in code with
 * {@link Pixmap} when the game starts, so the project ships with zero image
 * files and still looks like a game instead of a wireframe.
 *
 * <p>Later, when you draw real sprites, you drop PNGs into {@code assets/},
 * pack them into an atlas with {@code ./gradlew :tools:packAtlas}, and change
 * <b>only this file</b> to prefer atlas regions over the procedural fallback.
 * The rest of the game never changes.
 *
 * <p>Because this class owns the textures, it must also dispose them. Call
 * {@link #dispose()} when the game closes.
 */
public final class Assets implements Disposable {

    /** Edge length in pixels of the generated square textures. */
    public static final int TEXTURE_SIZE = 64;

    /**
     * Where the packed sprite atlas lives, relative to the assets folder.
     * The atlas is optional - the game falls back to procedural art.
     */
    public static final String ATLAS_PATH = "atlases/tiles.atlas";

    /**
     * When true, art is looked up in the atlas first. Kept as a field so the
     * switch to real sprites is a one-line change plus the load call.
     */
    private boolean useAtlas = false;

    private final AssetManager manager = new AssetManager();

    /** Procedurally generated textures, keyed by the same names the atlas uses. */
    private final Map<String, Texture> generated = new HashMap<>();

    /** Atlas regions, once real art exists. */
    private final Map<String, TextureRegion> atlasRegions = new HashMap<>();

    // ---------------------------------------------------------------------
    // Public art accessors - use these from renderers
    // ---------------------------------------------------------------------

    public Texture stoneWall() {
        return art("stone", this::paintStoneWall);
    }

    public Texture stoneFloor() {
        return art("floor", this::paintStoneFloor);
    }

    public Texture crackedWall() {
        return art("cracked", this::paintCrackedWall);
    }

    public Texture pit() {
        return art("pit", this::paintPit);
    }

    /** The rubble that fills a pit once a boulder has been pushed into it. */
    public Texture pitFilled() {
        return art("pit_filled", this::paintPitFilled);
    }

    public Texture diamond() {
        return art("diamond", this::paintDiamond);
    }

    public Texture boulder() {
        return art("boulder", this::paintBoulder);
    }

    public Texture player() {
        return art("player", this::paintPlayer);
    }

    public Texture snake() {
        return art("snake", this::paintSnake);
    }

    public Texture key() {
        return art("key", this::paintKey);
    }

    public Texture door() {
        return art("door", this::paintDoor);
    }

    public Texture switchLever() {
        return art("switch", this::paintSwitch);
    }

    public Texture gate() {
        return art("gate", this::paintGate);
    }

    public Texture checkpoint() {
        return art("checkpoint", this::paintCheckpoint);
    }

    public Texture checkpointActive() {
        return art("checkpoint_active", this::paintCheckpointActive);
    }

    public Texture hammer() {
        return art("hammer", this::paintHammer);
    }

    public Texture spike() {
        return art("spike", this::paintSpike);
    }

    public Texture spikeWarning() {
        return art("spike_warning", this::paintSpikeWarning);
    }

    public Texture torch() {
        return art("torch", this::paintTorch);
    }

    public Texture exit() {
        return art("exit", this::paintExit);
    }

    /** The exit while it is shut, behind a boss that is still alive. */
    public Texture exitSealed() {
        return art("exit_sealed", this::paintExitSealed);
    }

    /** The boss with its stone plates shut. */
    public Texture boss() {
        return art("boss", this::paintBoss);
    }

    /** The boss with its plates open and its core showing. */
    public Texture bossOpen() {
        return art("boss_open", this::paintBossOpen);
    }

    /**
     * A 1x1 white texture. Cheap to use as the base of a {@link
     * com.badlogic.gdx.graphics.g2d.NinePatch} panel or button, which is how
     * the UI skin gets soft, stretched backgrounds with no image files.
     */
    public Texture solid(int argb) {
        String key = "solid:" + Integer.toHexString(argb);
        return generated.computeIfAbsent(key, k -> {
            Pixmap p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            p.setColor(argb);
            p.fill();
            Texture t = new Texture(p);
            p.dispose();
            return t;
        });
    }

    /** The asset manager, exposed for the (future) skin and font loading. */
    public AssetManager manager() {
        return manager;
    }

    /**
     * True when the game is using real hand-drawn art from an atlas rather
     * than the procedural placeholders.
     */
    public boolean usingAtlas() {
        return useAtlas;
    }

    /**
     * Loads the sprite atlas if one exists.
     *
     * <p>Call this once at startup, before anything asks for art. If the
     * atlas file is missing - which it will be until you draw some real
     * sprites - the game carries on with its procedural art and nothing
     * breaks.
     */
    public void loadAtlas() {
        com.badlogic.gdx.files.FileHandle file =
                com.diamondrush.game.GameAssets.file(ATLAS_PATH);
        if (!file.exists()) {
            return;
        }
        com.badlogic.gdx.graphics.g2d.TextureAtlas atlas =
                new com.badlogic.gdx.graphics.g2d.TextureAtlas(file);
        for (com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion region : atlas.getRegions()) {
            atlasRegions.put(region.name, region);
        }
        // Only switch over if the atlas actually provides some of our art.
        // Otherwise we would end up with blank tiles.
        useAtlas = !atlasRegions.isEmpty();
        atlas.dispose();
    }

    @Override
    public void dispose() {
        for (Texture t : generated.values()) {
            t.dispose();
        }
        generated.clear();
        atlasRegions.clear();
        manager.dispose();
    }

    // ---------------------------------------------------------------------
    // Resolution - atlas first, procedural fallback
    // ---------------------------------------------------------------------

    /**
     * Paints a texture. Public so the tests can call the painters directly
     * and read the pixels back without needing a graphics context.
     */
    public interface Painter {
        void paint(Pixmap p);
    }

    /**
     * The painters, exposed so they can be tested without a graphics context.
     *
     * <p>Painting happens on the CPU, so a test can call a painter directly
     * and read the pixels back. That is much better than testing through
     * {@link Texture}, which would need a real GL context.
     */
    public static final class Painters {
        public final Painter paintStoneWall;
        public final Painter paintStoneFloor;
        public final Painter paintCrackedWall;
        public final Painter paintPit;
        public final Painter paintPitFilled;
        public final Painter paintDiamond;
        public final Painter paintBoulder;
        public final Painter paintPlayer;
        public final Painter paintSnake;
        public final Painter paintKey;
        public final Painter paintDoor;
        public final Painter paintSwitch;
        public final Painter paintGate;
        public final Painter paintCheckpoint;
        public final Painter paintCheckpointActive;
        public final Painter paintHammer;
        public final Painter paintSpike;
        public final Painter paintSpikeWarning;
        public final Painter paintTorch;
        public final Painter paintExit;
        public final Painter paintExitSealed;
        public final Painter paintBoss;
        public final Painter paintBossOpen;

        private Painters(Assets assets) {
            paintStoneWall = assets::paintStoneWall;
            paintStoneFloor = assets::paintStoneFloor;
            paintCrackedWall = assets::paintCrackedWall;
            paintPit = assets::paintPit;
            paintPitFilled = assets::paintPitFilled;
            paintDiamond = assets::paintDiamond;
            paintBoulder = assets::paintBoulder;
            paintPlayer = assets::paintPlayer;
            paintSnake = assets::paintSnake;
            paintKey = assets::paintKey;
            paintDoor = assets::paintDoor;
            paintSwitch = assets::paintSwitch;
            paintGate = assets::paintGate;
            paintCheckpoint = assets::paintCheckpoint;
            paintCheckpointActive = assets::paintCheckpointActive;
            paintHammer = assets::paintHammer;
            paintSpike = assets::paintSpike;
            paintSpikeWarning = assets::paintSpikeWarning;
            paintTorch = assets::paintTorch;
            paintExit = assets::paintExit;
            paintExitSealed = assets::paintExitSealed;
            paintBoss = assets::paintBoss;
            paintBossOpen = assets::paintBossOpen;
        }
    }

    /**
     * The painters, for testing. They are stateless, so one shared instance
     * is enough.
     */
    public static Painters painters() {
        return PaintersHolder.INSTANCE;
    }

    private static final class PaintersHolder {
        static final Painters INSTANCE = new Painters(new Assets());
    }

    /**
     * Returns the art for a semantic name.
     *
     * <p>When a real atlas is present the region is returned instead of a
     * generated texture, so dropping in hand-drawn sprites requires no other
     * change in the codebase.
     */
    private Texture art(String name, Painter painter) {
        if (useAtlas) {
            TextureRegion region = atlasRegions.get(name);
            if (region != null) {
                return region.getTexture();
            }
        }
        return generated.computeIfAbsent(name, k -> {
            Pixmap p = new Pixmap(TEXTURE_SIZE, TEXTURE_SIZE, Pixmap.Format.RGBA8888);
            painter.paint(p);
            Texture t = new Texture(p);
            t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            p.dispose();
            return t;
        });
    }

    /**
     * Returns the art for a semantic name as a region.
     *
     * <p>Prefer this over {@link #art} when drawing, because a region knows
     * its own size and can be positioned precisely.
     */
    public TextureRegion region(String name, Painter painter) {
        TextureRegion atlasRegion = atlasRegions.get(name);
        if (atlasRegion != null) {
            return atlasRegion;
        }
        return new TextureRegion(art(name, painter));
    }

    // ---------------------------------------------------------------------
    // Procedural painters
    //
    // Each painter paints a square texture that reads as a real object at
    // gameplay size. The trick is fake lighting: a lighter top-left edge and a
    // darker bottom-right edge make a flat shape look solid.
    // ---------------------------------------------------------------------

    private void paintStoneWall(Pixmap p) {
        int s = TEXTURE_SIZE;
        // Base vertical gradient: lighter at the top, darker at the bottom.
        for (int y = 0; y < s; y++) {
            int c = Palette.blend(Palette.STONE_LIGHT, Palette.STONE_DARK, y / (float) s);
            p.setColor(c);
            p.drawLine(0, y, s, y);
        }
        // Bevel: dark on the right and bottom, light on the left and top.
        p.setColor(Palette.shade(Palette.STONE_DARK, 0.7f));
        p.drawLine(s - 1, 0, s - 1, s);
        p.drawLine(0, 0, s, 0);
        p.setColor(Palette.shade(Palette.STONE_LIGHT, 1.25f));
        p.drawLine(0, s - 1, s, s - 1);
        // Deterministic speckles so the rock looks carved, not like TV static.
        RandomNoise speckles = new RandomNoise(0x5EEDBEEF);
        for (int i = 0; i < 40; i++) {
            int x = speckles.nextInt(s);
            int y = speckles.nextInt(s);
            boolean darker = speckles.nextBoolean();
            p.setColor(darker
                    ? Palette.shade(Palette.STONE_DARK, 0.9f)
                    : Palette.shade(Palette.STONE_LIGHT, 1.1f));
            p.fillRectangle(x, y, 2, 2);
        }
    }

    private void paintStoneFloor(Pixmap p) {
        int s = TEXTURE_SIZE;
        for (int y = 0; y < s; y++) {
            int c = Palette.blend(Palette.FLOOR_LIGHT, Palette.FLOOR, y / (float) s);
            p.setColor(c);
            p.drawLine(0, y, s, y);
        }
        // A subtle seam in the middle hints at individual flagstones without
        // drawing a hard grid that would fight with the camera.
        p.setColor(Palette.shade(Palette.FLOOR, 0.85f));
        p.drawLine(s / 2, 0, s / 2, s);
        p.drawLine(0, s / 2, s, s / 2);
        RandomNoise speckles = new RandomNoise(0xC0FFEE01);
        for (int i = 0; i < 18; i++) {
            p.setColor(Palette.shade(Palette.FLOOR_LIGHT, 1.12f));
            p.fillRectangle(speckles.nextInt(s), speckles.nextInt(s), 2, 2);
        }
    }

    private void paintCrackedWall(Pixmap p) {
        paintStoneWall(p);
        // A few dark fracture lines across the face.
        p.setColor(Palette.CRACK_LINE);
        RandomNoise n = new RandomNoise(0xC0FFEE02);
        for (int i = 0; i < 3; i++) {
            int x = n.nextInt(s());
            int y = n.nextInt(s());
            int length = 10 + n.nextInt(14);
            for (int step = 0; step < length; step++) {
                p.drawPixel(x + step / 2, y + step / 3);
            }
        }
    }

    private void paintPit(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(Palette.PIT);
        p.fill();
        // A slightly lighter rim at the top edge sells the idea of a hole.
        p.setColor(Palette.shade(Palette.STONE_DARK, 0.8f));
        p.drawLine(0, s - 1, s, s - 1);
        p.drawLine(0, 0, s, 0);
    }

    private void paintPitFilled(Pixmap p) {
        int s = TEXTURE_SIZE;
        // The floor of a pit, with rubble heaped in the middle. The stones
        // are lit from the top-left so the heap reads as a mound rather than
        // a flat scatter.
        p.setColor(Palette.shade(Palette.PIT, 1.5f));
        p.fill();

        RandomNoise n = new RandomNoise(0xB0B1ED01);
        for (int i = 0; i < 26; i++) {
            int x = 4 + n.nextInt(s - 10);
            int y = 4 + n.nextInt(s - 10);
            int size = 3 + n.nextInt(4);
            boolean lit = n.nextBoolean();
            p.setColor(lit
                    ? Palette.shade(Palette.STONE, 1.15f)
                    : Palette.shade(Palette.STONE_DARK, 1.1f));
            p.fillRectangle(x, y, size, size);
        }

        // A darker rim at the edges, so the repaired floor still reads as
        // having been a hole.
        p.setColor(Palette.shade(Palette.PIT, 1.2f));
        p.drawLine(0, 0, s, 0);
        p.drawLine(0, 0, 0, s);
    }

    private void paintDiamond(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        int cx = s / 2;
        int cy = s / 2;
        int r = s / 2 - 4;
        // A rhombus, drawn as horizontal spans so the shape is exact.
        for (int y = -r; y <= r; y++) {
            int halfWidth = r - Math.abs(y);
            if (halfWidth <= 0) {
                continue;
            }
            // Three tone bands: light on the left, mid in the middle, dark on
            // the right. That single trick makes a flat diamond look faceted.
            //
            // The band edges are pinned to the centre rather than being a
            // fraction of the width. On the narrow rows near the top and
            // bottom a fractional split can put both edges in the same band,
            // which would leave those rows a single flat colour.
            int lightEnd = cx;
            int midEnd = cx + Math.max(1, halfWidth / 2);
            p.setColor(Palette.DIAMOND_LIGHT);
            p.drawLine(cx - halfWidth, y + cy, lightEnd, y + cy);
            p.setColor(Palette.DIAMOND);
            p.drawLine(lightEnd, y + cy, midEnd, y + cy);
            p.setColor(Palette.DIAMOND_DARK);
            p.drawLine(midEnd, y + cy, cx + halfWidth, y + cy);
        }
        // A small specular highlight near the top-left facet.
        p.setColor(0xFFFFFFFF);
        p.fillCircle(cx - r / 3, cy + r / 3, 2);
    }

    private void paintBoulder(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        int cx = s / 2;
        int cy = s / 2;
        int r = s / 2 - 3;
        // A circle, split into light and shadow halves.
        for (int y = -r; y <= r; y++) {
            int halfWidth = (int) Math.sqrt(Math.max(0, r * r - y * y));
            if (halfWidth <= 0) {
                continue;
            }
            p.setColor(Palette.BOULDER);
            p.drawLine(cx - halfWidth, y + cy, cx, y + cy);
            p.setColor(Palette.BOULDER_DARK);
            p.drawLine(cx, y + cy, cx + halfWidth, y + cy);
        }
        // A lighter arc on the top-left: the fake "light source".
        p.setColor(Palette.BOULDER_LIGHT);
        for (int i = 0; i < 40; i++) {
            double angle = Math.PI * 0.75 + (i / 40.0) * Math.PI * 0.9;
            int x = cx + (int) (Math.cos(angle) * (r - 3));
            int y = cy + (int) (Math.sin(angle) * (r - 3));
            p.drawPixel(x, y);
        }
    }

    private void paintPlayer(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        int cx = s / 2;
        int cy = s / 2;
        int r = s / 2 - 4;
        // Rounded body with vertical shading.
        for (int y = -r; y <= r; y++) {
            int halfWidth = (int) Math.sqrt(Math.max(0, r * r - y * y));
            if (halfWidth <= 0) {
                continue;
            }
            p.setColor(Palette.blend(Palette.PLAYER_LIGHT, Palette.PLAYER_DARK,
                    (y + r) / (2f * r)));
            p.drawLine(cx - halfWidth, y + cy, cx + halfWidth, y + cy);
        }
        // A small nub at the top marks the direction the player faces.
        p.setColor(Palette.PLAYER_LIGHT);
        p.fillCircle(cx, cy + r - 2, 4);
    }

    private void paintSnake(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        int cx = s / 2;
        int cy = s / 2;
        int r = s / 2 - 4;
        for (int y = -r; y <= r; y++) {
            int halfWidth = (int) Math.sqrt(Math.max(0, r * r - y * y));
            if (halfWidth <= 0) {
                continue;
            }
            p.setColor(Palette.blend(Palette.SNAKE_LIGHT, Palette.SNAKE_DARK,
                    (y + r) / (2f * r)));
            p.drawLine(cx - halfWidth, y + cy, cx + halfWidth, y + cy);
        }
        // Two eyes make it instantly readable as a creature.
        p.setColor(0xFFFFFFFF);
        p.fillCircle(cx - 6, cy + 6, 3);
        p.fillCircle(cx + 6, cy + 6, 3);
        p.setColor(0xFF1A1A1A);
        p.fillCircle(cx - 6, cy + 6, 1);
        p.fillCircle(cx + 6, cy + 6, 1);
    }

    private void paintKey(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        p.setColor(Palette.TEXT_GOLD);
        // Ring.
        for (int a = 0; a < 360; a += 3) {
            double rad = Math.toRadians(a);
            p.drawPixel((int) (14 + Math.cos(rad) * 9), (int) (s / 2 + Math.sin(rad) * 9));
        }
        // Shaft and teeth.
        p.drawLine(23, s / 2, 52, s / 2);
        p.drawLine(46, s / 2, 46, s / 2 + 7);
        p.drawLine(52, s / 2, 52, s / 2 + 5);
    }

    private void paintDoor(Pixmap p) {
        int s = TEXTURE_SIZE;
        for (int y = 0; y < s; y++) {
            int c = Palette.blend(Palette.shade(Palette.PLAYER_DARK, 1.1f),
                    Palette.shade(Palette.PLAYER_DARK, 0.7f), y / (float) s);
            p.setColor(c);
            p.drawLine(0, y, s, y);
        }
        // Plank lines.
        p.setColor(Palette.shade(Palette.PLAYER_DARK, 0.5f));
        p.drawLine(s / 3, 0, s / 3, s);
        p.drawLine(2 * s / 3, 0, 2 * s / 3, s);
        // A brass lock plate.
        p.setColor(Palette.TEXT_GOLD);
        p.fillCircle(s / 2, s / 2, 7);
        p.setColor(Palette.PIT);
        p.fillCircle(s / 2, s / 2, 3);
    }

    private void paintSwitch(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        // Base plate.
        p.setColor(Palette.STONE_LIGHT);
        p.fillRectangle(8, 8, s - 16, s - 16);
        p.setColor(Palette.STONE_DARK);
        p.drawRectangle(8, 8, s - 16, s - 16);
        // Lever.
        p.setColor(Palette.HAMMER_HANDLE);
        p.drawLine(s / 2, s / 2, s / 2 + 10, s / 2 + 12);
        p.setColor(Palette.ACCENT);
        p.fillCircle(s / 2 + 11, s / 2 + 13, 5);
    }

    private void paintGate(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        // Vertical bars with a stone frame.
        p.setColor(Palette.STONE_LIGHT);
        for (int x = 2; x < s; x += 12) {
            p.fillRectangle(x, 4, 5, s - 8);
        }
        p.setColor(Palette.STONE_DARK);
        p.fillRectangle(0, 0, s, 5);
        p.fillRectangle(0, s - 5, s, 5);
    }

    private void paintCheckpoint(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        // An unlit brazier: cold stone, no flame.
        p.setColor(Palette.STONE);
        p.fillRectangle(s / 2 - 10, 10, 20, s - 22);
        p.setColor(Palette.STONE_LIGHT);
        p.fillRectangle(s / 2 - 13, 6, 26, 8);
        p.setColor(Palette.STONE_DARK);
        p.fillRectangle(s / 2 - 13, 6, 26, 2);
    }

    private void paintCheckpointActive(Pixmap p) {
        paintCheckpoint(p);
        // The same brazier, but lit.
        int s = TEXTURE_SIZE;
        p.setColor(Palette.TORCH);
        p.fillCircle(s / 2, s / 2 + 6, 10);
        p.setColor(Palette.TORCH_CORE);
        p.fillCircle(s / 2, s / 2 + 6, 5);
    }

    private void paintHammer(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        // Wooden handle, diagonal.
        p.setColor(Palette.HAMMER_HANDLE);
        for (int i = 0; i < 40; i++) {
            p.drawPixel(12 + i / 2, 12 + i / 2);
        }
        // Metal head.
        p.setColor(Palette.HAMMER);
        p.fillRectangle(s - 26, s - 30, 22, 12);
        p.setColor(Palette.shade(Palette.HAMMER, 1.3f));
        p.fillRectangle(s - 26, s - 30, 22, 4);
        p.setColor(Palette.shade(Palette.HAMMER, 0.6f));
        p.fillRectangle(s - 26, s - 22, 22, 4);
    }

    private void paintSpike(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        // Three metal points rising from the floor.
        p.setColor(Palette.SPIKE);
        for (int i = 0; i < 3; i++) {
            int x = 8 + i * 20;
            for (int y = 0; y < 34; y++) {
                int halfWidth = Math.max(0, 7 - y / 5);
                p.drawLine(x - halfWidth, y, x + halfWidth, y);
            }
        }
        p.setColor(Palette.SPIKE_DARK);
        p.fillRectangle(4, 0, s - 8, 5);
    }

    private void paintSpikeWarning(Pixmap p) {
        paintSpike(p);
        // A yellow flash over the tips of the points: the spike is about to
        // fire. The flash follows the taper of each spike so it reads as the
        // metal glowing, not as a yellow rectangle pasted on top.
        p.setColor(Palette.SPIKE_WARNING);
        for (int i = 0; i < 3; i++) {
            int x = 8 + i * 20;
            for (int y = 26; y < 34; y++) {
                int halfWidth = Math.max(0, 7 - y / 5);
                p.drawLine(x - halfWidth, y, x + halfWidth, y);
            }
        }
    }

    private void paintTorch(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();
        // Bracket.
        p.setColor(Palette.HAMMER_HANDLE);
        p.fillRectangle(s / 2 - 4, 0, 8, 26);
        // Flame: three nested teardrops.
        p.setColor(Palette.TORCH);
        for (int y = 0; y < 30; y++) {
            int halfWidth = (int) (Math.sin(y / 30f * Math.PI) * 13);
            p.drawLine(s / 2 - halfWidth, y + 26, s / 2 + halfWidth, y + 26);
        }
        p.setColor(Palette.TORCH_CORE);
        for (int y = 0; y < 18; y++) {
            int halfWidth = (int) (Math.sin(y / 18f * Math.PI) * 7);
            p.drawLine(s / 2 - halfWidth, y + 30, s / 2 + halfWidth, y + 30);
        }
    }

    private void paintExit(Pixmap p) {
        int s = TEXTURE_SIZE;
        // A glowing doorway.
        p.setColor(Palette.ACCENT);
        p.fillRectangle(s / 2 - 14, 4, 28, s - 4);
        p.setColor(Palette.DIAMOND_LIGHT);
        p.fillRectangle(s / 2 - 9, 10, 18, s - 10);
        p.setColor(Palette.ACCENT);
        p.fillRectangle(s / 2 - 5, 18, 10, s - 18);
    }

    private static int s() {
        return TEXTURE_SIZE;
    }

    /**
     * Paints the exit while it is shut.
     *
     * <p>The doorway is still there, but it is dark and there are bars across
     * it. The player can see where the way out is, and can see that it is
     * not open yet.
     */
    private void paintExitSealed(Pixmap p) {
        int s = TEXTURE_SIZE;
        // The doorway itself, but dark.
        p.setColor(Palette.shade(Palette.ACCENT, 0.35f));
        p.fillRectangle(s / 2 - 14, 4, 28, s - 4);
        p.setColor(Palette.shade(Palette.ACCENT, 0.55f));
        p.fillRectangle(s / 2 - 9, 10, 18, s - 10);
        p.setColor(Palette.shade(Palette.ACCENT, 0.3f));
        p.fillRectangle(s / 2 - 5, 18, 10, s - 18);

        // Bars across it. The boss is still alive, so the way out is barred.
        p.setColor(Palette.STONE_LIGHT);
        for (int x = s / 2 - 12; x <= s / 2 + 12; x += 8) {
            p.fillRectangle(x, 4, 3, s - 4);
        }
        // A dark band across the middle of the bars, so they read as a
        // barrier rather than as part of the doorway.
        p.setColor(Palette.shade(Palette.STONE_DARK, 0.8f));
        p.fillRectangle(s / 2 - 14, s / 2 - 3, 28, 6);
    }

    /**
     * Paints the Guardian with its stone plates shut.
     *
     * <p>The boss is drawn as a heavy blocky shape with a vertical seam down
     * the middle. The seam is the plates: closed, it is a dark crack. That
     * crack is what tells the player where the core will appear, so they
     * know which side of the boss to stand on.
     */
    private void paintBoss(Pixmap p) {
        int s = TEXTURE_SIZE;
        p.setColor(0);
        p.fill();

        int cx = s / 2;
        int cy = s / 2;
        int r = s / 2 - 2;

        // The body: a wide, flat-topped arch, like a slab of rock. It is
        // wider than it is tall so it reads as something squat and heavy.
        for (int y = -r; y <= r; y++) {
            int halfWidth;
            if (y > r * 0.35f) {
                // The top is flat, with slightly rounded shoulders.
                halfWidth = r;
            } else {
                double t = (y - r * 0.35f) / (r * 1.35f);
                halfWidth = (int) (r * (0.78 + 0.22 * Math.cos(t * Math.PI / 2)));
            }
            if (halfWidth <= 0) {
                continue;
            }
            p.setColor(Palette.blend(Palette.BOSS_LIGHT, Palette.BOSS_DARK,
                    (y + r) / (2f * r)));
            p.drawLine(cx - halfWidth, y + cy, cx + halfWidth, y + cy);
        }

        // A bright rim along the top-left edge: the fake light source, and
        // the thing that makes the boss look like solid stone rather than a
        // flat silhouette.
        p.setColor(Palette.shade(Palette.BOSS_LIGHT, 1.25f));
        for (int i = 0; i < 30; i++) {
            int x = cx - r + i;
            p.drawPixel(x, cy + r - 2);
        }
        p.drawLine(cx - r, cy - (int) (r * 0.2f), cx - r, cy + r);

        // The seam between the plates. It is dark, because it is a gap in
        // the stone.
        p.setColor(Palette.BOSS_DARK);
        p.drawLine(cx, cy - r + 4, cx, cy + r - 2);

        // Two dark eye slits, so the boss has a front. The player has to
        // work out which way it is facing, because that is where they have
        // to stand.
        p.setColor(0xFF171320);
        p.fillRectangle(cx - 13, cy + 8, 8, 4);
        p.fillRectangle(cx + 5, cy + 8, 8, 4);
    }

    /**
     * Paints the Guardian with its plates open.
     *
     * <p>The same shape, but the seam has widened into a glowing gap with
     * the core showing through. The core is the brightest thing in the
     * game, so the player cannot miss the moment it opens.
     */
    private void paintBossOpen(Pixmap p) {
        paintBoss(p);

        int s = TEXTURE_SIZE;
        int cx = s / 2;
        int cy = s / 2;
        int r = s / 2 - 2;

        // The gap between the plates, glowing from within.
        p.setColor(Palette.BOSS_CORE);
        p.fillRectangle(cx - 7, cy - r + 8, 14, (r - 6) * 2);
        p.setColor(Palette.BOSS_CORE_LIGHT);
        p.fillRectangle(cx - 4, cy - r + 12, 8, (r - 8) * 2);

        // The plates are thrown back a little, so the opening reads as a
        // change rather than just a brighter seam.
        p.setColor(Palette.shade(Palette.BOSS_DARK, 0.8f));
        p.drawLine(cx - 8, cy - r + 6, cx - 8, cy + r - 2);
        p.drawLine(cx + 8, cy - r + 6, cx + 8, cy + r - 2);
    }

    /**
     * A tiny deterministic random number generator.
     *
     * <p>We use this instead of {@link java.util.Random} so the generated
     * textures are byte-for-byte identical on every run and every machine.
     * That means the game always looks the same, and screenshots taken today
     * still match the game next month.
     */
    private static final class RandomNoise {
        private int state;

        RandomNoise(int seed) {
            this.state = seed;
        }

        int nextInt(int bound) {
            // xorshift32 - small, fast and good enough for texture speckles.
            state ^= state << 13;
            state ^= state >>> 17;
            state ^= state << 5;
            return Math.floorMod(state, bound);
        }

        boolean nextBoolean() {
            return (nextInt(2) == 0);
        }
    }
}
