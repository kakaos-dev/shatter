package dev.shatter.gui.clickgui;

import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

import java.util.ArrayList;
import java.util.List;

/** A draggable, scrollable column in the ClickGUI. Uses a simple "rows" layout shared by drawing and clicking. */
abstract class Panel {
    static final int HEADER = 18;
    static final int W = ClickGuiScreen.PANEL_W;

    final ClickGuiScreen gui;
    final String title;
    int x, y;
    boolean open = true;
    double scroll, scrollTarget;
    private int contentHeight;
    float animH = -1;
    private float hoverGlow;

    /** One line inside the panel. */
    static final class Row {
        final Object kind;
        final Object obj;
        final int extra;
        int y, h;
        Row(Object kind, Object obj, int extra, int h) { this.kind = kind; this.obj = obj; this.extra = extra; this.h = h; }
    }

    Panel(ClickGuiScreen gui, String title, int x, int y) {
        this.gui = gui;
        this.title = title;
        this.x = x;
        this.y = y;
    }

    abstract List<Row> buildRows();
    abstract void drawRow(DrawContext ctx, Row row, int rx, int ry, boolean hovered, int mx, int my);
    abstract void clickRow(Row row, int rx, int ry, double mx, double my, int button);
    abstract String countLabel();

    boolean isHiddenBySearch() { return false; }

    /** Mouse wheel over a row (e.g. slider). Return true if it was used. */
    boolean wheelRow(Row row, double v) { return false; }

    boolean scrollRow(double mx, double my, double v) {
        int top = y + HEADER;
        for (Row r : layout()) {
            int ry = top + r.y - (int) scroll;
            if (my >= ry && my < ry + r.h && my >= top && my < top + shownHeight()) return wheelRow(r, v);
        }
        return false;
    }
    boolean keyPressed(KeyInput input) { return false; }
    boolean charTyped(CharInput input) { return false; }

    private List<Row> layout() {
        List<Row> rows = buildRows();
        int cy = 0;
        for (Row r : rows) { r.y = cy; cy += r.h; }
        contentHeight = cy + 4;
        return rows;
    }

    int visibleHeight() {
        if (!open) return 0;
        int max = Math.max(60, gui.screenHeight() - y - HEADER - 28);
        return Math.min(contentHeight, max);
    }

    void scroll(double amount) {
        scrollTarget -= amount * 22;
        clampScroll();
    }

    private void clampScroll() {
        double max = Math.max(0, contentHeight - visibleHeight());
        scrollTarget = Math.max(0, Math.min(scrollTarget, max));
        scroll = Math.max(0, Math.min(scroll, max));
    }

    void clampToScreen(int sw, int sh) {
        x = Math.max(0, Math.min(x, sw - W));
        y = Math.max(ClickGuiScreen.TOP_BAR, Math.min(y, sh - HEADER - 22));
    }

    boolean headerHovered(double mx, double my) { return Render2D.hovered(mx, my, x, y, W, HEADER); }
    boolean contentHovered(double mx, double my) { return open && Render2D.hovered(mx, my, x, y + HEADER, W, shownHeight()); }

    int shownHeight() { return animH < 0 ? visibleHeight() : Math.round(animH); }
    boolean contains(double mx, double my) { return headerHovered(mx, my) || contentHovered(mx, my); }

    void render(DrawContext ctx, int mx, int my, float delta) {
        List<Row> rows = layout();
        clampScroll();
        boolean anim = dev.shatter.render.Theme.animations();
        int target = visibleHeight();
        animH = !anim || animH < 0 ? target : dev.shatter.render.Anim.smooth(animH, target, 16f);
        scroll = anim ? dev.shatter.render.Anim.smooth(scroll, scrollTarget, 18f) : scrollTarget;
        int vis = Math.round(animH);
        boolean showBody = vis > 0;
        int total = HEADER + vis + (showBody ? 2 : 0);

        // shadow + body
        Render2D.roundRect(ctx, x + 1, y + 2, W, total, 5, 0x50000000);
        Render2D.roundRect(ctx, x, y, W, total, 5, Theme.panel());
        Render2D.roundRect(ctx, x, y, W, HEADER, 5, Theme.panelHeader());
        if (showBody) Render2D.rect(ctx, x, y + HEADER - 4, x + W, y + HEADER, Theme.panelHeader());
        Render2D.roundOutline(ctx, x, y, W, total, 5, 0x22FFFFFF);
        if (showBody) Render2D.rect(ctx, x + 1, y + HEADER - 1, x + W - 1, y + HEADER, 0x30FFFFFF);

        // header: dot, title, count
        Render2D.roundRect(ctx, x + 7, y + 7, 4, 4, 2, Theme.accent(0.5f));
        Render2D.text(ctx, "§l" + title, x + 15, y + 5, Theme.TEXT);
        String count = countLabel();
        Render2D.text(ctx, count, x + W - 7 - Render2D.width(count), y + 5, Theme.TEXT_MUTED);

        if (!showBody) return;
        int top = y + HEADER;
        ctx.enableScissor(x, top, x + W, top + vis);
        boolean inside = Render2D.hovered(mx, my, x, top, W, vis);
        for (Row r : rows) {
            int ry = top + r.y - (int) scroll;
            if (ry + r.h < top || ry > top + vis) continue;
            boolean hov = inside && Render2D.hovered(mx, my, x, ry, W, r.h);
            drawRow(ctx, r, x, ry, hov, mx, my);
        }
        ctx.disableScissor();

        // scrollbar
        if (contentHeight > vis && vis > 0) {
            int barH = Math.max(12, vis * vis / contentHeight);
            int barY = top + (int) ((vis - barH) * (scroll / (contentHeight - vis)));
            Render2D.roundRect(ctx, x + W - 3, barY, 2, barH, 1, Theme.withAlpha(Theme.accent1(), 0x90));
        }
    }

    void mouseClicked(double mx, double my, int button) {
        int top = y + HEADER;
        for (Row r : layout()) {
            int ry = top + r.y - (int) scroll;
            if (my >= ry && my < ry + r.h && my >= top && my < top + shownHeight()) {
                clickRow(r, x, ry, mx, my, button);
                return;
            }
        }
    }

    // ---- shared widgets ----

    /** t: 0 = off, 1 = on (animated in between). */
    static void toggleSwitch(DrawContext ctx, int sx, int sy, float t) {
        Render2D.roundRect(ctx, sx, sy, 18, 9, 4, 0xFF2A2838);
        if (t > 0.01f) {
            Render2D.roundRect(ctx, sx, sy, 18, 9, 4, Theme.withAlpha(Theme.accent1(), (int) (255 * t)));
            Render2D.hGradient(ctx, sx + 2, sy + 1, sx + 16, sy + 8, Theme.withAlpha(Theme.accent1(), (int) (255 * t)), Theme.withAlpha(Theme.accent2(), (int) (255 * t)));
        }
        int kx = sx + 1 + Math.round(9 * t);
        Render2D.roundRect(ctx, kx, sy + 1, 7, 7, 3, Render2D.lerpColor(0xFF5D5B72, 0xFFFFFFFF, t));
    }

    static List<Row> list() { return new ArrayList<>(); }
}
