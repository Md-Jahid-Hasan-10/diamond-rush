package com.diamondrush.game.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Player;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.StageGeometry;
import com.diamondrush.core.model.Tile;
import com.diamondrush.game.input.InputRouter;
import com.diamondrush.game.render.Assets;
import com.diamondrush.game.render.CameraRig;
import com.diamondrush.game.render.Palette;
import com.diamondrush.game.render.TileRenderer;

import java.util.List;
import java.util.Map;

/**
 * The screen where the game is actually played.
 *
 * <p>Two ideas do most of the work here.
 *
 * <p><b>The rules run on a fixed tick.</b> Every {@link GameConfig#TICK_SECONDS}
 * seconds the world advances by one tick, no matter how fast the computer
 * is. The renderer then draws the world <i>between</i> ticks, interpolating
 * the player's position. That is why the player slides smoothly from one tile
 * to the next instead of hopping.
 *
 * <p><b>The camera is separate from the UI.</b> The world is drawn through
 * its own camera and its own viewport, so the camera can shake without
 * wobbling the menu or the HUD.
 */
public class GameScreen implements Screen {

    /** The stage used for the grid: two rooms joined by a stone wall. */
    private static Grid sampleStage() {
        List<String> rows = List.of(
                "####################",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "#........#.........#",
                "####################");
        Map<Character, Tile> legend = Map.of('#', Tile.WALL, '.', Tile.FLOOR);
        return new Grid(rows, legend);
    }

    private final ScreenManager manager;
    private final Assets assets;

    /** The world camera and its viewport. */
    private final Camera camera;
    private final Viewport worldViewport;
    private final CameraRig cameraRig;

    /** The UI stage. It uses the shared stage so the HUD matches the menu. */
    private final Stage uiStage;

    private final SpriteBatch batch;
    private final TileRenderer tileRenderer;

    private final Grid grid;
    private final StageGeometry geometry;
    private final Player player;
    private final InputRouter input = new InputRouter();

    /** The direction the player asked for, consumed on the next tick. */
    private Direction queuedMove;

    /** Time left in the current tick, used to work out the interpolation. */
    private float accumulator;

