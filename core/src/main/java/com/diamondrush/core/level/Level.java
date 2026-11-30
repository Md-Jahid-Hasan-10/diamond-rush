package com.diamondrush.core.level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A whole level: a name and one or more stages.
 *
 * <p>Stages are played in order. The last stage of a level is the boss
 * arena.
 */
public final class Level {

    private final String name;
    private final List<Stage> stages = new ArrayList<>();

    public Level(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public List<Stage> stages() {
        return Collections.unmodifiableList(stages);
    }

    public int stageCount() {
        return stages.size();
    }

    /** The stage at an index. */
    public Stage stage(int index) {
        return stages.get(index);
    }

    /**
     * The total number of diamonds across every stage in the level.
     *
     * <p>The level result screen shows this as the "out of" number.
     */
    public int totalDiamonds() {
        int total = 0;
        for (Stage stage : stages) {
            total += stage.totalDiamonds();
        }
        return total;
    }

    public void addStage(Stage stage) {
        stages.add(stage);
    }
}
