package com.diamondrush.game.ui;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.level.BossSpec;
import com.diamondrush.core.model.Pos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the boss's health bar.
 *
 * <p>The bar's job is to tell the player two things: that there is a boss,
 * and how close it is to being beaten. These tests check that, without
 * opening a window - the bar's texture is only fetched when it is drawn.
 */
class BossBarTest {

    /** A bar that never draws, because it is never put on screen. */
    private static BossBar bar() {
        return new BossBar(() -> null);
    }

    /** A boss on a short route, so the test can hurt it. */
    private static Boss boss() {
        return new Boss(new BossSpec(new Pos(5, 1), List.of(new Pos(5, 1), new Pos(7, 1))));
    }

    @Test
    void theBarIsHiddenWhenThereIsNoBoss() {
        BossBar bar = bar();

        bar.update(null);

        assertFalse(bar.isShowing(), "A level with no boss should have no bar");
        assertFalse(bar.isVisible(), "The actor should be hidden too");
    }

    @Test
    void theBarShowsWhenThereIsABoss() {
        BossBar bar = bar();

        bar.update(boss());

        assertTrue(bar.isShowing(), "The bar should show while the boss lives");
        assertTrue(bar.isVisible(), "The actor should be visible too");
    }

    @Test
    void theBarShowsTheBossesHealth() {
        BossBar bar = bar();
        Boss boss = boss();

        bar.update(boss);

        assertEquals(GameConfig.BOSS_HEALTH, bar.health(),
                "The bar should show the boss's full health at the start");
    }

    @Test
    void theBarFollowsTheBossesHealthDown() {
        BossBar bar = bar();
        Boss boss = boss();

        bar.update(boss);
        // The boss has to be open before it can be hurt, so wait for it to
        // reach a waypoint and stop.
        for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS + 5 && !boss.isVulnerable(); i++) {
            boss.tick();
        }
        assertTrue(boss.isVulnerable(), "The boss should have opened up");
        boss.hurt();
        bar.update(boss);

        assertEquals(GameConfig.BOSS_HEALTH - 1, bar.health(),
                "The bar should shrink as the boss is hurt");
    }

    @Test
    void theBarDisappearsWhenTheBossIsDead() {
        BossBar bar = bar();
        Boss boss = boss();

        bar.update(boss);
        // Kill the boss outright. The bar only cares that the boss is
        // dead, not how it died.
        while (!boss.isDefeated()) {
            for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS + 5 && !boss.isVulnerable(); i++) {
                boss.tick();
            }
            boss.hurt();
        }
        bar.update(boss);

        assertFalse(bar.isShowing(), "The bar should go once the boss is dead");
        assertFalse(bar.isVisible(), "The actor should be hidden too");
    }

    @Test
    void theBarIsTheRightSize() {
        BossBar bar = bar();

        assertTrue(bar.getWidth() > 0f, "The bar should have a width");
        assertTrue(bar.getHeight() > 0f, "The bar should have a height");
    }
}
