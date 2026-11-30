package com.diamondrush.core.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the grid-to-world coordinate conversion.
 *
 * <p>This is the one piece of arithmetic that is easy to get backwards, so
 * it is worth pinning down.
 */
class StageGeometryTest {

    private static final float TILE = 32f;

    /** A 4 by 3 stage. */
    private static StageGeometry geometry() {
        return new StageGeometry(4, 3, TILE);
    }

    @Test
    void knowsTheSizeOfTheStageInWorldUnits() {
        StageGeometry geometry = geometry();

        assertEquals(4 * TILE, geometry.worldWidth(), 0.001f);
        assertEquals(3 * TILE, geometry.worldHeight(), 0.001f);
    }

    @Test
    void theTopRowIsAtTheTopOfTheWorld() {
        StageGeometry geometry = geometry();

        // Row 0 is the top row, so it is the highest thing in the world.
        assertEquals(2 * TILE, geometry.worldY(0), 0.001f);
        // The bottom row sits on the floor.
        assertEquals(0f, geometry.worldY(2), 0.001f);
    }

    @Test
    void rowsCountDownwards() {
        StageGeometry geometry = geometry();

        assertTrue(geometry.worldY(0) > geometry.worldY(1));
        assertTrue(geometry.worldY(1) > geometry.worldY(2));
    }

    @Test
    void theCentreOfATileIsHalfATileIn() {
        StageGeometry geometry = geometry();

        assertEquals(TILE * 0.5f, geometry.centerX(0), 0.001f);
        assertEquals(TILE * 1.5f, geometry.centerX(1), 0.001f);
        assertEquals(2 * TILE + TILE * 0.5f, geometry.centerY(0), 0.001f);
        assertEquals(TILE * 0.5f, geometry.centerY(2), 0.001f);
    }

    @Test
    void aWorldPositionMapsBackToTheSameRowAndColumn() {
        StageGeometry geometry = geometry();

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                assertEquals(row, geometry.rowAt(geometry.centerY(row)),
                        "Row " + row + " should map back to itself");
                assertEquals(column, geometry.columnAt(geometry.centerX(column)),
                        "Column " + column + " should map back to itself");
            }
        }
    }

    @Test
    void positionsOutsideTheStageAreClampedToTheEdge() {
        StageGeometry geometry = geometry();

        // Below the stage is the bottom row.
        assertEquals(2, geometry.rowAt(-100f));
        // Above the stage is the top row.
        assertEquals(0, geometry.rowAt(1000f));
        // Left of the stage is the first column.
        assertEquals(0, geometry.columnAt(-100f));
        // Right of the stage is the last column.
        assertEquals(3, geometry.columnAt(1000f));
    }
}
