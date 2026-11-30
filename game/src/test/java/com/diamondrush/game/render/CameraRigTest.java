package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the camera.
 *
 * <p>An {@link OrthographicCamera} is a plain object and does not need a
 * graphics context, so these tests run in a normal terminal. The natives do
 * have to be loaded, because updating the camera's frustum uses them.
 */
class CameraRigTest {

    private static final float TILE = 32f;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    /** A camera looking at a 20 x 12 tile stage, viewing 10 x 6 tiles. */
    private static CameraRig rig() {
        OrthographicCamera camera = new OrthographicCamera();
        camera.position.set(0f, 0f, 0f);
        CameraRig rig = new CameraRig(camera, TILE);
        rig.setStageSize(20f, 12f);
        rig.setViewSize(10f * TILE, 6f * TILE);
        return rig;
    }

    @Test
    void theCameraMovesTowardsTheTargetRatherThanSnapping() {
        CameraRig rig = rig();

        // A target inside the stage, so the clamp does not interfere.
        float targetX = 8f * TILE;
        float targetY = 6f * TILE;

        rig.follow(targetX, targetY, 0.1f);

        // The camera should have moved part of the way, not all the way and
        // not not at all.
        assertTrue(rig.camera().position.x > 0f && rig.camera().position.x < targetX,
                "The camera should ease towards the target, not snap to it");
    }

    @Test
    void theCameraNeverLeavesTheStage() {
        CameraRig rig = rig();

        // Try to follow a target far off the right edge of the stage.
        rig.follow(10000f, 10000f, 1f);

        // The stage is 20 tiles wide and the view is 10 tiles wide, so the
        // camera's centre can get no further right than 15 tiles.
        assertTrue(rig.camera().position.x <= 15f * TILE + 0.001f,
                "The camera should stop at the right edge of the stage");
        assertTrue(rig.camera().position.y <= 9f * TILE + 0.001f,
                "The camera should stop at the top edge of the stage");
    }

    @Test
    void theCameraStaysInsideTheLeftAndBottomEdges() {
        CameraRig rig = rig();

        rig.follow(-10000f, -10000f, 1f);

        // The camera's centre can get no further left or down than 5 tiles.
        assertTrue(rig.camera().position.x >= 5f * TILE - 0.001f,
                "The camera should stop at the left edge of the stage");
        assertTrue(rig.camera().position.y >= 3f * TILE - 0.001f,
                "The camera should stop at the bottom edge of the stage");
    }

    @Test
    void aStageSmallerThanTheViewIsCentred() {
        OrthographicCamera camera = new OrthographicCamera();
        CameraRig rig = new CameraRig(camera, TILE);
        rig.setStageSize(4f, 3f);
        rig.setViewSize(10f * TILE, 6f * TILE);

        rig.follow(0f, 0f, 1f);

        // The stage is smaller than the view, so there is nothing to scroll
        // and the camera sits in the middle of the stage.
        assertEquals(2f * TILE, camera.position.x, 0.001f);
        assertEquals(1.5f * TILE, camera.position.y, 0.001f);
    }

    @Test
    void aShakeDecaysBackToNothing() {
        CameraRig rig = rig();

        // The middle of the stage, so the camera can actually sit there.
        float targetX = 10f * TILE;
        float targetY = 6f * TILE;

        rig.shake(8f);
        rig.follow(targetX, targetY, 0.016f);

        // The shake offsets the camera, so after applying it the position
        // should be off from the target.
        rig.applyAndUpdate();
        assertTrue(Math.abs(rig.camera().position.x - targetX) > 0.0001f
                        || Math.abs(rig.camera().position.y - targetY) > 0.0001f,
                "The camera should be shaking");

        // Let it fade out.
        for (int i = 0; i < 120; i++) {
            rig.follow(targetX, targetY, 0.016f);
        }
        rig.applyAndUpdate();

        // With the shake gone the camera is back exactly on the target.
        assertEquals(targetX, rig.camera().position.x, 0.001f);
        assertEquals(targetY, rig.camera().position.y, 0.001f);
    }

    @Test
    void theShakeDoesNotDragTheCameraAwayFromThePlayer() {
        CameraRig rig = rig();
        float targetX = 8f * TILE;
        float targetY = 6f * TILE;

        // Shake for a while while the camera is following a fixed target.
        for (int i = 0; i < 60; i++) {
            rig.follow(targetX, targetY, 0.016f);
            rig.applyAndUpdate();
        }

        // The camera should still be near the target. If the shake were
        // added to the camera's real position, it would have drifted away.
        assertTrue(Math.abs(rig.camera().position.x - targetX) < 2f * TILE,
                "The shake should not pull the camera away from the player");
        assertTrue(Math.abs(rig.camera().position.y - targetY) < 2f * TILE,
                "The shake should not pull the camera away from the player");
    }

    @Test
    void theCameraReturnsToTheTargetOnceTheShakeIsOver() {
        CameraRig rig = rig();
        float targetX = 10f * TILE;
        float targetY = 6f * TILE;

        rig.shake(8f);
        for (int i = 0; i < 240; i++) {
            rig.follow(targetX, targetY, 0.016f);
            rig.applyAndUpdate();
        }

        // Once the shake has faded, the camera sits exactly on the player.
        assertEquals(targetX, rig.camera().position.x, 0.001f);
        assertEquals(targetY, rig.camera().position.y, 0.001f);
    }
}
