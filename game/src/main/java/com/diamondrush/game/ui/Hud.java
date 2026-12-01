package com.diamondrush.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.diamondrush.core.state.DiamondCounter;
import com.diamondrush.core.state.StageState;
import com.diamondrush.game.render.Assets;
import com.diamondrush.game.render.KeyColours;
import com.diamondrush.game.render.Palette;

import java.util.List;

/**
 * The heads-up display: the diamond counter, and where the player is.
 *
 * <p>The counter shows two numbers: the diamonds collected so far, and how
 * many of them are in this level in total. The player can always see how
 * many are still out there.
 *
 * <p>The counter is drawn with the same diamond art as the diamonds in the
 * world, so the number on screen and the gems on the floor look like the same
 * thing.
 */
public final class Hud {

    /** The label that shows "collected / total". */
    private final Label counterLabel;

    /** The label that shows the level and stage names. */
    private final Label titleLabel;

    /** The label that shows which stage of the level the player is on. */
    private final Label stageLabel;

    /** The label that shows where the player is standing. */
    private final Label placeLabel;

    /**
     * The label that says what a death would cost.
     *
     * <p>It shows whether a checkpoint has been reached, and how many
     * diamonds are banked and therefore safe. Without it the player has to
     * guess what the two-counter rule means in practice.
     */
    private final Label safetyLabel;

    /**
     * The label that shows the hammer.
     *
     * <p>It says "space to swing" when the hammer is ready, and counts down
     * while it is recharging. The player needs to see the cooldown, because
     * a swing that does nothing is otherwise baffling.
     */
    private final Label hammerLabel;

    private final Image diamondIcon;

    /**
     * The boss's health bar.
     *
     * <p>It is hidden until the player meets the boss, so the HUD is not
     * cluttered in the levels that have no boss. Once it appears it stays
     * until the boss is dead, and then it fades away.
     */
    private final BossBar bossBar;

    /**
     * The row of key icons showing what the player is carrying.
     *
     * <p>The row is emptied and refilled every update. That is cheap - there
     * are only ever a handful of keys - and it means the inventory can never
     * get out of step with the state.
     */
    private final Table keyRow;

    /** The key art, tinted to the colour of each key. */
    private final Texture keyTexture;

    private final Table panel;

    public Hud(Stage uiStage, Skin skin, Assets assets) {
        Label.LabelStyle counterStyle =
                skin.get("label", Label.LabelStyle.class);
        Label.LabelStyle dimStyle =
                skin.get("labelDim", Label.LabelStyle.class);
        Label.LabelStyle titleStyle =
                skin.get("heading", Label.LabelStyle.class);

        titleLabel = new Label("", titleStyle);
        stageLabel = new Label("", dimStyle);
        counterLabel = new Label("0 / 0", counterStyle);
        placeLabel = new Label("", dimStyle);
        safetyLabel = new Label("", dimStyle);
        hammerLabel = new Label("", dimStyle);

        Texture diamond = assets.diamond();
        diamondIcon = new Image(new TextureRegionDrawable(diamond));
        // The diamond art is a square; the icon is a bit smaller so the
        // number stays the thing you look at.
        diamondIcon.setSize(18f, 18f);

        keyTexture = assets.key();
        keyRow = new Table();
        keyRow.setSkin(skin);

        bossBar = new BossBar(() -> assets.solid(0xFFFFFFFF));

        panel = new Table();
        panel.setSkin(skin);
        panel.setFillParent(true);
        panel.top().left().pad(12);

        Table box = new Table();
        box.setSkin(skin);
        box.add(titleLabel).left().row();
        box.add(stageLabel).left().row();
        box.add(diamondIcon).padRight(6);
        box.add(counterLabel).left().row();
        box.add(keyRow).left().row();
        box.add(safetyLabel).left().row();
        box.add(hammerLabel).left().row();
        box.add(placeLabel).left();

        panel.add(box);

        // The hint about the controls goes in the opposite corner.
        Table hint = new Table();
        hint.setSkin(skin);
        hint.setFillParent(true);
        hint.top().right().pad(12);
        hint.add(new Label("WASD / arrows to move     SPACE to swing     ESC to pause", dimStyle));

        uiStage.addActor(panel);
        uiStage.addActor(hint);

        // The boss's health bar goes at the top of the screen, in the
        // middle, so it is easy to glance at without covering the room.
        bossBar.setPosition(
                (uiStage.getViewport().getWorldWidth() - bossBar.getWidth()) * 0.5f,
                uiStage.getViewport().getWorldHeight() - 34f);
        uiStage.addActor(bossBar);
    }

