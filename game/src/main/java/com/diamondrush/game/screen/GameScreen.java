package com.diamondrush.game.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.StageGeometry;
import com.diamondrush.core.save.SaveData;
import com.diamondrush.core.state.LevelResult;
import com.diamondrush.core.state.LevelRun;
import com.diamondrush.core.state.StageState;
import com.diamondrush.game.input.InputRouter;
import com.diamondrush.game.level.LevelCatalogue;
import com.diamondrush.game.render.Assets;
import com.diamondrush.game.render.CameraRig;
import com.diamondrush.game.render.EntityRenderer;
import com.diamondrush.game.render.Palette;
import com.diamondrush.game.render.Particles;
import com.diamondrush.game.render.TileRenderer;
import com.diamondrush.game.ui.Hud;

import java.util.HashMap;
import java.util.Map;

/**
 * The screen where the game is actually played.
 *
 * <p>Three ideas do most of the work here.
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
 *
 * <p><b>The rules live in {@code core}.</b> This screen never decides what
 * happens: it asks the {@link StageState} to do it and then draws whatever
 * the state says. That is what makes the game testable without a screen.
 */
public class GameScreen implements Screen {

    private final ScreenManager manager;
    private final Assets assets;

    /**
     * The world camera and its viewport.
     *
     * <p>They are kept for the whole level. When the player moves on to the
     * next stage the viewport is told the new world size, so the camera and
     * the camera rig keep pointing at the same objects.
     */
    private final Camera camera;
    private final Viewport worldViewport;
    private final CameraRig cameraRig;

    /** The UI stage. It uses the shared stage so the HUD matches the menu. */
    private final Stage uiStage;

    private final SpriteBatch batch;
    private final TileRenderer tileRenderer;
    private final EntityRenderer entityRenderer;

    /** The level being played, and the run through its stages. */
    private final Level level;
    private final LevelRun run;

    /**
     * The state of the stage being played.
     *
     * <p>This changes when the player moves on to the next stage, so it is
     * re-read from the run rather than being held on to.
     */
    private StageState state;

    /**
     * The stage geometry, which converts grid positions into world positions.
     *
     * <p>The geometry is built from the stage's size. It is rebuilt when the
     * player moves on to the next stage, because the stages in a level can
     * be different sizes. The grid itself is read from the state every
     * frame, because a respawn replaces it.
     */
    private StageGeometry geometry;
    private final InputRouter input = new InputRouter();

    /** The HUD, which shows the diamond counter. */
    private final Hud hud;

    /** The direction the player asked for, consumed on the next tick. */
    private Direction queuedMove;

    /** True when the player asked to swing the hammer, consumed on the next tick. */
    private boolean queuedSwing;

    /**
     * How far through the hammer swing we are, from 0 to 1.
     *
     * <p>The swing is drawn in the tile the player is facing. It fades out as
     * it finishes, so it reads as a quick flick.
     */
    private float swingProgress;

    /** True while the swing is being drawn. */
    private boolean swinging;

    /** The tile the current swing is hitting. */
    private Pos swingTarget;

    /** The dust and sparkles thrown up when something happens. */
    private final Particles particles = new Particles();

    /** Time left in the current tick, used to work out the interpolation. */
    private float accumulator;

    /**
     * How many ticks are left before the player is put back at the last
     * checkpoint.
     *
     * <p>It counts down after a death, so the player has a moment to see
     * what happened before the screen jumps back to the checkpoint.
     */
    private int deathTimer;

    /**
     * How bright the death fade is, from 0 (clear) to 1 (black).
     *
     * <p>The screen darkens while the player is dead and lightens again
     * when they come back.
     */
    private float deathFade;

    /** How long the whole level has, used for the diamond total. */
    private final int levelDiamonds;

    /** Which level is being played, so the results screen knows where to go. */
    private final int levelIndex;

