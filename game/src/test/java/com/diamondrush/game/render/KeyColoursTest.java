package com.diamondrush.game.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyColoursTest {

    @Test
    void aKnownColourNameHasAColour() {
        assertTrue(KeyColours.isKnown("red"));
        assertTrue(KeyColours.isKnown("blue"));
        assertTrue(KeyColours.isKnown("green"));
    }

    @Test
    void theNameIsNotCaseSensitive() {
        assertEquals(KeyColours.colourOf("red"), KeyColours.colourOf("RED"));
    }

    @Test
    void differentColoursGetDifferentColours() {
        assertFalse(KeyColours.colourOf("red") == KeyColours.colourOf("blue"));
    }

    @Test
    void anUnknownColourFallsBackToGold() {
        assertFalse(KeyColours.isKnown("bronze"));
        assertEquals(Palette.TEXT_GOLD, KeyColours.colourOf("bronze"));
    }

    @Test
    void aMissingColourFallsBackToGold() {
        assertEquals(Palette.TEXT_GOLD, KeyColours.colourOf(null));
    }
}
