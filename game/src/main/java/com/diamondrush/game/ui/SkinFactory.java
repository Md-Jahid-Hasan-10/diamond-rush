package com.diamondrush.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.diamondrush.game.render.Palette;

/**
 * Builds the UI {@link Skin} in Java, with no {@code skin.json}, no bitmap font
 * file and no atlas.
 *
 * <p>The classic libGDX way to style a UI is a JSON skin file plus a font
 * atlas, and every key in the JSON has to match a name exactly or you get a
 * widget that renders as an invisible black box. Building the skin in code
 * avoids that whole class of problem: there is nothing to mismatch.
 *
 * <p>All the panels and buttons are {@link NinePatch}es over a small
 * generated texture, so they stretch to any size without distorting and
 * without needing an image file.
 *
 * <p>Later, when you want a richer look, you can replace these drawables with
 * atlas regions and the widget code will not change at all.
 */
public final class SkinFactory {

    /** Side length of the small textures the panels are built from. */
    private static final int PATCH_SIZE = 9;

    private final Skin skin;

    /**
     * @param bodyFont the clean sans-serif used for body text
     * @param titleFont the pixel font used for the title and headings
     */
    public SkinFactory(BitmapFont bodyFont, BitmapFont titleFont) {
        this.skin = new Skin();
        build(bodyFont, titleFont);
    }

    public Skin skin() {
        return skin;
    }

    private void build(BitmapFont font, BitmapFont titleFont) {
        // --- Drawables ----------------------------------------------------
        // These are kept as local variables and used directly, rather than
        // being looked up from the skin by name. The Skin stores resources
        // under their concrete class, so a NinePatchDrawable saved under
        // "buttonUp" would not be found by getDrawable("buttonUp").
        NinePatchDrawable panel = new NinePatchDrawable(
                new NinePatch(panelTexture(Palette.UI_PANEL, Palette.UI_BORDER), 4, 4, 4, 4));
        NinePatchDrawable panelDark = new NinePatchDrawable(
                new NinePatch(panelTexture(Palette.UI_BACKGROUND, Palette.UI_PANEL_LIGHT), 4, 4, 4, 4));
        NinePatchDrawable buttonUp = new NinePatchDrawable(
                new NinePatch(buttonTexture(Palette.UI_PANEL_LIGHT, Palette.UI_PANEL), 4, 4, 4, 4));
        NinePatchDrawable buttonDown = new NinePatchDrawable(
                new NinePatch(buttonTexture(Palette.UI_PANEL, Palette.UI_PANEL_LIGHT), 4, 4, 4, 4));
        NinePatchDrawable buttonDisabled = new NinePatchDrawable(
                new NinePatch(buttonTexture(Palette.UI_PANEL, Palette.UI_BACKGROUND), 4, 4, 4, 4));
        NinePatchDrawable progressBack = new NinePatchDrawable(
                new NinePatch(solidTexture(Palette.UI_BACKGROUND), 4, 4, 4, 4));
        NinePatchDrawable progressFill = new NinePatchDrawable(
                new NinePatch(solidTexture(Palette.DANGER), 4, 4, 4, 4));

        // --- Buttons ------------------------------------------------------
        TextButton.TextButtonStyle buttonStyle =
                new TextButton.TextButtonStyle(buttonUp, buttonDown, buttonDown, font);
        buttonStyle.fontColor = Palette.toColor(Palette.TEXT);
        buttonStyle.downFontColor = Palette.toColor(Palette.TEXT_GOLD);
        buttonStyle.overFontColor = Palette.toColor(Palette.TEXT_GOLD);
        buttonStyle.disabledFontColor = Palette.toColor(Palette.TEXT_LOCKED);
        skin.add("button", buttonStyle);

        // A separate style for the main menu choices so we can change the
        // look of the menu without touching every other button.
        TextButton.TextButtonStyle menuStyle = new TextButton.TextButtonStyle(buttonStyle);
        menuStyle.font = font;
        skin.add("menuButton", menuStyle);

        // --- Labels -------------------------------------------------------
        skin.add("label", new Label.LabelStyle(font, Palette.toColor(Palette.TEXT)));
        skin.add("title", new Label.LabelStyle(titleFont, Palette.toColor(Palette.TEXT_GOLD)));
        skin.add("heading", new Label.LabelStyle(titleFont, Palette.toColor(Palette.TEXT)));
        skin.add("labelDim", new Label.LabelStyle(font, Palette.toColor(Palette.TEXT_DIM)));
        skin.add("labelAccent", new Label.LabelStyle(font, Palette.toColor(Palette.ACCENT)));

        // --- Progress bar (the boss health bar) ----------------------------
        // Note: in libGDX a ProgressBar's second drawable is the *knob*,
        // which is what slides to show the filled portion.
        ProgressBar.ProgressBarStyle barStyle = new ProgressBar.ProgressBarStyle(
                progressBack, progressFill);
        skin.add("bar", barStyle);

        // The panels are kept here rather than in the skin because screens
        // that want one can ask for it by this method.
        this.panelDrawable = panel;
        this.panelDarkDrawable = panelDark;
        this.buttonUpDrawable = buttonUp;
        this.buttonDownDrawable = buttonDown;
        this.buttonDisabledDrawable = buttonDisabled;
    }

