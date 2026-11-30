package com.diamondrush.game.render;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.math.MathUtils;

/**
 * The camera that follows the player.
 *
 * <p>Two things make a following camera feel good, and both are here:
 *
 * <ul>
 *   <li><b>It does not snap.</b> The camera moves towards the player rather
 *       than jumping to them. A camera that snaps makes the whole screen
 *       twitch every time the player moves a tile.</li>
 *   <li><b>It stops at the edges.</b> When the stage is smaller than the
 *       screen, the camera stays put instead of showing the void beyond the
 *       walls.</li>
 * </ul>
 *
 * <p>It also supports a short shake, which we will use for things like a
 * boulder landing or the boss taking a hit.
 */
public final class CameraRig {

    /**
     * How much of the remaining distance the camera covers each frame.
     *
     * <p>Higher means snappier. At 1/12 the camera covers about 8% of the
     * gap per frame, which feels like a smooth glide rather than a lag.
     */
    private static final float FOLLOW_RATE = 1f / 12f;

    private final Camera camera;
    private final float tileSize;

    /** The size of the stage in tiles, used to clamp the camera. */
    private float stageWidthTiles;
    private float stageHeightTiles;

    /** The width and height of the view in world units. */
    private float viewWidth;
    private float viewHeight;

    /** Current shake strength. Decays towards zero. */
    private float shakeAmount;
    private float shakeTime;

    /**
     * The shake offset that was added to the camera last frame.
     *
     * <p>We subtract it again before the camera moves, otherwise the shake
     * would slowly drag the camera away from the player.
     */
    private float shakeOffsetX;
    private float shakeOffsetY;

    public CameraRig(Camera camera, float tileSize) {
        this.camera = camera;
        this.tileSize = tileSize;
    }

    /**
     * Tells the camera how big the stage is.
     *
     * <p>Without this the camera would follow the player off the edge of the
     * stage into empty space.
     */
    public void setStageSize(float widthTiles, float heightTiles) {
        this.stageWidthTiles = widthTiles;
        this.stageHeightTiles = heightTiles;
    }

    /** Tells the camera how much of the world is visible. */
    public void setViewSize(float width, float height) {
        this.viewWidth = width;
        this.viewHeight = height;
        clampToStage();
    }

    /**
     * Moves the camera towards the player.
     *
     * @param targetX the player's position in world units
     * @param targetY the player's position in world units
     * @param delta   seconds since the last frame
     */
    public void follow(float targetX, float targetY, float delta) {
        // Take last frame's shake back off first. The camera's real
        // position is the one the player is being followed to; the shake is
        // only a drawing offset on top of it.
        camera.position.x -= shakeOffsetX;
        camera.position.y -= shakeOffsetY;
        shakeOffsetX = 0f;
        shakeOffsetY = 0f;

        // The camera catches up smoothly instead of snapping.
        //
        // The step is a fraction of the remaining distance, so the camera
        // slows down as it arrives rather than stopping dead. The fraction
        // depends on the frame time, which keeps the movement identical
        // whether the game runs at 30 or 144 frames per second.
        float dx = targetX - camera.position.x;
        float dy = targetY - camera.position.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance > 0.0001f) {
            // 1 - (1 - k)^(delta * 60) is the frame-rate independent version
            // of "move k of the way there this frame".
            float t = 1f - (float) Math.pow(1f - FOLLOW_RATE, delta * 60f);
            camera.position.x += dx * t;
            camera.position.y += dy * t;

            // Once the camera is close enough, snap the last bit. Without
            // this the camera creeps towards the target forever and never
            // quite arrives.
            if (Math.abs(targetX - camera.position.x) < 0.01f) {
                camera.position.x = targetX;
            }
            if (Math.abs(targetY - camera.position.y) < 0.01f) {
                camera.position.y = targetY;
            }
        }

        clampToStage();
        updateShake(delta);
    }

    /** Keeps the camera inside the stage. */
    private void clampToStage() {
        float stageWidth = stageWidthTiles * tileSize;
        float stageHeight = stageHeightTiles * tileSize;

        // If the stage is wider than the view, the camera can scroll. If it
        // is narrower, the camera centres on the stage instead.
        if (stageWidth > viewWidth) {
            camera.position.x = MathUtils.clamp(
                    camera.position.x, viewWidth * 0.5f, stageWidth - viewWidth * 0.5f);
        } else {
            camera.position.x = stageWidth * 0.5f;
        }

        if (stageHeight > viewHeight) {
            camera.position.y = MathUtils.clamp(
                    camera.position.y, viewHeight * 0.5f, stageHeight - viewHeight * 0.5f);
        } else {
            camera.position.y = stageHeight * 0.5f;
        }
    }

    /**
     * Starts a shake.
     *
     * @param amount how far the camera moves, in world units
     */
    public void shake(float amount) {
        // Take the stronger of the two, so a big hit is not cancelled by a
        // small one that happens to start afterwards.
        shakeAmount = Math.max(shakeAmount, amount);
    }

    private void updateShake(float delta) {
        if (shakeAmount <= 0.0001f) {
            shakeTime = 0f;
            return;
        }
        shakeTime += delta;
        // The shake fades out quickly. A long shake feels like the camera is
        // broken rather than hit.
        shakeAmount = Math.max(0f, shakeAmount - delta * 8f);
    }

    /**
     * Applies the shake offset to the camera and updates it.
     *
     * <p>Call this after {@link #follow} and before drawing.
     */
    public void applyAndUpdate() {
        if (shakeAmount > 0.0001f) {
            // Two different frequencies make the shake look less like a
            // regular wobble and more like an impact.
            shakeOffsetX = (float) Math.sin(shakeTime * 47f) * shakeAmount;
            shakeOffsetY = (float) Math.cos(shakeTime * 39f) * shakeAmount;
            camera.position.x += shakeOffsetX;
            camera.position.y += shakeOffsetY;
        }
        camera.update();
    }

    /** The camera itself, for the renderer to draw through. */
    public Camera camera() {
        return camera;
    }
}
