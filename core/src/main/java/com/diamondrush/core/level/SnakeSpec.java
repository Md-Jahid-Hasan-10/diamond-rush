package com.diamondrush.core.level;

import com.diamondrush.core.model.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where a snake starts and where it walks.
 *
 * <p>A snake patrols a fixed path. The path is a list of tiles it visits in
 * order. If the path is closed the snake walks back along it; if it is open
 * the snake turns around at the ends.
 */
public final class SnakeSpec {

    private final Pos start;
    private final List<Pos> path;
    private final boolean loops;

    public SnakeSpec(Pos start, List<Pos> path, boolean loops) {
        this.start = start;
        this.path = new ArrayList<>(path);
        this.loops = loops;
    }

    /** The tile the snake starts on. */
    public Pos start() {
        return start;
    }

    /** The tiles the snake walks along, in order. */
    public List<Pos> path() {
        return Collections.unmodifiableList(path);
    }

    /**
     * True if the path loops back to the start.
     *
     * <p>A looping snake walks the same way round forever. A non-looping one
     * walks to the end and then back again.
     */
    public boolean loops() {
        return loops;
    }
}
