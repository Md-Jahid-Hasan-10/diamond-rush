package com.diamondrush.core.level;

/**
 * Thrown when a level file cannot be understood.
 *
 * <p>The message always says what was wrong and where, because the person
 * fixing it is editing a text file by hand and needs to know which line to
 * look at.
 */
public class LevelFormatException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LevelFormatException(String message) {
        super(message);
    }
}
