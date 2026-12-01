package com.diamondrush.game.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import com.diamondrush.game.render.Assets;
import com.diamondrush.game.render.Palette;

/**
 * The main menu.
 *
 * <p>This screen exists mostly to prove the whole graphics approach works
 * before any game logic exists: the procedural art seam, the code-built skin,
 * the FreeType fonts and the animated background all show up here.
 *
 * <p>The background is drawn with a {@link SpriteBatch} rather than with
 * Scene2D widgets. Drawing the backdrop by hand gives us full control over
 * the parallax layers and the drifting light, and it keeps the widget tree
 * small enough to stay easy to read.
 */
public class MainMenuScreen implements Screen {

    private final ScreenManager manager;
    private final Stage stage;
    private final SpriteBatch batch;
    private final Assets assets;

    /** Time in seconds since the screen opened, used to animate the backdrop. */
    private float elapsed;

    public MainMenuScreen(ScreenManager manager) {
        this.manager = manager;
        this.stage = manager.uiStage();
        this.batch = new SpriteBatch();
        this.assets = manager.game().assets();

        buildMenu();
    }

    private void buildMenu() {
        Table root = new Table();
        root.setSkin(manager.skin());
        root.setFillParent(true);

        // The title, centred near the top.
        Label title = new Label("DIAMOND RUSH", manager.skin().get("title", Label.LabelStyle.class));
        title.setAlignment(Align.center);
        root.add(title).padTop(70).row();

        Label subtitle = new Label("an expedition into the sunken temples",
                manager.skin().get("labelDim", Label.LabelStyle.class));
        subtitle.setAlignment(Align.center);
        root.add(subtitle).padTop(10).row();

        // A spacer that pushes the buttons down into the lower half.
        root.add().height(60).row();

        root.add(menuButton("PLAY", () -> playFirstLevel()))
                .width(220).height(52).pad(6).row();
        root.add(menuButton("LEVELS", () -> manager.setScreen(
                new LevelSelectScreen(manager, manager.game().levels()))))
                .width(220).height(52).pad(6).row();
        root.add(menuButton("CREDITS", null)).width(220).height(52).pad(6).row();
        root.add(menuButton("QUIT", Gdx.app::exit)).width(220).height(52).pad(6).row();

        Label footer = new Label("arrows / WASD to move   -   space to swing   -   esc to pause",
                manager.skin().get("labelDim", Label.LabelStyle.class));
        footer.setAlignment(Align.center);
        root.add(footer).padTop(40).row();

        // A gentle fade-in so the menu does not pop onto the screen.
        // Table has no setAlpha, so we fade the whole widget's colour.
        root.setColor(1f, 1f, 1f, 0f);
        root.addAction(Actions.fadeIn(0.6f));

        stage.addActor(root);
    }

    /**
     * Starts the first level the player can play.
     *
     * <p>That is the first unlocked level, not necessarily the first level
     * in the list, so a player who has got further into the game does not
     * have to start from the beginning again.
     *
     * <p>If no level could be loaded there is nothing to play, so the player
     * is taken to the level list instead, which explains what went wrong.
     */
    private void playFirstLevel() {
        if (manager.game().levels().count() > 0) {
            manager.setScreen(new GameScreen(manager, firstUnlockedLevel()));
        } else {
            manager.setScreen(new LevelSelectScreen(manager, manager.game().levels()));
        }
    }

    /**
     * The first level the player is allowed to play.
     *
     * <p>If every level is locked, which should not happen, this falls back
     * to the first one rather than crashing.
     */
    private int firstUnlockedLevel() {
        int count = manager.game().levels().count();
        for (int i = 0; i < count; i++) {
            if (manager.game().saveData().isUnlocked(
                    manager.game().levels().level(i).name())) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Creates a menu button.
     *
     * @param onClick what to do when the button is pressed, or null for a
     *               button that does not do anything yet
     */
    private TextButton menuButton(String text, Runnable onClick) {
        TextButton button = new TextButton(text, manager.skin(), "menuButton");
        if (onClick != null) {
            button.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    onClick.run();
                }
            });
        }
        return button;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        elapsed += delta;

        // Clear to the deep background colour.
        Gdx.gl.glClearColor(
                ((Palette.UI_BACKGROUND >> 16) & 0xFF) / 255f,
                ((Palette.UI_BACKGROUND >> 8) & 0xFF) / 255f,
                (Palette.UI_BACKGROUND & 0xFF) / 255f,
                1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackdrop(delta);

        stage.act(delta);
        stage.draw();
    }

    /**
     * Draws the animated backdrop: three parallax layers of temple stone
     * plus a slowly drifting glow.
     *
     * <p>Each layer is the same procedural stone texture, tinted differently
     * and scrolled at a different speed. That gives real depth for the cost
     * of one texture.
     */
    private void drawBackdrop(float delta) {
        float width = stage.getViewport().getWorldWidth();
        float height = stage.getViewport().getWorldHeight();

        batch.setProjectionMatrix(stage.getCamera().combined);

        // Layer 1: the far wall, darkest and slowest.
        drawTiledLayer(assets.stoneWall(), Palette.shade(Palette.STONE_DARK, 0.55f),
                width, height, elapsed * 4f, 0.10f);

        // Layer 2: pillars in the middle distance.
        drawTiledLayer(assets.stoneWall(), Palette.shade(Palette.STONE_DARK, 0.8f),
                width, height, elapsed * 9f, 0.18f);

        // Layer 3: the floor in the foreground.
        drawTiledLayer(assets.stoneFloor(), Palette.shade(Palette.FLOOR, 0.7f),
                width, height, elapsed * 16f, 0.28f);

        // A soft warm glow that drifts across the screen, like torch light.
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.setColor(1f, 0.72f, 0.35f, 0.06f);
        float glowX = width * (0.5f + 0.32f * MathUtils.sin(elapsed * 0.35f));
        float glowY = height * (0.5f + 0.18f * MathUtils.cos(elapsed * 0.27f));
        batch.draw(assets.solid(0xFFFFFFFF),
                glowX - 90, glowY - 90, 180, 180);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** Draws a texture repeatedly across the screen, offset by {@code scroll}. */
    private void drawTiledLayer(com.badlogic.gdx.graphics.Texture texture, int tint,
                                float width, float height, float scroll, float alpha) {
        Color c = Palette.toColor(tint);
        batch.setColor(c.r, c.g, c.b, alpha);
        float tileW = texture.getWidth() * 3f;
        float tileH = texture.getHeight() * 3f;
        // Wrap the scroll offset so the layer repeats seamlessly.
        float offset = scroll % tileW;
        for (float x = -tileW + offset; x < width + tileW; x += tileW) {
            for (float y = -tileH; y < height + tileH; y += tileH) {
                batch.draw(texture, x, y, tileW, tileH);
            }
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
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
        stage.clear();
    }
}
