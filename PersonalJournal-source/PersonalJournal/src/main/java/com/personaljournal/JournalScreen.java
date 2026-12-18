package com.personaljournal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The open book. Left page: list of notes. Right page: title + writing area + buttons. */
public final class JournalScreen extends Screen {
    private static final int INK = 0xFF2E1D0F;
    private static final int INK_SOFT = 0xFF7A5A36;
    private static final int GOLD = 0xFFB8932F;
    private static final int ROW_H = 15;
    private static final long AUTOSAVE_DELAY_MS = 700;

    private final Screen parent;
    private final JournalStore store = JournalStore.get();

    private Note selected;
    private EditBox titleBox;
    private MultiLineEditBox bodyBox;
    private BookButton deleteButton;
    private boolean suppress;
    private long dirtyAt;
    private long confirmUntil;
    private int scrollRow;

    // layout
    private int bx, by, bw, bh, mid, pageTop, pageBottom, leftX0, leftX1, rightX0, rightX1;
    private int listX0, listY0, listX1, listY1;

    private record Speck(int x, int y, int w, int h, int color) { }
    private final List<Speck> specks = new ArrayList<>();

    public JournalScreen(Screen parent) {
        super(Component.literal("Personal Journal"));
        this.parent = parent;
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void init() {
        bx = 10; by = 10; bw = width - 20; bh = height - 20;
        mid = bx + bw / 2;
        pageTop = by + 16; pageBottom = by + bh - 16;
        leftX0 = bx + 16; leftX1 = mid - 4;
        rightX0 = mid + 4; rightX1 = bx + bw - 16;
        listX0 = leftX0 + 16; listX1 = leftX1 - 18;
        listY0 = pageTop + 38; listY1 = pageBottom - 14;

        int rx = rightX0 + 16, rw = rightX1 - rightX0 - 32;
        titleBox = new EditBox(font, rx, pageTop + 16, rw, 14, Component.literal("Title"));
        titleBox.setBordered(false);
        titleBox.setMaxLength(80);
        titleBox.setTextColor(INK);
        titleBox.setHint(Component.literal("Title"));
        titleBox.setResponder(s -> {
            if (suppress || selected == null) return;
            selected.title = s;
            touch();
        });
        addRenderableWidget(titleBox);

        int bodyY = pageTop + 40;
        int bodyH = Math.max(40, (pageBottom - 36) - bodyY);
        bodyBox = MultiLineEditBox.builder()
                .setX(rx).setY(bodyY)
                .setPlaceholder(Component.literal("Write here..."))
                .setTextColor(INK).setCursorColor(INK)
                .setShowBackground(false).setShowDecorations(false)
                .build(font, rw, bodyH, Component.literal("Note text"));
        bodyBox.setValueListener(s -> {
            if (suppress || selected == null) return;
            selected.body = s;
            touch();
        });
        addRenderableWidget(bodyBox);

        int btnY = pageBottom - 24, btnH = 16, gap = 6;
        int btnW = (rw - gap * 2) / 3;
        addRenderableWidget(new BookButton(rx, btnY, btnW, btnH, "New Note", this::newNote));
        deleteButton = addRenderableWidget(new BookButton(rx + btnW + gap, btnY, btnW, btnH, "Delete Note", this::deletePressed));
        addRenderableWidget(new BookButton(rx + (btnW + gap) * 2, btnY, btnW, btnH, "Close", this::onClose));

        buildSpecks();
        if (selected != null && !store.notes().contains(selected)) selected = null;
        select(selected);
    }

    private void buildSpecks() {
        specks.clear();
        Random r = new Random(1337);
        // leather grain on the cover
        for (int i = 0; i < 500; i++) {
            int x = bx + r.nextInt(bw), y = by + r.nextInt(bh);
            specks.add(new Speck(x, y, 1 + r.nextInt(2), 1, r.nextBoolean() ? 0x22000000 : 0x14B07A45));
        }
        // paper wear on both pages
        int[][] pages = {{leftX0, leftX1}, {rightX0, rightX1}};
        for (int[] p : pages) {
            int area = (p[1] - p[0]) * (pageBottom - pageTop);
            for (int i = 0; i < area / 160; i++) {
                int x = p[0] + 2 + r.nextInt(Math.max(1, p[1] - p[0] - 4));
                int y = pageTop + 2 + r.nextInt(Math.max(1, pageBottom - pageTop - 4));
                int c = switch (r.nextInt(3)) {
                    case 0 -> 0x1C8A6A3A;
                    case 1 -> 0x14FFF4D2;
                    default -> 0x108A5A2A;
                };
                specks.add(new Speck(x, y, 1 + r.nextInt(3), 1 + r.nextInt(2), c));
            }
        }
    }

    // ------------------------------------------------------------------ note actions

    private void select(Note n) {
        selected = n;
        confirmUntil = 0;
        suppress = true;
        titleBox.setValue(n == null ? "" : n.title);
        bodyBox.setValue(n == null ? "" : n.body);
        suppress = false;
        titleBox.visible = titleBox.active = n != null;
        bodyBox.visible = bodyBox.active = n != null;
        deleteButton.active = n != null;
        ensureVisible();
    }

    private void newNote() {
        Note n = store.create();
        select(n);
        scrollRow = 0;
        touch();
        setFocused(titleBox);
        titleBox.setFocused(true);
    }

    private void deletePressed() {
        if (selected == null) return;
        long now = System.currentTimeMillis();
        if (now > confirmUntil) {
            confirmUntil = now + 3000; // first click arms, second click deletes
            return;
        }
        List<Note> list = store.notes();
        int idx = list.indexOf(selected);
        store.remove(selected);
        Note next = list.isEmpty() ? null : list.get(Math.min(idx, list.size() - 1));
        select(next);
        store.save();
        dirtyAt = 0;
    }

    private void touch() {
        if (selected != null) selected.modified = System.currentTimeMillis();
        dirtyAt = System.currentTimeMillis();
        confirmUntil = 0;
    }

    private int visibleRows() { return Math.max(1, (listY1 - listY0) / ROW_H); }

    private void clampScroll() {
        int max = Math.max(0, store.notes().size() - visibleRows());
        scrollRow = Math.max(0, Math.min(max, scrollRow));
    }

    private void ensureVisible() {
        if (selected == null) return;
        int i = store.notes().indexOf(selected);
        if (i < scrollRow) scrollRow = i;
        if (i >= scrollRow + visibleRows()) scrollRow = i - visibleRows() + 1;
        clampScroll();
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if (dirtyAt != 0 && now - dirtyAt >= AUTOSAVE_DELAY_MS) {
            store.save();
            dirtyAt = 0;
        }
        if (deleteButton != null) {
            deleteButton.setMessage(Component.literal(now < confirmUntil ? "Sure?" : "Delete Note"));
        }
    }

    @Override
    public void removed() {
        if (dirtyAt != 0) { store.save(); dirtyAt = 0; }
        super.removed();
    }

    @Override
    public void onClose() {
        ScreenOpener.open(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();
        if (mx >= listX0 - 6 && mx < listX1 && my >= listY0 && my < listY1) {
            int row = scrollRow + (int) ((my - listY0) / ROW_H);
            List<Note> list = store.notes();
            if (row >= 0 && row < list.size()) {
                select(list.get(row));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < mid && mouseY >= listY0 && mouseY < listY1) {
            scrollRow -= (int) Math.signum(scrollY) * 2;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ------------------------------------------------------------------ drawing

    /** Draws the book itself; vanilla then draws the text boxes and buttons on top of it. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Ui.fill(g, 0, 0, width, height, 0xE0120A05); // dim room

        // cover
        Ui.fill(g, bx, by, bx + bw, by + bh, 0xFF2B170B);
        Ui.fill(g, bx + 2, by + 2, bx + bw - 2, by + bh - 2, 0xFF3E2414);
        for (Speck s : specks.subList(0, Math.min(500, specks.size()))) {
            Ui.fill(g, s.x, s.y, s.x + s.w, s.y + s.h, s.color);
        }
        Ui.outline(g, bx + 6, by + 6, bx + bw - 6, by + bh - 6, GOLD);
        int[][] corners = {{bx + 6, by + 6}, {bx + bw - 9, by + 6}, {bx + 6, by + bh - 9}, {bx + bw - 9, by + bh - 9}};
        for (int[] c : corners) Ui.fill(g, c[0], c[1], c[0] + 3, c[1] + 3, 0xFFD9B04A);

        // pages
        drawPage(g, leftX0, leftX1);
        drawPage(g, rightX0, rightX1);

        // spine shadow
        for (int d = 0; d < 12; d++) {
            int a = (int) (0x70 * (1 - d / 12.0)) << 24;
            Ui.fill(g, mid - 1 - d, pageTop, mid - d, pageBottom, a | 0x2A1608);
            Ui.fill(g, mid + d, pageTop, mid + d + 1, pageBottom, a | 0x2A1608);
        }
        Ui.fill(g, mid - 1, pageTop, mid + 1, pageBottom, 0xFF24130A);

        // paper wear
        for (Speck s : specks.subList(Math.min(500, specks.size()), specks.size())) {
            Ui.fill(g, s.x, s.y, s.x + s.w, s.y + s.h, s.color);
        }
    }

    private void drawPage(GuiGraphicsExtractor g, int x0, int x1) {
        Ui.fill(g, x0, pageTop, x1, pageBottom, 0xFFE6D2A4);
        Ui.fill(g, x0 + 3, pageTop + 3, x1 - 3, pageBottom - 3, 0xFFEBDBB1);
        // aged, darker edges
        for (int i = 0; i < 6; i++) {
            int a = (0x38 - i * 6) << 24;
            Ui.outline(g, x0 + i, pageTop + i, x1 - i, pageBottom - i, a | 0x7A4E22);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);

        // ---- left page
        Ui.text(g, font, "Notes", leftX0 + 16, pageTop + 14, INK);
        Ui.fill(g, leftX0 + 16, pageTop + 28, leftX1 - 16, pageTop + 29, GOLD);

        List<Note> list = store.notes();
        clampScroll();
        int rows = visibleRows();
        for (int i = 0; i < rows && scrollRow + i < list.size(); i++) {
            Note n = list.get(scrollRow + i);
            int y = listY0 + i * ROW_H;
            if (n == selected) Ui.fill(g, listX0 - 6, y, listX1, y + ROW_H - 1, 0x40803E10);
            String t = n.title.isBlank() ? "Untitled" : n.title.strip();
            t = font.plainSubstrByWidth(t, listX1 - listX0 - 12);
            int c = n.title.isBlank() ? INK_SOFT : INK;
            Ui.text(g, font, "\u2022", listX0, y + 3, GOLD);
            Ui.text(g, font, t, listX0 + 8, y + 3, c);
        }
        if (list.isEmpty()) {
            Ui.text(g, font, "No notes yet.", listX0, listY0 + 3, INK_SOFT);
        }
        if (list.size() > rows) { // slim scroll bar
            int trackH = listY1 - listY0;
            int thumbH = Math.max(12, trackH * rows / list.size());
            int thumbY = listY0 + (trackH - thumbH) * scrollRow / Math.max(1, list.size() - rows);
            Ui.fill(g, leftX1 - 12, listY0, leftX1 - 10, listY1, 0x30000000);
            Ui.fill(g, leftX1 - 12, thumbY, leftX1 - 10, thumbY + thumbH, 0xFF8A6A2C);
        }

        // ---- right page
        if (selected == null) {
            Ui.centered(g, font, "Choose a note, or begin a new one.", (rightX0 + rightX1) / 2, pageTop + 60, INK_SOFT);
        } else {
            Ui.fill(g, rightX0 + 16, pageTop + 32, rightX1 - 16, pageTop + 33, GOLD);
            Ui.fill(g, rightX0 + 16, pageBottom - 30, rightX1 - 16, pageBottom - 29, 0x60B8932F);
        }
        boolean err = store.hasFailed();
        boolean busy = dirtyAt != 0 || store.isSaving();
        String status = err ? "Could not save!" : busy ? "Saving..." : "Saved";
        int sc = err ? 0xFF9B2A1A : busy ? INK_SOFT : 0xFF4F6B2E;
        Ui.text(g, font, status, rightX1 - 16 - font.width(status), pageTop + 4, sc);
    }
}
