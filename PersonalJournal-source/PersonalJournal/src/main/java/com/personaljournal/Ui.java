package com.personaljournal;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Every drawing call the mod makes goes through here. If a Minecraft update renames a GUI
 * draw method, this is the only file that needs touching.
 */
public final class Ui {
    private Ui() { }

    public static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) {
        g.fill(x0, y0, x1, y1, argb);
    }

    public static void outline(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) {
        g.fill(x0, y0, x1, y0 + 1, argb);
        g.fill(x0, y1 - 1, x1, y1, argb);
        g.fill(x0, y0 + 1, x0 + 1, y1 - 1, argb);
        g.fill(x1 - 1, y0 + 1, x1, y1 - 1, argb);
    }

    public static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int argb) {
        g.text(font, s, x, y, argb, false);
    }

    public static void centered(GuiGraphicsExtractor g, Font font, String s, int cx, int y, int argb) {
        text(g, font, s, cx - font.width(s) / 2, y, argb);
    }
}
