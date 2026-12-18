package com.personaljournal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A leather label with a gold edge, used for the journal's own buttons. */
public final class BookButton extends AbstractWidget {
    private final Runnable action;

    public BookButton(int x, int y, int w, int h, String label, Runnable action) {
        super(x, y, w, h, Component.literal(label));
        this.action = action;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        boolean hot = active && isHoveredOrFocused();
        int x0 = getX(), y0 = getY(), x1 = x0 + getWidth(), y1 = y0 + getHeight();
        Ui.fill(g, x0, y0, x1, y1, !active ? 0xFF3A2A1C : hot ? 0xFF5E3A1F : 0xFF4A2C17);
        Ui.outline(g, x0, y0, x1, y1, !active ? 0xFF6B5A3A : hot ? 0xFFE0BC55 : 0xFFB8932F);
        var font = Minecraft.getInstance().font;
        String s = getMessage().getString();
        Ui.centered(g, font, s, x0 + getWidth() / 2, y0 + (getHeight() - 8) / 2 + 1, active ? 0xFFEBDDB4 : 0xFF8F7C5A);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (active) action.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
