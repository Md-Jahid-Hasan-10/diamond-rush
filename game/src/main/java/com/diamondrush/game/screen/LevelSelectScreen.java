package com.diamondrush.game.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.save.SaveData;
import com.diamondrush.game.level.LevelCatalogue;
import com.diamondrush.game.render.Palette;

import java.util.List;

/**
 * The screen that lists the levels.
 *
 * <p>One card per level, showing the name, how many stages it has and how
 * many diamonds are in it. Pressing a card starts that level.
 *
 * <p>A level that has not been unlocked yet is shown greyed out and cannot
 * be pressed. A level that has been played shows the best number of diamonds
 * found in it, because beating your own score is the reason to replay a
 * level.
 *
 * <p>The list comes from the level files on disk, so a new level appears here
 * as soon as its file is dropped into the levels folder.
 */
public class LevelSelectScreen implements Screen {

    private final ScreenManager manager;
    private final Stage stage;
    private final LevelCatalogue catalogue;

    public LevelSelectScreen(ScreenManager manager, LevelCatalogue catalogue) {
        this.manager = manager;
        this.stage = manager.uiStage();
        this.catalogue = catalogue;
        build();
    }

    private void build() {
        Table root = new Table();
        root.setSkin(manager.skin());
        root.setFillParent(true);

        Label title = new Label("CHOOSE A LEVEL",
                manager.skin().get("title", Label.LabelStyle.class));
        title.setAlignment(com.badlogic.gdx.utils.Align.center);
        root.add(title).padTop(40).row();

        root.add().height(24).row();

        SaveData save = manager.game().saveData();
        List<Level> levels = catalogue.levels();
        for (int i = 0; i < levels.size(); i++) {
            final int index = i;
            Level level = levels.get(i);
            root.add(levelCard(level, index, save)).pad(6).row();
        }

        // If a level file could not be loaded, say so rather than silently
        // playing a shorter game than the player expected.
        List<String> problems = catalogue.problems();
        if (!problems.isEmpty()) {
            Label warning = new Label(
                    "Some levels could not be loaded:\n" + String.join("\n", problems),
                    manager.skin().get("labelDim", Label.LabelStyle.class));
            warning.setAlignment(com.badlogic.gdx.utils.Align.center);
            root.add(warning).padTop(16).row();
        }

        root.add(new TextButton("BACK", manager.skin())).width(180).height(46)
                .padTop(30).row();

        root.setColor(1f, 1f, 1f, 0f);
        root.addAction(Actions.fadeIn(0.4f));

        stage.addActor(root);
    }

    /**
     * Builds one card: the level name, and what is in it.
     *
     * <p>A locked level is dimmed and has no listener, so pressing it does
     * nothing.
     */
    private Table levelCard(Level level, int index, SaveData save) {
        // The save is keyed by the level's name, so it survives the level
        // files being renumbered.
        boolean unlocked = save.isUnlocked(level.name());

        Table card = new Table();
        card.setSkin(manager.skin());

        Label name = new Label(level.name(),
                manager.skin().get("heading", Label.LabelStyle.class));
        Label detail = new Label(detailText(level, index, save, unlocked),
                manager.skin().get("labelDim", Label.LabelStyle.class));

        card.add(name).left().row();
        card.add(detail).left().padTop(2).row();

        card.pack();
        card.setSize(Math.max(260f, card.getWidth()), card.getHeight());

        if (unlocked) {
            // The whole card is the button.
            card.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    manager.setScreen(new GameScreen(manager, index));
                }
            });
        } else {
            // A locked level is dimmed, so it reads as not yet available.
            card.setColor(1f, 1f, 1f, 0.45f);
        }
        return card;
    }

    /**
     * The second line of a card.
     *
     * <p>It says what is in the level, and adds the player's best score for
     * a level that has been played.
     */
    private String detailText(Level level, int index, SaveData save, boolean unlocked) {
        if (!unlocked) {
            return "locked - finish the level before it to play this one";
        }
        StringBuilder text = new StringBuilder();
        text.append(level.stageCount())
                .append(level.stageCount() == 1 ? " stage" : " stages")
                .append("   -   ")
                .append(level.totalDiamonds())
                .append(" diamonds");

        int best = save.bestDiamonds(level.name());
        if (best > 0) {
            text.append("   -   best ").append(best);
        }
        return text.toString();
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
                (Palette.UI_BACKGROUND & 0xFF) / 255f,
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