    /**
     * Updates the display from the current state of the stage.
     *
     * @param state the stage being played
     * @param collected how many diamonds have been found across the level
     * @param total how many diamonds the whole level has, across all stages
     */
    public void update(StageState state, int collected, int total) {
        DiamondCounter diamonds = state.diamonds();
        counterLabel.setText(collected + " / " + total);
        titleLabel.setText(state.stage().name());
        placeLabel.setText("tile " + state.player().position().x()
                + ", " + state.player().position().y());

        // The icon glows a little brighter while diamonds are still lying
        // about, which is a cheap way to say "there is more to find".
        if (collected >= total) {
            diamondIcon.setColor(Palette.toColor(Palette.TEXT_GOLD));
        } else {
            diamondIcon.setColor(Color.WHITE);
        }

        updateKeys(state.heldKeys());
        updateSafety(state);
        updateHammer(state);
        bossBar.update(state.boss());
    }

    /**
     * The boss's health bar, for tests.
     */
    public BossBar bossBar() {
        return bossBar;
    }

    /**
     * Shows which stage of the level the player is on.
     *
     * <p>Without this the player has no idea how much of the level is left.
     * The number is the stage's own name, so the title above it does not
     * have to change.
     *
     * @param stageNumber the stage the player is on, counting from one
     * @param stageCount how many stages the level has
     */
    public void updateStage(int stageNumber, int stageCount) {
        stageLabel.setText("stage " + stageNumber + " of " + stageCount);
    }

    /** The text of the stage label, for tests. */
    public String stageText() {
        return stageLabel.getText().toString();
    }

    /**
     * Shows the hammer and its cooldown.
     *
     * <p>The label only appears once the player has the hammer. When it is
     * recharging it counts down, so the player can see when the next swing
     * will be ready rather than guessing.
     */
    private void updateHammer(StageState state) {
        if (!state.hasHammer()) {
            hammerLabel.setText("");
            return;
        }
        int cooldown = state.hammer().cooldownTicksRemaining();
        if (cooldown <= 0) {
            hammerLabel.setText("hammer ready - SPACE to swing");
        } else {
            hammerLabel.setText("hammer recharging - " + cooldown);
        }
    }

    /**
     * Says what a death would cost.
     *
     * <p>The wording makes the two-counter rule visible: banked diamonds are
     * safe, and the ones collected since the last checkpoint are not.
     */
    private void updateSafety(StageState state) {
        DiamondCounter diamonds = state.diamonds();
        if (state.checkpoint() == null) {
            safetyLabel.setText("no checkpoint yet");
        } else if (diamonds.sinceCheckpoint() == 0) {
            safetyLabel.setText(diamonds.banked() + " safe");
        } else {
            safetyLabel.setText(diamonds.banked() + " safe, "
                    + diamonds.sinceCheckpoint() + " at risk");
        }
    }

    /**
     * Rebuilds the key inventory from the keys the player is holding.
     *
     * <p>Each key is drawn in its own colour, so the inventory matches the
     * key on the floor and the door it opens.
     */
    private void updateKeys(List<String> heldKeys) {
        keyRow.clearChildren();
        for (String colour : heldKeys) {
            Image icon = new Image(new TextureRegionDrawable(keyTexture));
            icon.setSize(20f, 20f);
            icon.setColor(Palette.toColor(KeyColours.colourOf(colour)));
            keyRow.add(icon).padRight(4);
        }
    }

    /** The table holding the counter. Exposed so it can be moved in tests. */
    public Actor root() {
        return panel;
    }

    /** The text of the counter, for tests. */
    public String counterText() {
        return counterLabel.getText().toString();
    }

    /** The drawable of the diamond icon, for tests. */
    public Drawable diamondDrawable() {
        return diamondIcon.getDrawable();
    }
}