    private NinePatchDrawable panelDrawable;
    private NinePatchDrawable panelDarkDrawable;
    private NinePatchDrawable buttonUpDrawable;
    private NinePatchDrawable buttonDownDrawable;
    private NinePatchDrawable buttonDisabledDrawable;

    /** The standard dark panel, for dialogs and popups. */
    public NinePatchDrawable panel() {
        return panelDrawable;
    }

    /** A darker panel, for overlays behind the pause menu. */
    public NinePatchDrawable panelDark() {
        return panelDarkDrawable;
    }

    public NinePatchDrawable buttonUp() {
        return buttonUpDrawable;
    }

    public NinePatchDrawable buttonDown() {
        return buttonDownDrawable;
    }

    public NinePatchDrawable buttonDisabled() {
        return buttonDisabledDrawable;
    }

    /**
     * Builds a 3x3 texture that becomes a NinePatch panel.
     *
     * <p>NinePatch needs a 3x3 grid: corners, edges and a middle. We paint a
     * one-pixel border in a lighter tone on the top and left, and a darker one
     * on the bottom and right, so every panel gets a consistent lit-from-the-
     * top-left look that matches the rest of the game art.
     */
    private Texture panelTexture(int fill, int border) {
        Pixmap p = new Pixmap(PATCH_SIZE, PATCH_SIZE, Pixmap.Format.RGBA8888);
        p.setColor(fill);
        p.fill();
        p.setColor(border);
        // Top and left edges catch the light.
        p.drawLine(0, PATCH_SIZE - 1, PATCH_SIZE - 1, PATCH_SIZE - 1);
        p.drawLine(0, 0, 0, PATCH_SIZE - 1);
        p.setColor(Palette.shade(border, 0.6f));
        // Bottom and right edges fall into shadow.
        p.drawLine(0, 0, PATCH_SIZE - 1, 0);
        p.drawLine(PATCH_SIZE - 1, 0, PATCH_SIZE - 1, PATCH_SIZE - 1);
        Texture t = new Texture(p);
        p.dispose();
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return t;
    }

    /** A button texture with the same lighting rules as the panels. */
    private Texture buttonTexture(int top, int bottom) {
        Pixmap p = new Pixmap(PATCH_SIZE, PATCH_SIZE, Pixmap.Format.RGBA8888);
        p.setColor(bottom);
        p.fill();
        p.setColor(top);
        p.drawLine(0, PATCH_SIZE - 1, PATCH_SIZE - 1, PATCH_SIZE - 1);
        p.drawLine(0, 0, 0, PATCH_SIZE - 1);
        p.setColor(Palette.shade(bottom, 0.6f));
        p.drawLine(0, 0, PATCH_SIZE - 1, 0);
        p.drawLine(PATCH_SIZE - 1, 0, PATCH_SIZE - 1, PATCH_SIZE - 1);
        Texture t = new Texture(p);
        p.dispose();
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return t;
    }

    /** A flat 3x3 texture in a single colour. */
    private Texture solidTexture(int argb) {
        Pixmap p = new Pixmap(PATCH_SIZE, PATCH_SIZE, Pixmap.Format.RGBA8888);
        p.setColor(argb);
        p.fill();
        Texture t = new Texture(p);
        p.dispose();
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return t;
    }

    /** Converts a palette int to a libGDX {@link Color}. */
    public static Color color(int argb) {
        return Palette.toColor(argb);
    }
}