    public GameScreen(ScreenManager manager) {
        this.manager = manager;
        this.assets = manager.game().assets();
        this.batch = new SpriteBatch();
        this.tileRenderer = new TileRenderer(assets, GameConfig.TILE_SIZE);

        grid = sampleStage();
        geometry = StageGeometry.of(grid, GameConfig.TILE_SIZE);
        player = new Player(new Pos(2, 9));

        // The world camera gets its own viewport, so shaking it never moves
        // the HUD. The viewport matches the stage exactly.
        worldViewport = new FitViewport(geometry.worldWidth(), geometry.worldHeight());
        camera = worldViewport.getCamera();
        cameraRig = new CameraRig(camera, GameConfig.TILE_SIZE);
        cameraRig.setStageSize(grid.width(), grid.height());
        cameraRig.setViewSize(worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
        camera.position.set(playerWorldX(0f), playerWorldY(0f), 0f);
        cameraRig.applyAndUpdate();

        uiStage = manager.uiStage();
        buildHud();
    }

    // ---------------------------------------------------------------------
    // The HUD
    // ---------------------------------------------------------------------

    /** The label that shows where the player is standing. */
    private Label placeLabel;

    private void buildHud() {
        // Two small tables, one per corner. A single table would have to
        // choose one alignment for the whole thing, and we want the hint on
        // the left and the position on the right.
        Table left = new Table();
        left.setSkin(manager.skin());
        left.setFillParent(true);
        left.top().left().pad(12);
        left.add(new Label("WASD / arrows to move     ESC to pause",
                manager.skin().get("labelDim", Label.LabelStyle.class)));

        Table right = new Table();
        right.setSkin(manager.skin());
        right.setFillParent(true);
        right.top().right().pad(12);
        placeLabel = new Label("", manager.skin().get("labelDim", Label.LabelStyle.class));
        right.add(placeLabel);

        uiStage.addActor(left);
        uiStage.addActor(right);
    }

    // ---------------------------------------------------------------------
    // The loop
    // ---------------------------------------------------------------------

    @Override
    public void render(float delta) {
        readInput();

        // Run the rules in fixed steps.
        accumulator += Math.min(delta, 0.25f);
        while (accumulator >= GameConfig.TICK_SECONDS) {
            accumulator -= GameConfig.TICK_SECONDS;
            tick();
        }
        // How far through the current tick we are, from 0 to 1. This is the
        // number the renderer interpolates with.
        float alpha = accumulator / GameConfig.TICK_SECONDS;

        clearScreen();
        drawWorld(delta, alpha);
        drawHud();

        uiStage.act(delta);
        uiStage.draw();
    }

    /** Reads the keyboard and turns presses into queued actions. */
    private void readInput() {
        InputRouter.Action action = input.poll();
        if (action == null) {
            return;
        }
        if (action == InputRouter.Action.PAUSE) {
            manager.setScreen(new MainMenuScreen(manager));
            return;
        }
        Direction direction = InputRouter.directionOf(action);
        if (direction != null) {
            queuedMove = direction;
        }
    }

    /** Advances the world by one tick. */
    private void tick() {
        if (queuedMove != null) {
            player.tryMove(queuedMove, grid);
            queuedMove = null;
        }
        player.tick();
    }

    // ---------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------

    private void clearScreen() {
        int bg = Palette.UI_BACKGROUND;
        Gdx.gl.glClearColor(
                ((bg >> 16) & 0xFF) / 255f,
                ((bg >> 8) & 0xFF) / 255f,
                (bg & 0xFF) / 255f,
                1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    }

    private void drawWorld(float delta, float alpha) {
        // The camera follows the player's interpolated position.
        cameraRig.follow(playerWorldX(alpha), playerWorldY(alpha), delta);

        batch.setProjectionMatrix(camera.combined);

        // Row 0 of the grid is the top of the stage, and the tile renderer
        // flips the rows for us.
        tileRenderer.draw(batch, grid, geometry);

        drawPlayer(alpha);

        cameraRig.applyAndUpdate();
    }

    private void drawPlayer(float alpha) {
        Pos previous = player.previousPosition();
        Pos current = player.position();

        // Interpolate between the two tiles. This is the whole trick behind
        // the smooth movement.
        float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
        float tileY = Interpolation.linear.apply(previous.y(), current.y(), alpha);

        float x = tileX * GameConfig.TILE_SIZE;
        float y = worldYOfRow(tileY);

        // A soft shadow under the player.
        Color shadow = Palette.toColor(Palette.shade(Palette.PIT, 1.6f));
        batch.setColor(shadow.r, shadow.g, shadow.b, 0.45f);
        batch.draw(assets.solid(0xFFFFFFFF),
                x + GameConfig.TILE_SIZE * 0.22f, y + GameConfig.TILE_SIZE * 0.05f,
                GameConfig.TILE_SIZE * 0.56f, GameConfig.TILE_SIZE * 0.14f);
        batch.setColor(1f, 1f, 1f, 1f);

        batch.draw(assets.player(), x, y, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
    }

    private void drawHud() {
        // The place label shows where the player is standing, which is a
        // cheap way to make the grid feel alive while we build the real HUD.
        if (placeLabel != null) {
            placeLabel.setText("tile " + player.position().x() + ", " + player.position().y());
        }
    }

    // ---------------------------------------------------------------------
    // Coordinates
    // ---------------------------------------------------------------------

    /** The player's interpolated x in world units. */
    private float playerWorldX(float alpha) {
        Pos previous = player.previousPosition();
        Pos current = player.position();
        float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
        return tileX * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE * 0.5f;
    }

    /** The player's interpolated y in world units. */
    private float playerWorldY(float alpha) {
        Pos previous = player.previousPosition();
        Pos current = player.position();
        float tileY = Interpolation.linear.apply(previous.y(), current.y(), alpha);
        return worldYOfRow(tileY) + GameConfig.TILE_SIZE * 0.5f;
    }

    /**
     * Converts a grid row into a world y.
     *
     * <p>Row 0 is the top of the stage, but the world's y axis points up, so
     * the row count is subtracted from the bottom.
     */
    private float worldYOfRow(float row) {
        return geometry.worldY(row);
    }

    // ---------------------------------------------------------------------
    // Screen lifecycle
    // ---------------------------------------------------------------------

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    @Override
    public void resize(int width, int height) {
        worldViewport.update(width, height, true);
        cameraRig.setViewSize(worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
        uiStage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        batch.dispose();
        uiStage.clear();
    }
}
