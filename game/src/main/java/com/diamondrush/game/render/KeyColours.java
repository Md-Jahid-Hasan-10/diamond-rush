package com.diamondrush.game.render;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The colours a key or a door can be.
 *
 * <p>Level files name the colour in words - {@code red}, {@code blue} - and
 * this class turns those words into the numbers the renderer draws with.
 *
 * <p>Keeping the list in one place means the key on the floor, the door it
 * opens and the icon in the HUD all use the same colour, without any of them
 * having to know about the others. A colour that is not in the list still
 * works: it falls back to gold, so a level can use a colour the game has
 * never heard of without breaking.
 */
public final class KeyColours {

    private static final Map<String, Integer> COLOURS = new LinkedHashMap<>();

    static {
        COLOURS.put("red", 0xFFE04B4B);
        COLOURS.put("blue", 0xFF5AA9E6);
        COLOURS.put("green", 0xFF5FA84A);
        COLOURS.put("yellow", 0xFFFFC24D);
        COLOURS.put("purple", 0xFFB57BDE);
        COLOURS.put("orange", 0xFFF0913F);
        COLOURS.put("white", 0xFFF0E4D0);
        COLOURS.put("black", 0xFF3A2E28);
    }

    private KeyColours() {
    }

    /**
     * The colour for a name, or gold if the name is not one we know.
     *
     * <p>The fallback matters: a level author should be able to write
     * {@code keys=bronze:4,2} without the game refusing to load it.
     */
    public static int colourOf(String name) {
        if (name == null) {
            return Palette.TEXT_GOLD;
        }
        Integer colour = COLOURS.get(name.toLowerCase());
        return colour != null ? colour : Palette.TEXT_GOLD;
    }

    /** True if the game knows this colour name. */
    public static boolean isKnown(String name) {
        return name != null && COLOURS.containsKey(name.toLowerCase());
    }
}
