package com.diamondrush.game.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the particle system.
 *
 * <p>These run without a graphics context because they only move numbers
 * around. Drawing needs a real GL context, so the drawing itself is checked
 * by looking at the game rather than by a unit test.
 */
class ParticlesTest {

    @Test
    void aBurstCreatesTheRequestedNumberOfParticles() {
        Particles particles = new Particles();

        particles.burst(10f, 10f, 8, 100f, Palette.STONE_LIGHT, 4f, 0.5f);

        assertEquals(8, particles.count());
    }

    @Test
    void particlesDieWhenTheirTimeIsUp() {
        Particles particles = new Particles();

        particles.burst(10f, 10f, 8, 100f, Palette.STONE_LIGHT, 4f, 0.5f);
        particles.update(1f);

        assertEquals(0, particles.count(), "The dust should have settled");
    }

    @Test
    void particlesThatAreStillAliveStayAlive() {
        Particles particles = new Particles();

        particles.burst(10f, 10f, 8, 100f, Palette.STONE_LIGHT, 4f, 5f);
        particles.update(0.1f);

        assertEquals(8, particles.count());
    }

    @Test
    void theParticleCountNeverRunsAway() {
        Particles particles = new Particles();

        // Far more than the pool can hold. The extra ones are dropped rather
        // than making the game crawl.
        particles.burst(10f, 10f, 1000, 100f, Palette.STONE_LIGHT, 4f, 5f);

        assertTrue(particles.count() <= 256,
                "There should never be more than 256 particles alive, but there were "
                        + particles.count());
    }

    @Test
    void aPuffCreatesTheRequestedNumberOfParticles() {
        Particles particles = new Particles();

        particles.puff(10f, 10f, 5, 100f, Palette.STONE_LIGHT, 4f, 0.5f);

        assertEquals(5, particles.count());
    }
}
