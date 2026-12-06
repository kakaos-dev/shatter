package dev.shatter.gui.hud;

import dev.shatter.Shatter;
import dev.shatter.hud.HudElement;
import dev.shatter.hud.HudRenderer;
import dev.shatter.modules.client.HudModule;
import dev.shatter.render.Anim;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.IdentityHashMap;
import java.util.Map;

/** Drag HUD elements around. Right click = show / hide. Snaps to edges and the center. */
public class HudEditorScreen extends Screen implements HudRenderer.HudEditorScreenMarker {
    private static final float SNAP = 5;
    private final Screen parent;
    private HudElement dragging;
    private float dragDx, dragDy;
    private boolean snapX, snapY;
    private float snapLineX, snapLineY;
    private final Map<HudElement, Float> hover = new IdentityHashMap<>();
    private int[] resetBtn = {0, 0, 0, 0}, doneBtn = {0, 0, 0, 0};

    public HudEditorScreen(Screen parent) {
        super(Text.literal("SHATTER HUD Editor"));
        this.parent = parent;
    }

    private HudRenderer hud() { return Shatter.modules().get(HudModule.class).renderer; }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        Render2D.rect(ctx, 0, 0, width, height, 0x400A0814);
        // faint grid
        for (int x = 0; x < width; x += 20) Render2D.rectF(ctx, x, 0, x + 0.5f, height, 0x0CFFFFFF);
        for (int y = 0; y < height; y += 20) Render2D.rectF(ctx, 0, y, width, y + 0.5f, 0x0CFFFFFF);
        Render2D.rectF(ctx, width / 2f - 0.25f, 0, width / 2f + 0.25f, height, 0x22FFFFFF);
        Render2D.rectF(ctx, 0, height / 2f - 0.25f, width, height / 2f + 0.25f, 0x22FFFFFF);
    }

    @Override
    public void render(DrawContext ctx, int rmx, int rmy, float delta) {
        HudRenderer hud = hud();
        float s = hud.scale();
        float mx = rmx / s, my = rmy / s;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.scale(s, s);
        HudElement over = elementAt(mx, my);
        for (HudElement e : hud.elements) {
            boolean on = e.enabled.get();
            if (on) hud.draw(ctx, e, true); else e.computePos(hud.sw(), hud.sh());
            float hv = hover.getOrDefault(e, 0f);
            hv = Anim.smooth(hv, e == over || e == dragging ? 1f : 0f, 16f);
            hover.put(e, hv);
            int accent = on ? Theme.accent1() : 0xFF6A6682;
            if (hv > 0.02f) Render2D.softShadow(ctx, e.x - 2, e.y - 2, e.w + 4, e.h + 4, 6, Theme.withAlpha(accent, (int) (0x70 * hv)));
            if (!on) Render2D.roundRect(ctx, e.x - 2, e.y - 2, e.w + 4, e.h + 4, 5, 0x50000000);
            Render2D.roundOutline(ctx, e.x - 2, e.y - 2, e.w + 4, e.h + 4, 5, Theme.withAlpha(accent, (int) (0x50 + 0xA0 * hv)));
            // name tag
            String label = e.name + (on ? "" : "  (hidden)");
            float lw = Render2D.width(label) + 10;
            float ly = e.y - 15 < 2 ? e.y + e.h + 3 : e.y - 15;
            Render2D.roundRect(ctx, e.x - 2, ly, lw, 12, 6, Theme.withAlpha(on ? Theme.accent1() : 0xFF3A3850, (int) (0x90 + 0x60 * hv)));
            Render2D.textF(ctx, label, e.x + 3, ly + 2.5f, 0xFFFFFFFF);
        }
        if (dragging != null) {
            if (snapX) Render2D.rectF(ctx, snapLineX - 0.5f, 0, snapLineX + 0.5f, hud.sh(), Theme.withAlpha(Theme.accent2(), 0xC0));
            if (snapY) Render2D.rectF(ctx, 0, snapLineY - 0.5f, hud.sw(), snapLineY + 0.5f, Theme.withAlpha(Theme.accent2(), 0xC0));
        }
        m.popMatrix();

        // help card + buttons (not scaled)
        String help = "Drag to move  ·  Right click: show / hide  ·  R: reset all  ·  Esc: done";
        float hw = Render2D.width(help) + 20;
        float hx = width / 2f - hw / 2, hy = height / 2f - 40;
        if (dragging == null) {
            Render2D.softShadow(ctx, hx, hy, hw, 34 + 20, 10, Theme.withAlpha(Theme.accent1(), 0x40));
            Render2D.roundRect(ctx, hx, hy, hw, 54, 8, 0xE0100E1C);
            Render2D.roundOutline(ctx, hx, hy, hw, 54, 8, Theme.withAlpha(Theme.accent1(), 0x70));
            String title = "HUD Editor";
            Render2D.textF(ctx, "§l" + title, width / 2f - Render2D.boldWidth(title) / 2f, hy + 7, Theme.TEXT);
            Render2D.textF(ctx, help, hx + 10, hy + 21, Theme.TEXT_DIM);
            resetBtn = button(ctx, "Reset", (int) (width / 2f - 64), (int) hy + 35, 60, rmx, rmy, false);
            doneBtn = button(ctx, "Done", (int) (width / 2f + 4), (int) hy + 35, 60, rmx, rmy, true);
        }
    }

    private int[] button(DrawContext ctx, String label, int x, int y, int w, int mx, int my, boolean primary) {
        boolean h = Render2D.hovered(mx, my, x, y, w, 14);
        if (primary) {
            Render2D.gradientRoundRect(ctx, x, y, w, 14, 7, Theme.accent1(), Theme.accent2());
        } else {
            Render2D.roundRect(ctx, x, y, w, 14, 7, h ? 0xFF2A2840 : 0xFF1C1B29);
            Render2D.roundOutline(ctx, x, y, w, 14, 7, 0x40FFFFFF);
        }
        Render2D.textF(ctx, label, x + w / 2f - Render2D.width(label) / 2f, y + 4, 0xFFFFFFFF);
        return new int[]{x, y, w, 14};
    }

    private HudElement elementAt(float mx, float my) {
        var els = hud().elements;
        for (int i = els.size() - 1; i >= 0; i--) {
            HudElement e = els.get(i);
            if (Render2D.hovered(mx, my, e.x - 2, e.y - 2, e.w + 4, e.h + 4)) return e;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (dragging == null && click.button() == 0) {
            if (Render2D.hovered(click.x(), click.y(), resetBtn[0], resetBtn[1], resetBtn[2], resetBtn[3])) { resetAll(); return true; }
            if (Render2D.hovered(click.x(), click.y(), doneBtn[0], doneBtn[1], doneBtn[2], doneBtn[3])) { close(); return true; }
        }
        float s = hud().scale();
        float mx = (float) click.x() / s, my = (float) click.y() / s;
        HudElement e = elementAt(mx, my);
        if (e == null) return super.mouseClicked(click, doubled);
        if (click.button() == 1) {
            e.enabled.toggle();
            return true;
        }
        if (click.button() == 0) {
            dragging = e;
            dragDx = mx - e.x;
            dragDy = my - e.y;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(click, dx, dy);
        HudRenderer hud = hud();
        float s = hud.scale();
        float sw = hud.sw(), sh = hud.sh();
        float nx = (float) click.x() / s - dragDx, ny = (float) click.y() / s - dragDy;
        snapX = snapY = false;
        // snap to edges and center lines
        float[][] xs = {{4, nx}, {sw - 4 - dragging.w, nx}, {sw / 2 - dragging.w / 2, nx}};
        float[] xLines = {4, sw - 4, sw / 2};
        for (int i = 0; i < xs.length; i++) if (Math.abs(nx - xs[i][0]) < SNAP) { nx = xs[i][0]; snapX = true; snapLineX = xLines[i]; break; }
        float[][] ys = {{4, ny}, {sh - 4 - dragging.h, ny}, {sh / 2 - dragging.h / 2, ny}};
        float[] yLines = {4, sh - 4, sh / 2};
        for (int i = 0; i < ys.length; i++) if (Math.abs(ny - ys[i][0]) < SNAP) { ny = ys[i][0]; snapY = true; snapLineY = yLines[i]; break; }
        nx = Math.max(0, Math.min(nx, sw - dragging.w));
        ny = Math.max(0, Math.min(ny, sh - dragging.h));
        dragging.moveTo(nx, ny, sw, sh);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) Shatter.config().saveClient();
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_R) { resetAll(); return true; }
        return super.keyPressed(input);
    }

    private void resetAll() {
        for (HudElement e : hud().elements) e.reset();
        Shatter.config().saveClient();
        Shatter.notify("HUD layout reset");
    }

    @Override
    public void close() {
        Shatter.config().saveAll();
        client.setScreen(parent);
    }
}
