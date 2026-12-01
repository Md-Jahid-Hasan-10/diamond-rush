package com.diamondrush.game.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import com.diamondrush.core.GameConfig;
import com.diamondrush.core.save.SaveData;
import com.diamondrush.core.state.LevelResult;
import com.diamondrush.game.render.Palette;

/**
 * The screen shown when a level is finished.
 *
 * <p>It says how the level went: the diamonds found, the time taken and the
 * deaths along the way. It also says whether the run was the player's best
 * one, because "did I do better than last time" is the reason people replay
 * a level.
 *
 * <p>The buttons depend on where the player is in the game. The last level
 * has no "next level", and a level that could not be finished has no "next
 * level" either.
 */
public class ResultsScreen implements Screen {

    private final ScreenManager manager;
    private final Stage stage;
    private final LevelResult result;

    /** The level that was played, so we know whether there is a next one. */
    private final int levelIndex;

    /** The level count, so we know whether this was the last one. */
    private final int levelCount;

    /** What the game now remembers. */
    private final SaveData save;

    /** True if this run was the player's best in this level. */
    private final boolean isBest;

    public ResultsScreen(ScreenManager manager, LevelResult result, int levelIndex,
                         int levelCount, SaveData save, boolean isBest) {
        this.manager = manager;
        this.stage = manager.uiStage();
        this.result = result;
        this.levelIndex = levelIndex;
        this.levelCount = levelCount;
        this.save = save;
        this.isBest = isBest;
        build();
    }

    private void build() {
        Table root = new Table();
        root.setSkin(manager.skin());
        root.setFillParent(true);

        Label title = new Label(result.levelName().toUpperCase(),
                manager.skin().get("title", Label.LabelStyle.class));
        title.setAlignment(Align.center);
        root.add(title).padTop(50).row();

        Label heading = new Label(isBest ? "LEVEL COMPLETE" : "LEVEL CLEARED",
                manager.skin().get("heading", Label.LabelStyle.class));
        heading.setAlignment(Align.center);
        root.add(heading).padTop(6).row();

        if (result.isPerfect()) {
            Label perfect = new Label("every diamond found",
                    manager.skin().get("labelAccent", Label.LabelStyle.class));
            perfect.setAlignment(Align.center);
            root.add(perfect).padTop(4).row();
        }

        root.add().height(18).row();

        // The numbers, in a table of their own so they line up.
        Table numbers = new Table();
        numbers.setSkin(manager.skin());
        numbers.add(row("diamonds", result.diamonds() + " / " + result.totalDiamonds()));
        numbers.add(row("time", result.timeText()));
        numbers.add(row("deaths", String.valueOf(result.deaths())));
        root.add(numbers).pad(6).row();

        // The best run, so the player can see what they are aiming at.
        String best = bestText();
        if (best != null) {
            Label bestLabel = new Label(best,
                    manager.skin().get("labelDim", Label.LabelStyle.class));
            bestLabel.setAlignment(Align.center);
            root.add(bestLabel).padTop(4).row();
        }

        root.add().height(18).row();

        if (levelIndex + 1 < levelCount) {
            root.add(button("NEXT LEVEL",
                    () -> {
                        // Finishing this level unlocks the next one. The
                        // unlock is by name, so renumbering the level files
                        // does not lose it.
                        String nextName = manager.game().levels()
                                .level(levelIndex + 1).name();
                        save.unlock(nextName);
                        manager.game().writeSave();
                        manager.setScreen(new GameScreen(manager, levelIndex + 1));
                    }))
                    .width(240).height(48).pad(4).row();
        }
        root.add(button("PLAY AGAIN", () -> manager.setScreen(
                new GameScreen(manager, levelIndex))))
                .width(240).height(48).pad(4).row();
        root.add(button("LEVEL SELECT", () -> manager.setScreen(
                new LevelSelectScreen(manager, manager.game().levels()))))
                .width(240).height(48).pad(4).row();
        root.add(button("MAIN MENU", () -> manager.setScreen(
                new MainMenuScreen(manager))))
                .width(240).height(48).pad(4).row();

        root.setColor(1f, 1f, 1f, 0f);
        root.addAction(Actions.fadeIn(0.4f));

        stage.addActor(root);
    }

    /** One line of the results: a label on the left and a value on the right. */
    private Table row(String name, String value) {
        Table line = new Table();
        line.setSkin(manager.skin());
        line.add(new Label(name, manager.skin().get("labelDim", Label.LabelStyle.class)))
                .left().expandX().row();
        line.add(new Label(value, manager.skin().get("label", Label.LabelStyle.class)))
                .right().row();
        line.pack();
        return line;
    }

    /**
     * A line about the player's best run in this level.
     *
     * <p>It says the best diamond count and the fastest time, because those
     * are the two numbers a player is trying to beat.
     *
     * @return the text, or null if there is nothing worth saying
     */
    private String bestText() {
        // The save is keyed by the level's name.
        String levelName = result.levelName();
        int bestTicks = save.bestTicks(levelName);
        if (bestTicks < 0) {
            // The level has never been played before, so there is no best
            // run to compare this one with.
            return null;
        }
        int bestDiamonds = save.bestDiamonds(levelName);
        int seconds = Math.round(bestTicks * GameConfig.TICK_SECONDS);
        return "best: " + bestDiamonds + " diamonds in " + seconds + "s";
    }

    private TextButton button(String text, Runnable onClick) {
        TextButton button = new TextButton(text, manager.skin());
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
            @Override
            public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event,
                                float x, float y) {
                onClick.run();
            }
        });
        return button;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(
                ((Palette.UI_BACKGROUND >> 16) & 0xFF) / 255f,
                ((Palette.UI_BACKGROUND >> 8) & 0xFF) / 255f,
                ((Palette.UI_BACKGROUND & 0xFF) / 255f),
                1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        stage.act(delta);
        stage.draw();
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
        stage.clear();
    }
}