    /**
     * How far through the transition between two stages we are.
     *
     * <p>The transition is a fade to black and back. It runs on real time
     * rather than on ticks, because it is a piece of presentation rather
     * than a rule.
     */
    private float transition;

    /** True while the screen is fading between stages. */
    private boolean transitioning;

    /** True when the transition is fading in rather than out. */
    private boolean fadingIn;

    /** True once the level has been finished and the results screen is due. */
    private boolean finished;

    /**
     * True when the screen has to be swapped out.
     *
     * <p>The swap cannot happen in the middle of rendering, because the
     * screen being rendered would be disposed while it was still drawing. So
     * the flag is set and the swap happens at the top of the next frame.
     */
    private boolean wantsResults;

    public GameScreen(ScreenManager manager, int levelIndex) {
        this.manager = manager;
        this.assets = manager.game().assets();
        this.batch = new SpriteBatch();
        this.tileRenderer = new TileRenderer(assets, GameConfig.TILE_SIZE);
        this.entityRenderer = new EntityRenderer(assets, GameConfig.TILE_SIZE);

        LevelCatalogue catalogue = manager.game().levels();
        this.level = catalogue.level(levelIndex);
        this.levelIndex = levelIndex;
        this.levelDiamonds = level.totalDiamonds();
        this.run = new LevelRun(level);
        this.state = run.state();
        geometry = StageGeometry.of(state.grid(), GameConfig.TILE_SIZE);

        // The world camera gets its own viewport, so shaking it never moves
        // the HUD. The viewport matches the stage exactly.
        worldViewport = new FitViewport(geometry.worldWidth(), geometry.worldHeight());
        camera = worldViewport.getCamera();
        cameraRig = new CameraRig(camera, GameConfig.TILE_SIZE);
        cameraRig.setStageSize(state.grid().width(), state.grid().height());
        cameraRig.setViewSize(worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
        camera.position.set(playerWorldX(0f), playerWorldY(0f), 0f);
        cameraRig.applyAndUpdate();

        uiStage = manager.uiStage();
        hud = new Hud(uiStage, manager.skin(), assets);
        hud.update(state, run.diamondsInPlay(), levelDiamonds);
        hud.updateStage(run.stageIndex() + 1, run.stageCount());
    }

    // ---------------------------------------------------------------------
    // The loop
    // ---------------------------------------------------------------------

    @Override
    public void render(float delta) {
        // The screen is swapped out at the top of the frame, rather than in
        // the middle of one. Swapping here would dispose the screen that is
        // still being drawn.
        if (wantsResults) {
            showResults();
            return;
        }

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
        drawDeathFade(delta);
        drawTransition(delta);

        uiStage.act(delta);
        uiStage.draw();
    }

    /**
     * Fades the screen out and in between two stages.
     *
     * <p>The fade is what tells the player that the stage has changed. The
     * new stage is put in place while the screen is black, so the player
     * never sees one room turn into another.
     *
     * <p>The fade runs in two halves. First the screen goes from clear to
     * black, then the stage is swapped over while it is black, and then it
     * comes back to clear. The number {@code transition} is how dark the
     * screen is: zero is clear and one is black.
     */
    private void drawTransition(float delta) {
        if (!transitioning) {
            return;
        }

        float change = delta / GameConfig.STAGE_TRANSITION_SECONDS;

        if (fadingIn) {
            // Coming back: the screen lightens again.
            transition -= change;
            if (transition <= 0f) {
                transition = 0f;
                transitioning = false;
            }
        } else {
            // Going out: the screen darkens towards black.
            transition += change;
            if (transition >= 1f) {
                transition = 1f;
                // The screen is black, so this is the moment to swap the
                // stage over.
                onStageChanged();
                fadingIn = true;
            }
        }

        // Screen space, so the fade covers the whole window whatever the
        // camera is doing.
        batch.setProjectionMatrix(uiStage.getCamera().combined);
        batch.setColor(0f, 0f, 0f, transition);
        batch.draw(assets.solid(0xFFFFFFFF), 0f, 0f,
                uiStage.getViewport().getWorldWidth(),
                uiStage.getViewport().getWorldHeight());
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Puts the next stage in place.
     *
     * <p>The state, the geometry and the camera all have to be rebuilt,
     * because the next stage can be a different size.
     */
    private void onStageChanged() {
        state = run.state();
        geometry = StageGeometry.of(state.grid(), GameConfig.TILE_SIZE);

        // The viewport is told the new world size rather than being rebuilt,
        // so the camera and the camera rig keep pointing at the same objects.
        worldViewport.setWorldSize(geometry.worldWidth(), geometry.worldHeight());
        cameraRig.setStageSize(state.grid().width(), state.grid().height());
        cameraRig.setViewSize(worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
        camera.position.set(playerWorldX(0f), playerWorldY(0f), 0f);
        cameraRig.applyAndUpdate();

        deathFade = 0f;
        deathTimer = 0;
        particles.clear();
    }

    /**
     * Darkens the screen while the player is dead.
     *
     * <p>The fade tells the player that something went wrong before the
     * screen jumps back to the checkpoint. Without it, dying and respawning
     * look the same as a glitch.
     */
    private void drawDeathFade(float delta) {
        // The fade darkens quickly when the player dies and lightens again
        // when they come back.
        float target = state.isDead() ? 1f : 0f;
        float rate = target > deathFade ? 6f : 2.5f;
        deathFade = MathUtils.clamp(
                deathFade + Math.signum(target - deathFade) * rate * delta,
                0f, 1f);

        if (deathFade <= 0.001f) {
            return;
        }

        // Screen space, so the fade covers the whole window whatever the
        // camera is doing.
        batch.setProjectionMatrix(uiStage.getCamera().combined);
        batch.setColor(0f, 0f, 0f, deathFade * 0.7f);
        batch.draw(assets.solid(0xFFFFFFFF), 0f, 0f,
                uiStage.getViewport().getWorldWidth(),
                uiStage.getViewport().getWorldHeight());
        batch.setColor(1f, 1f, 1f, 1f);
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
        if (action == InputRouter.Action.SWING) {
            queuedSwing = true;
            return;
        }
        Direction direction = InputRouter.directionOf(action);
        if (direction != null) {
            queuedMove = direction;
        }
    }

    /** Advances the world by one tick. */
    private void tick() {
        // A transition pauses the world, so the player cannot walk off into
        // a stage that is about to be swapped out from under them.
        if (transitioning || finished) {
            return;
        }

        // The hammer swings before the move, so a swing and a step asked for
        // on the same frame happen in that order.
        if (queuedSwing) {
            queuedSwing = false;
            swingHammer();
        }

        // The state decides what the move means: walking into a boulder
        // pushes it, walking into a wall does nothing. The run owns the
        // state, so the run is the thing that ticks it.
        //
        // The state that was ticked is kept in a local, because the run
        // moves on to the next stage as soon as this one is finished. The
        // events belong to the stage that just happened, and they are read
        // before the new stage is picked up.
        Direction move = queuedMove;
        queuedMove = null;
        run.tick(move);
        StageState ticked = state;

        // The respawn happens before the events are read, so the RESPAWNED
        // event is seen in the tick it happened in. The events are cleared
        // at the start of every tick, so anything left over would be lost.
        //
        // The countdown only runs once the death has been seen, which is
        // what sets the timer. Without that guard the player would be put
        // back the instant they died and the pause would never happen.
        if (ticked.isDead() && deathTimer > 0) {
            deathTimer--;
            if (deathTimer <= 0) {
                ticked.respawn();
            }
        }

        // The rules report what happened, and the renderer decides what that
        // should look like.
        for (StageState.Event event : ticked.events()) {
            switch (event) {
                case DIAMOND_COLLECTED -> {
                    cameraRig.shake(2f);
                    sparkleAtPlayer();
                }
                case BOULDER_FILLED_PIT -> {
                    cameraRig.shake(6f);
                    dustAtPlayer();
                }
                case BOULDER_CRUSHED_ENEMY -> {
                    cameraRig.shake(4f);
                    dustAtPlayer();
                }
                case KEY_PICKED_UP -> {
                    // A small ring of sparkles in the key's own colour.
                    cameraRig.shake(1.5f);
                    sparkleAtPlayer();
                }
                case DOOR_OPENED -> {
                    cameraRig.shake(3f);
                    dustAtPlayer();
                }
                case SWITCH_FLIPPED -> {
                    cameraRig.shake(2f);
                    dustAtPlayer();
                }
                case GATE_OPENED -> {
                    cameraRig.shake(3f);
                    dustAtPlayer();
                }
                case CHECKPOINT_REACHED -> {
                    // A checkpoint lighting up is a small, warm moment. It
                    // does not shake the camera, because the player is not in
                    // danger - they are safe.
                    cameraRig.shake(1.5f);
                    checkpointFlare();
                }
                case PLAYER_DIED -> {
                    cameraRig.shake(8f);
                    deathTimer = GameConfig.DEATH_PAUSE_TICKS;
                }
                case RESPAWNED -> {
                    cameraRig.shake(2f);
                }
                case HAMMER_PICKED_UP -> {
                    cameraRig.shake(2f);
                    sparkleAtPlayer();
                }
                case HAMMER_SWUNG -> {
                    // A swing is a firm, flat knock rather than a rumble.
                    cameraRig.shake(4f);
                }
                case SNAKE_KILLED -> {
                    cameraRig.shake(6f);
                    dustAtPlayer();
                }
                case WALL_BROKEN -> {
                    cameraRig.shake(7f);
                    dustAtPlayer();
                }
                case HAMMER_NOT_READY -> {
                    // Nothing happens, but a small nudge says "not yet".
                    cameraRig.shake(1f);
                }
                case STAGE_COMPLETE -> {
                    // The stage is done. The run has already moved on to the
                    // next one, so all that is left is to fade across.
                    cameraRig.shake(3f);
                    checkpointFlare();
                    beginTransition();
                }
                case BOSS_OPENED -> {
                    // The boss has opened up. This is the moment the player
                    // has been waiting for, so it gets a little flash.
                    cameraRig.shake(1.5f);
                    bossFlare();
                }
                case BOSS_HURT -> {
                    // A hit landed. A firm shake, and a burst of sparks.
                    cameraRig.shake(7f);
                    bossFlare();
                }
                case BOSS_BLOCKED -> {
                    // The hammer bounced off the plates. A smaller shake,
                    // so the player can tell the two apart.
                    cameraRig.shake(3f);
                }
                case BOSS_DEFEATED -> {
                    // The boss is down. The exit opens, and the whole room
                    // shakes.
                    cameraRig.shake(10f);
                    bossFlare();
                }
            }
        }

        // The run decides when a stage is finished and what comes next. It
        // has already been ticked above, so all that is left is to notice
        // that the level as a whole is done.
        if (run.isComplete() && !finished) {
            finished = true;
            wantsResults = true;
        }
    }

    /**
     * Starts the fade between two stages.
     *
     * <p>The fade runs out to black first, and the stage is swapped while
     * the screen is black.
     */
    private void beginTransition() {
        if (transitioning) {
            return;
        }
        transitioning = true;
        fadingIn = false;
        transition = 0f;
    }

    /**
     * Saves the level and shows the results screen.
     *
     * <p>The save is written here, so the level select screen sees the new
     * best score as soon as the player goes back to it.
     */
    private void showResults() {
        LevelResult result = run.result();

        SaveData save = manager.game().saveData();
        // The save is keyed by the level's name rather than its place in the
        // list, so renumbering the level files never moves a score onto the
        // wrong level.
        String levelName = level.name();
        int bestDiamonds = save.bestDiamonds(levelName);
        boolean isBest = result.diamonds() > bestDiamonds;

        save.record(levelName, result.diamonds(), result.totalDiamonds(),
                result.ticks());
        manager.game().writeSave();

        manager.setScreen(new ResultsScreen(manager, result, levelIndex,
                manager.game().levels().count(), save, isBest));
    }

    /**
     * Swings the hammer at the tile the player is facing.
     *
     * <p>The rules decide what the swing hits. The screen only starts the
     * animation, so the arc appears in the same place as the thing it hit.
     */
    private void swingHammer() {
        if (!state.hasHammer()) {
            return;
        }
        Pos target = state.player().position().offset(state.player().facing());
        if (!state.swingHammer()) {
            // The hammer is still recharging. The HUD shows the cooldown, so
            // the player knows why nothing happened.
            return;
        }
        swingTarget = target;
        swingProgress = 0f;
        swinging = true;
    }

    /**
     * Throws up a ring of sparkles where the player is standing.
     *
     * <p>Used when a diamond is picked up. The sparkles are the colour of
     * the gem, so the effect reads as the diamond breaking apart.
     */
    private void sparkleAtPlayer() {
        Pos pos = state.player().position();
        particles.burst(
                geometry.worldX(pos.x()) + GameConfig.TILE_SIZE * 0.5f,
                geometry.worldY(pos.y()) + GameConfig.TILE_SIZE * 0.5f,
                10, GameConfig.TILE_SIZE * 1.6f,
                Palette.DIAMOND_LIGHT,
                GameConfig.TILE_SIZE * 0.12f, 0.45f);
    }

    /**
     * Throws up a puff of dust where the player is standing.
     *
     * <p>Used when a boulder slams into something. The dust is the colour of
     * the stone, so it looks like the floor itself was disturbed.
     */
    private void dustAtPlayer() {
        Pos pos = state.player().position();
        particles.puff(
                geometry.worldX(pos.x()) + GameConfig.TILE_SIZE * 0.5f,
                geometry.worldY(pos.y()) + GameConfig.TILE_SIZE * 0.25f,
                12, GameConfig.TILE_SIZE * 1.4f,
                Palette.shade(Palette.STONE_LIGHT, 1.1f),
                GameConfig.TILE_SIZE * 0.14f, 0.55f);
    }

    /**
     * Throws up a ring of warm sparkles where the player is standing.
     *
     * <p>Used when a checkpoint is reached. The colour is the brazier's
     * flame, so the effect reads as the checkpoint catching light.
     */
    private void checkpointFlare() {
        Pos pos = state.player().position();
        particles.burst(
                geometry.worldX(pos.x()) + GameConfig.TILE_SIZE * 0.5f,
                geometry.worldY(pos.y()) + GameConfig.TILE_SIZE * 0.5f,
                14, GameConfig.TILE_SIZE * 1.9f,
                Palette.TORCH,
                GameConfig.TILE_SIZE * 0.11f, 0.55f);
    }

    /**
     * Throws up a ring of sparks at the boss.
     *
     * <p>The sparks are the colour of the boss's core, so the effect reads
     * as its core flaring. It is used when the boss opens up, when it is
     * hurt, and when it dies.
     */
    private void bossFlare() {
        com.diamondrush.core.entities.Boss boss = state.boss();
        if (boss == null) {
            return;
        }
        Pos pos = boss.position();
        particles.burst(
                geometry.worldX(pos.x()) + GameConfig.TILE_SIZE * 0.5f,
                geometry.worldY(pos.y()) + GameConfig.TILE_SIZE * 0.5f,
                16, GameConfig.TILE_SIZE * 2.1f,
                Palette.BOSS_CORE,
                GameConfig.TILE_SIZE * 0.13f, 0.6f);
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
        // flips the rows for us. The grid is read from the state every frame
        // because a respawn replaces it with the checkpoint's copy.
        tileRenderer.draw(batch, state.grid(), geometry, doorColours(),
                state.spikeTraps(), state.isExitSealed());

        drawDiamonds();
        entityRenderer.drawKeys(batch, state.keysOnFloor(), geometry);
        entityRenderer.drawGates(batch, state, geometry);
        entityRenderer.drawSwitchesAndGates(batch, state, geometry);
        entityRenderer.drawCheckpoints(batch, state, geometry);
        entityRenderer.drawHammerOnFloor(batch, state, geometry);
        entityRenderer.drawBoulders(batch, state.boulders(), geometry, alpha);
        entityRenderer.drawSnakes(batch, state.snakes(), geometry, alpha);
        entityRenderer.drawBoss(batch, state.boss(), geometry, alpha);
        drawPlayer(alpha);
        drawSwing(delta);

        // The dust is drawn last, so it floats over everything. The batch
        // already has the world camera on it, so the dust lands where the
        // event happened.
        particles.update(delta);
        particles.draw(batch, assets.solid(0xFFFFFFFF));

        cameraRig.applyAndUpdate();
    }

    /** Draws the diamonds still lying on the floor. */
    private void drawDiamonds() {        for (Pos pos : state.remainingDiamonds()) {
            float x = geometry.centerX(pos.x()) - GameConfig.TILE_SIZE * 0.5f;
            float y = geometry.centerY(pos.y()) - GameConfig.TILE_SIZE * 0.5f;

            // A soft glow behind the gem so it catches the eye.
            Color glow = Palette.toColor(Palette.DIAMOND);
            batch.setColor(glow.r, glow.g, glow.b, 0.22f);
            batch.draw(assets.solid(0xFFFFFFFF),
                    x + GameConfig.TILE_SIZE * 0.12f, y + GameConfig.TILE_SIZE * 0.12f,
                    GameConfig.TILE_SIZE * 0.76f, GameConfig.TILE_SIZE * 0.76f);
            batch.setColor(1f, 1f, 1f, 1f);

            batch.draw(assets.diamond(), x, y, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        }
    }

    private void drawPlayer(float alpha) {
        Pos previous = state.player().previousPosition();
        Pos current = state.player().position();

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

    /**
     * Draws the arc of the hammer swing.
     *
     * <p>The arc lasts a fraction of a second and fades as it goes, so it
     * reads as a quick flick rather than something stuck on the screen.
     */
    private void drawSwing(float delta) {
        if (!swinging) {
            return;
        }
        swingProgress += delta / GameConfig.HAMMER_SWING_SECONDS;
        if (swingProgress >= 1f) {
            swingProgress = 1f;
            swinging = false;
        }
        entityRenderer.drawSwing(batch, swingTarget, state.player().facing(),
                geometry, swingProgress);
    }

    private void drawHud() {
        // The counter shows the diamonds found across the whole level, not
        // just the current stage, so the player can see the run coming
        // together as they go.
        hud.update(state, run.diamondsInPlay(), levelDiamonds);
        hud.updateStage(run.stageIndex() + 1, run.stageCount());
    }

    /**
     * The colour of each door, keyed by where the door is.
     *
     * <p>The stage knows which colour each door is; this turns that into the
     * lookup the tile renderer wants, so the renderer does not have to know
     * anything about the level format.
     */
    private Map<Pos, String> doorColours() {
        Map<Pos, String> colours = new HashMap<>();
        for (Map.Entry<String, Pos> entry : state.stage().doors().entrySet()) {
            colours.put(entry.getValue(), entry.getKey());
        }
        return colours;
    }

    // ---------------------------------------------------------------------
    // Coordinates
    // ---------------------------------------------------------------------

    /** The player's interpolated x in world units. */
    private float playerWorldX(float alpha) {
        Pos previous = state.player().previousPosition();
        Pos current = state.player().position();
        float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
        return tileX * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE * 0.5f;
    }

    /** The player's interpolated y in world units. */
    private float playerWorldY(float alpha) {
        Pos previous = state.player().previousPosition();
        Pos current = state.player().position();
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
