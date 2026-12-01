package com.diamondrush.core.entities;

import com.diamondrush.core.GameConfig;
import com.diamondrush.core.level.BossSpec;
import com.diamondrush.core.model.Pos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the Guardian: the boss that walks a route and can only be hurt
 * while it is standing still.
 */
class BossTest {

    /** A short route: the boss walks to (2,0) and back again. */
    private static BossSpec shortRoute() {
        return new BossSpec(new Pos(0, 0), List.of(new Pos(0, 0), new Pos(2, 0)));
    }

    /** A boss that does not move at all. */
    private static BossSpec stillBoss() {
        return new BossSpec(new Pos(3, 3), List.of(new Pos(3, 3)));
    }

    /** Runs the boss forward until it opens up, or gives up after a while. */
    private static void runUntilOpen(Boss boss, int maxTicks) {
        for (int i = 0; i < maxTicks && !boss.isVulnerable(); i++) {
            boss.tick();
        }
    }

    @Test
    void aNewBossHasFullHealth() {
        Boss boss = new Boss(shortRoute());

        assertEquals(GameConfig.BOSS_HEALTH, boss.health());
        assertEquals(GameConfig.BOSS_HEALTH, boss.maxHealth());
        assertFalse(boss.isDefeated());
    }

    @Test
    void aNewBossIsClosed() {
        Boss boss = new Boss(shortRoute());

        assertFalse(boss.isVulnerable(),
                "The boss starts with its plates shut");
    }

    @Test
    void aNewBossIsNotHurtByASwing() {
        Boss boss = new Boss(shortRoute());

        assertFalse(boss.hurt(), "A closed boss cannot be hurt");
        assertEquals(GameConfig.BOSS_HEALTH, boss.health());
    }

    @Test
    void theBossStartsOnItsFirstWaypoint() {
        Boss boss = new Boss(shortRoute());

        assertEquals(new Pos(0, 0), boss.position());
    }

    @Test
    void theBossWalksToTheNextWaypoint() {
        Boss boss = new Boss(shortRoute());

        for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS; i++) {
            boss.tick();
        }

        assertEquals(new Pos(2, 0), boss.position(),
                "The boss should have walked to the far waypoint");
    }

    @Test
    void theBossOpensUpWhenItReachesAWaypoint() {
        Boss boss = new Boss(shortRoute());

        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);

        assertTrue(boss.isVulnerable(),
                "The boss opens up when it stops at a waypoint");
        assertEquals(new Pos(2, 0), boss.position());
    }

    @Test
    void theBossClosesUpAgainAfterTheWindow() {
        Boss boss = new Boss(shortRoute());
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);

        for (int i = 0; i < GameConfig.BOSS_VULNERABLE_TICKS; i++) {
            boss.tick();
        }

        assertFalse(boss.isVulnerable(), "The window closes again");
    }

    @Test
    void theBossCanBeHurtWhileItIsOpen() {
        Boss boss = new Boss(shortRoute());
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);

        assertTrue(boss.hurt());
        assertEquals(GameConfig.BOSS_HEALTH - 1, boss.health());
    }

    @Test
    void theBossDiesAfterEnoughHits() {
        Boss boss = new Boss(shortRoute());

        for (int hit = 0; hit < GameConfig.BOSS_HEALTH; hit++) {
            runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);
            assertTrue(boss.hurt(), "Hit " + (hit + 1) + " should land");
        }

        assertTrue(boss.isDefeated());
        assertEquals(0, boss.health());
    }

    @Test
    void aDeadBossCannotBeHurt() {
        Boss boss = new Boss(shortRoute(), 1);
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);
        assertTrue(boss.hurt());

        assertFalse(boss.hurt(), "A dead boss cannot be hurt again");
    }

    @Test
    void aDeadBossStopsMoving() {
        Boss boss = new Boss(shortRoute(), 1);
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);
        boss.hurt();
        Pos where = boss.position();

        for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS * 3; i++) {
            boss.tick();
        }

        assertEquals(where, boss.position(), "A dead boss does not walk");
    }

    @Test
    void theBossWalksBackAlongItsRoute() {
        Boss boss = new Boss(shortRoute());

        // Walk to the far end and wait for it to open up.
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);
        assertEquals(new Pos(2, 0), boss.position());

        // The window closes and the boss sets off again.
        for (int i = 0; i < GameConfig.BOSS_VULNERABLE_TICKS; i++) {
            boss.tick();
        }
        for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS; i++) {
            boss.tick();
        }

        assertEquals(new Pos(0, 0), boss.position(),
                "The boss walks back the way it came");
    }

    @Test
    void aBossWithNoRouteJustSitsAndStaysOpen() {
        Boss boss = new Boss(stillBoss());

        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);

        assertTrue(boss.isVulnerable(),
                "A boss with nowhere to walk stays open, so it can be fought");
        assertEquals(new Pos(3, 3), boss.position());
    }

    @Test
    void theVulnerableProgressRunsFromZeroToOne() {
        Boss boss = new Boss(stillBoss());
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);

        assertEquals(0f, boss.vulnerableProgress(), 0.01f,
                "The window starts at the beginning");

        for (int i = 0; i < GameConfig.BOSS_VULNERABLE_TICKS; i++) {
            boss.tick();
        }
        assertEquals(0f, boss.vulnerableProgress(), 0.01f,
                "A closed boss has no progress to show");
    }

    @Test
    void theBossKeepsItsPreviousPositionWhileItWalks() {
        Boss boss = new Boss(shortRoute());

        for (int i = 0; i < GameConfig.BOSS_MOVE_TICKS; i++) {
            boss.tick();
        }

        assertTrue(boss.isMoving(), "The boss is between two tiles");
        assertEquals(new Pos(0, 0), boss.previousPosition());
        assertEquals(new Pos(2, 0), boss.position());
    }

    @Test
    void aRestoredBossKeepsItsHealth() {
        Boss boss = new Boss(shortRoute());
        runUntilOpen(boss, GameConfig.BOSS_MOVE_TICKS + 5);
        boss.hurt();
        int health = boss.health();

        Boss restored = new Boss(shortRoute());
        restored.restoreTo(1, new Pos(2, 0), health, 0);

        assertEquals(health, restored.health(),
                "A boss that was hurt before the checkpoint is still hurt after it");
        assertEquals(new Pos(2, 0), restored.position());
    }

    @Test
    void aRestoredBossKeepsItsRouteIndex() {
        Boss boss = new Boss(shortRoute());

        boss.restoreTo(1, new Pos(2, 0), GameConfig.BOSS_HEALTH, 0);

        assertEquals(1, boss.routeIndex());
    }
}
