package com.diamondrush.core.state;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.Level;
import com.diamondrush.core.level.Stage;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Pos;

import java.util.ArrayList;
import java.util.List;

/**
 * A level being played, from the first stage to the last.
 *
 * <p>A level is a list of stages, and the player plays them one after
 * another. This class holds the state of that whole run: which stage is
 * current, how the player is doing in it, and how the run has gone so far.
 *
 * <p>The run keeps the state of every stage it has entered, rather than
 * throwing the old one away. That is what lets the run report how many
 * diamonds were collected across the whole level, and it means a stage can be
 * looked at again without replaying it.
 *
 * <p>The rules still live in {@link StageState}. This class decides
 * <i>when</i> a stage is finished and <i>what comes next</i>, and leaves the
 * tick-by-tick rules to the state.
 */
public final class LevelRun {

    /** The level being played. */
    private final Level level;

    /** The state of each stage, in order. Only the ones played have a state. */
    private final List<StageState> stageStates = new ArrayList<>();

    /** The index of the stage the player is on. */
    private int stageIndex;

    /** Ticks spent on the whole level, across every stage. */
    private int totalTicks;

    /** How many times the player has died across the whole level. */
    private int deaths;

    /** True once the last stage has been finished. */
    private boolean complete;

    /** True when the player has asked to leave the level. */
    private boolean abandoned;

    public LevelRun(Level level) {
        this.level = level;
        this.stageStates.add(new StageState(level.stage(0)));
    }

    public Level level() {
        return level;
    }

    /**
     * The state of the stage being played.
     *
     * <p>This never changes identity within a stage, so the renderer can hold
     * on to it. It is a different object once the player moves to the next
     * stage, which is why the renderer asks for it again after a transition.
     */
    public StageState state() {
        return stageStates.get(stageIndex);
    }

    /** The index of the stage being played, counting from zero. */
    public int stageIndex() {
        return stageIndex;
    }

    /**
     * The state of a stage that has been played.
     *
     * @param index the stage number, counting from zero
     * @return the state, or null if that stage has not been reached yet
     */
    public StageState stageState(int index) {
        if (index < 0 || index >= stageStates.size()) {
            return null;
        }
        return stageStates.get(index);
    }

    /** The number of stages in the level. */
    public int stageCount() {
        return level.stageCount();
    }

    /** The stage being played. */
    public Stage stage() {
        return level.stage(stageIndex);
    }

    /** True once the last stage has been finished. */
    public boolean isComplete() {
        return complete;
    }

    /** True if the player has asked to leave the level. */
    public boolean isAbandoned() {
        return abandoned;
    }

    /** How many times the player has died across the whole level. */
    public int deaths() {
        return deaths;
    }

    /** Ticks spent on the whole level, across every stage. */
    public int totalTicks() {
        return totalTicks;
    }

    /** The whole level, as a time in seconds. */
    public float totalSeconds() {
        return totalTicks * GameConfig.TICK_SECONDS;
    }

    /**
     * The diamonds collected across every stage played so far.
     *
     * <p>Only the banked diamonds count. The ones collected since the last
     * checkpoint are lost if the player dies, so counting them would show a
     * number that is about to change.
     */
    public int diamondsCollected() {
        int total = 0;
        for (StageState state : stageStates) {
            total += state.diamonds().banked();
        }
        return total;
    }

    /**
     * The diamonds collected across every stage, including the ones that are
     * not banked yet.
     *
     * <p>This is the running total while the level is being played, and it
     * is what the HUD shows. The results screen uses the banked count
     * instead, because that is what the player actually keeps.
     */
    public int diamondsInPlay() {
        int total = 0;
        for (StageState state : stageStates) {
            total += state.diamonds().total();
        }
        return total;
    }

    /** The diamonds in the level in total, across every stage. */
    public int totalDiamonds() {
        return level.totalDiamonds();
    }

    /**
     * True if the stage being played has been finished.
     *
     * <p>A stage is finished when the player has collected every diamond in
     * it, or when they have stepped onto the exit. A stage with an exit is
     * not finished until they reach it, because the exit is the level
     * author saying "this is where you go when you are done".
     */
    public boolean isStageComplete() {
        StageState current = state();
        if (current.stage().exit() != null) {
            return current.hasReachedExit();
        }
        return current.remainingDiamonds().isEmpty()
                && current.stage().totalDiamonds() > 0;
    }

    /**
     * Advances the run by one tick.
     *
     * <p>The tick goes to the stage being played. When that stage is
     * finished, the run moves on to the next one.
     *
     * @param move the direction the player asked to move in, or null
     */
    public void tick(Direction move) {
        if (complete || abandoned) {
            return;
        }

        StageState current = state();
        current.tick(move);
        totalTicks++;

        // A death is counted here rather than in the state, because the state
        // is thrown away when the stage ends but the death still happened.
        if (current.isDead()) {
            deaths++;
        }

        if (isStageComplete()) {
            advance();
        }
    }

    /** Advances the run by one tick without the player moving. */
    public void tick() {
        tick(null);
    }

    /**
     * Moves on to the next stage, or finishes the level.
     *
     * <p>The diamonds in the stage that was just finished are banked, so they
     * survive into the results screen. Without that, the last diamond of a
     * stage would be lost the moment the player walked through the exit,
     * because it was never at a checkpoint.
     */
    private void advance() {
        state().diamonds().reachCheckpoint();

        if (stageIndex + 1 < level.stageCount()) {
            stageIndex++;
            stageStates.add(new StageState(level.stage(stageIndex)));
        } else {
            complete = true;
        }
    }

    /**
     * Leaves the level without finishing it.
     *
     * <p>Used when the player quits to the menu. An abandoned level does not
     * count as completed, so it does not unlock the next one.
     */
    public void abandon() {
        abandoned = true;
    }

    /**
     * The result of the level, for the results screen.
     *
     * <p>Only meaningful once the level is complete.
     */
    public LevelResult result() {
        return new LevelResult(level.name(), diamondsCollected(), totalDiamonds(),
                totalTicks, deaths);
    }
}
