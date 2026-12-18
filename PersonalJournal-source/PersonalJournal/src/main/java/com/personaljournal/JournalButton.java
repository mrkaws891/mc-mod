package com.personaljournal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The tiny brown book on the inventory screen, drawn from a 9x8 pixel map (no texture file needed). */
public final class JournalButton extends AbstractWidget {
    // . = clear, D = dark edge, B = brown cover, L = light spine, G = gold, P = page edge
    private static final String[] ART = {
            ".DDDDDDD.",
            "DLBBBBBBD",
            "DLBBGGBBD",
            "DLBBBBBBD",
            "DLBBGGBBD",
            "DLBBBBBBD",
            "DPPPPPPPD",
            ".DDDDDDD.",
    };

    public JournalButton(int x, int y) {
        super(x, y, 9, 9, Component.literal("Personal Journal"));
        setTooltip(Tooltip.create(Component.literal("Personal Journal")));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        boolean hot = isHoveredOrFocused();
        for (int row = 0; row < ART.length; row++) {
            for (int col = 0; col < 9; col++) {
                int c = switch (ART[row].charAt(col)) {
                    case 'D' -> 0xFF2B170A;
                    case 'B' -> hot ? 0xFF9A6234 : 0xFF7A4A26;
                    case 'L' -> hot ? 0xFFB47A45 : 0xFF925C32;
                    case 'G' -> 0xFFD9B04A;
                    case 'P' -> 0xFFE8D5A5;
                    default -> 0;
                };
                if (c != 0) Ui.fill(g, getX() + col, getY() + row, getX() + col + 1, getY() + row + 1, c);
            }
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        ScreenOpener.open(new JournalScreen(Minecraft.getInstance().screen));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
