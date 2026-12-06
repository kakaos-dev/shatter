package dev.shatter.gui.clickgui;

import com.google.gson.JsonObject;
import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.modules.client.ClickGuiModule;
import dev.shatter.modules.client.InterfaceModule;
import dev.shatter.render.Render2D;
import dev.shatter.render.Textures;
import dev.shatter.render.Theme;
import dev.shatter.render.Notifications;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The SHATTER ClickGUI.
 * Left click: toggle | Right click: settings | Middle click: keybind | Drag header: move | Type: search
 */
public class ClickGuiScreen extends Screen {
    static final int PANEL_W = 118;
    static final int TOP_BAR = 30;

    private final List<Panel> panels = new ArrayList<>();
    final TextBox search = new TextBox(32);
    Module bindingModule;          // waiting for a key
    dev.shatter.setting.KeySetting bindingKey; // macro key waiting for a key
    private final long openedAt = System.currentTimeMillis();
    Panel dragging;
    private double dragOffX, dragOffY;
    Slider activeSlider;           // number / color slider being dragged
    String hoverDescription;
    private boolean swallowChar;

    private final dev.shatter.render.Particles particles = new dev.shatter.render.Particles(70);
    private float scale = 1f;
    private String tipText;
    private long tipSince;
    private int[] hudButton = {0, 0, 0, 0};

    /** Bump when categories/modules change so old saved panel positions don't overlap. */
    private static final int LAYOUT_VERSION = 2;

    public ClickGuiScreen() {
        super(Text.literal("SHATTER"));
    }

    private float s() { return scale; }
    int vw() { return (int) (width / scale); }
    int vh() { return (int) (height / scale); }

    @Override
    protected void init() {
        scale = Theme.guiScale();
        panels.clear();
        // default layout: left to right, wrapping to a new row below the tallest panel
        int px = 10, py = TOP_BAR + 8, rowH = 0;
        for (Category c : Category.values()) {
            int n = Shatter.modules().getByCategory(c).size();
            if (n == 0) continue;
            if (px + PANEL_W > vw() - 6) { px = 10; py += rowH + 8; rowH = 0; }
            panels.add(new CategoryPanel(this, c, px, py));
            rowH = Math.max(rowH, Panel.HEADER + n * 15 + 4);
            px += PANEL_W + 8;
        }
        if (px + PANEL_W > vw() - 6) { px = 10; py += rowH + 8; }
        panels.add(new ConfigPanel(this, px, py));
        int[][] defaults = new int[panels.size()][];
        for (int i = 0; i < panels.size(); i++) defaults[i] = new int[]{panels.get(i).x, panels.get(i).y};
        loadLayout();
        // saved layout puts two panel headers on top of each other (e.g. a new category) -> use the default layout
        boolean overlap = false;
        for (int i = 0; i < panels.size() && !overlap; i++)
            for (int j = i + 1; j < panels.size(); j++) {
                Panel a = panels.get(i), b = panels.get(j);
                if (Math.abs(a.x - b.x) < PANEL_W - 10 && Math.abs(a.y - b.y) < Panel.HEADER) { overlap = true; break; }
            }
        if (overlap) for (int i = 0; i < panels.size(); i++) { panels.get(i).x = defaults[i][0]; panels.get(i).y = defaults[i][1]; }
        for (Panel p : panels) p.clampToScreen(vw(), vh());
    }

    // ------------------------------------------------------------------ layout persistence

    private void loadLayout() {
        JsonObject gui = Shatter.config().getGuiState();
        if (!gui.has("panels") || !gui.get("panels").isJsonObject()) return;
        // new modules/categories since the layout was saved -> start from the fresh default layout
        if (!gui.has("layoutVersion") || gui.get("layoutVersion").getAsInt() != LAYOUT_VERSION) return;
        JsonObject ps = gui.getAsJsonObject("panels");
        for (Panel p : panels) if (!ps.has(p.title)) return; // a new panel appeared -> fresh default layout
        for (Panel p : panels) {
            if (!ps.has(p.title) || !ps.get(p.title).isJsonObject()) continue;
            JsonObject o = ps.getAsJsonObject(p.title);
            try {
                if (o.has("x")) p.x = o.get("x").getAsInt();
                if (o.has("y")) p.y = o.get("y").getAsInt();
                if (o.has("open")) p.open = o.get("open").getAsBoolean();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void saveLayout() {
        JsonObject ps = new JsonObject();
        for (Panel p : panels) {
            JsonObject o = new JsonObject();
            o.addProperty("x", p.x);
            o.addProperty("y", p.y);
            o.addProperty("open", p.open);
            ps.add(p.title, o);
        }
        Shatter.config().getGuiState().add("panels", ps);
        Shatter.config().getGuiState().addProperty("layoutVersion", LAYOUT_VERSION);
    }

    @Override
    public void removed() {
        saveLayout();
        Shatter.config().saveAll();
    }

    @Override public boolean shouldPause() { return false; }

    // ------------------------------------------------------------------ rendering

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        InterfaceModule ui = Shatter.modules().get(InterfaceModule.class);
        float fade = Theme.animations() ? Math.min(1f, (System.currentTimeMillis() - openedAt) / 220f) : 1f;
        if (client.world == null) {
            Render2D.rect(ctx, 0, 0, width, height, Theme.BACKGROUND);
        } else if (ui == null || ui.blur.get()) {
            ctx.applyBlur();
            Render2D.vGradient(ctx, 0, 0, width, height, Theme.withAlpha(0x0A0814, (int) (0x90 * fade)), Theme.withAlpha(0x0A0814, (int) (0xC8 * fade)));
        }
        // mystic light: big soft glows in the corners + floating motes
        Render2D.glow(ctx, width * 0.85f, height * 1.05f, height * 0.7f, Theme.withAlpha(Theme.accent2(), (int) (0x40 * fade)));
        Render2D.glow(ctx, width * 0.1f, -height * 0.1f, height * 0.5f, Theme.withAlpha(Theme.accent1(), (int) (0x28 * fade)));
        particles.render(ctx, width, height, fade);
    }

    @Override
    public void render(DrawContext ctx, int realMx, int realMy, float delta) {
        if (Math.abs(scale - Theme.guiScale()) > 0.001f) { scale = Theme.guiScale(); for (Panel p : panels) p.clampToScreen(vw(), vh()); }
        int mouseX = (int) (realMx / scale), mouseY = (int) (realMy / scale);
        var sm = ctx.getMatrices();
        sm.pushMatrix();
        sm.scale(scale, scale);
        String lastTip = hoverDescription;
        hoverDescription = null;
        float t = Theme.animations() ? (System.currentTimeMillis() - openedAt) / 260f : 1f;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(0, (1 - dev.shatter.render.Anim.easeOutCubic(t)) * -8);
        renderTopBar(ctx, mouseX, mouseY);
        m.popMatrix();
        int i = 0;
        for (Panel p : panels) {
            if (p.isHiddenBySearch()) continue;
            float pt = dev.shatter.render.Anim.easeOutBack(t * 1.2f - i * 0.08f);
            m.pushMatrix();
            m.translate(0, (1 - pt) * -16);
            p.render(ctx, mouseX, mouseY, delta);
            m.popMatrix();
            i++;
        }
        renderBottomBar(ctx);
        renderTooltip(ctx, mouseX, mouseY);
        sm.popMatrix();
        Notifications.render(ctx);
    }

    private void renderTooltip(DrawContext ctx, int mx, int my) {
        String d = hoverDescription;
        if (d == null || d.isEmpty() || dragging != null || activeSlider != null) { tipText = null; return; }
        if (!d.equals(tipText)) { tipText = d; tipSince = System.currentTimeMillis(); }
        long age = System.currentTimeMillis() - tipSince;
        if (age < 450) return;
        float a = Math.min(1f, (age - 450) / 150f);
        int w = Render2D.width(d) + 14, h = 16;
        int x = Math.min(mx + 10, vw() - w - 4), y = Math.min(my + 12, vh() - h - 4);
        Render2D.softShadow(ctx, x, y, w, h, 8, Theme.withAlpha(Theme.accent1(), (int) (0x50 * a)));
        Render2D.roundRect(ctx, x, y, w, h, 5, Theme.withAlpha(0x14111F, (int) (0xF4 * a)));
        Render2D.roundOutline(ctx, x, y, w, h, 5, Theme.withAlpha(Theme.accent1(), (int) (0x90 * a)));
        Render2D.text(ctx, d, x + 7, y + 5, Theme.withAlpha(0xE8E4F8, (int) (255 * a)));
    }

    private void renderTopBar(DrawContext ctx, int mx, int my) {
        Render2D.glow(ctx, 17, 15, 16, Theme.withAlpha(Theme.accent2(), 0x50));
        Render2D.texture(ctx, Textures.LOGO_OUTLINE.id(), 10, 8, 14, 14, 64, 64, 0xFFFFFFFF);
        float w;
        if (Render2D.smooth()) {
            var f = dev.shatter.render.font.Fonts.BRAND;
            w = Render2D.gradientText(ctx, f, "SHATTER", 30, 10f, true, false, 2.2f, Render2D.lerpColor(Theme.accent1(), 0xFFFFFFFF, 0.2f), Theme.accent2());
        } else {
            w = Render2D.gradientText(ctx, "SHATTER", 30, 11, true, false, 2, Theme.accent1(), Theme.accent2());
        }
        String ver = "v" + Shatter.VERSION + " \u00B7 " + SharedConstants.getGameVersion().name() + " \u00B7 by " + Shatter.AUTHOR;
        int bx = 30 + Math.round(w) + 8, bw = Render2D.width(ver) + 12;
        Render2D.roundRect(ctx, bx, 8, bw, 14, 7, 0x18FFFFFF);
        Render2D.roundOutline(ctx, bx, 8, bw, 14, 7, 0x30FFFFFF);
        Render2D.text(ctx, ver, bx + 6, 11, Theme.TEXT_DIM);

        // search box
        int sx = bx + bw + 10, sw = 150;
        boolean focused = search.focused;
        if (focused) Render2D.softShadow(ctx, sx, 7, sw, 16, 6, Theme.withAlpha(Theme.accent1(), 0x60));
        Render2D.roundRect(ctx, sx, 7, sw, 16, 8, 0xD0141221);
        Render2D.roundOutline(ctx, sx, 7, sw, 16, 8, focused ? Theme.withAlpha(Theme.accent1(), 0xD0) : 0x30FFFFFF);
        String shown = search.text.isEmpty() && !focused ? "Search modules..." : search.text;
        int tc = search.text.isEmpty() && !focused ? Theme.TEXT_MUTED : Theme.TEXT;
        // magnifier icon
        Render2D.roundOutline(ctx, sx + 6, 10.5f, 6, 6, 3, Theme.TEXT_MUTED);
        Render2D.rectF(ctx, sx + 11, 16, sx + 12.5f, 17.5f, Theme.TEXT_MUTED);
        Render2D.text(ctx, shown, sx + 17, 11, tc);
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) Render2D.rectF(ctx, sx + 17.5f + Render2D.width(search.text), 10, sx + 18.2f + Render2D.width(search.text), 20, Theme.TEXT);
        searchBox = new int[]{sx, 7, sw, 16};

        // "Edit HUD" button
        String hb = "Edit HUD";
        int hx = sx + sw + 8, hw = Render2D.width(hb) + 18;
        boolean hh = Render2D.hovered(mx, my, hx, 7, hw, 16);
        if (hh) Render2D.softShadow(ctx, hx, 7, hw, 16, 6, Theme.withAlpha(Theme.accent2(), 0x70));
        int b1 = hh ? Theme.accent1() : Render2D.lerpColor(Theme.accent1(), 0xFF1A1730, 0.25f);
        int b2 = hh ? Theme.accent2() : Render2D.lerpColor(Theme.accent2(), 0xFF1A1730, 0.25f);
        Render2D.gradientRoundRect(ctx, hx, 7, hw, 16, 8, b1, b2);
        Render2D.text(ctx, "\u00A7l" + hb, hx + 9, 11, 0xFFFFFFFF);
        hudButton = new int[]{hx, 7, hw, 16};
        if (hh) hoverDescription = "Move your HUD elements around";

        String hint = "LMB toggle \u00B7 RMB settings \u00B7 MMB bind \u00B7 Scroll on sliders";
        int tx = vw() - Render2D.width(hint) - 10;
        if (tx > hx + hw + 10) Render2D.text(ctx, hint, tx, 11, Theme.TEXT_MUTED);
    }

    private int[] searchBox = {0, 0, 0, 0};

    private void renderBottomBar(DrawContext ctx) {
        int y = vh() - 20;
        int x = 10;
        x += chip(ctx, x, y, "Profile: ", Shatter.config().getCurrent()) + 6;
        if (Shatter.modules().get(dev.shatter.modules.client.HudModule.class).watermarkFps.get())
            x += chip(ctx, x, y, "FPS ", String.valueOf(client.getCurrentFps())) + 6;
        int active = Shatter.modules().enabledCount();
        x += chip(ctx, x, y, "", active + (active == 1 ? " module active" : " modules active")) + 6;
        x += chip(ctx, x, y, "Theme: ", Theme.name()) + 6;
        if (bindingModule != null) {
            chip(ctx, x, y, "Press a key for ", bindingModule.name + "  (Esc = cancel, Del = unbind)");
        }
    }

    private int chip(DrawContext ctx, int x, int y, String label, String value) {
        int w = Render2D.width(label) + Render2D.width(value) + 12;
        Render2D.roundRect(ctx, x, y, w, 15, 7, 0xD0141221);
        Render2D.roundOutline(ctx, x, y, w, 15, 7, 0x28FFFFFF);
        int tx = x + 6 + Render2D.text(ctx, label, x + 6, y + 4, Theme.TEXT_DIM);
        Render2D.text(ctx, value, tx, y + 4, Theme.withAlpha(Theme.accent1(), 255) | 0xFF000000);
        return w;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x() / scale, my = click.y() / scale;
        int button = click.button();
        if (bindingModule != null || bindingKey != null) { // clicking somewhere else cancels binding
            bindingModule = null;
            bindingKey = null;
            return true;
        }
        if (button == 0 && Render2D.hovered(mx, my, hudButton[0], hudButton[1], hudButton[2], hudButton[3])) {
            client.setScreen(new dev.shatter.gui.hud.HudEditorScreen(this));
            return true;
        }
        boolean onSearch = Render2D.hovered(mx, my, searchBox[0], searchBox[1], searchBox[2], searchBox[3]);
        search.focused = onSearch;
        if (onSearch) {
            if (button == 1) search.text = "";
            return true;
        }
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (p.isHiddenBySearch()) continue;
            if (p.headerHovered(mx, my)) {
                bringToFront(p);
                if (button == 0) {
                    dragging = p;
                    dragOffX = mx - p.x;
                    dragOffY = my - p.y;
                } else if (button == 1) {
                    p.open = !p.open;
                }
                return true;
            }
            if (p.contentHovered(mx, my)) {
                bringToFront(p);
                p.mouseClicked(mx, my, button);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void bringToFront(Panel p) {
        panels.remove(p);
        panels.add(p);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null) {
            dragging.x = (int) (click.x() / scale - dragOffX);
            dragging.y = (int) (click.y() / scale - dragOffY);
            dragging.clampToScreen(vw(), vh());
            return true;
        }
        if (activeSlider != null) {
            activeSlider.update(click.x() / scale);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) saveLayout();
        dragging = null;
        activeSlider = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double rmx, double rmy, double h, double v) {
        double mx = rmx / scale, my = rmy / scale;
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (!p.isHiddenBySearch() && p.contains(mx, my)) {
                if (!p.scrollRow(mx, my, v)) p.scroll(v); // scroll on a slider changes its value
                return true;
            }
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (bindingKey != null) {
            if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) bindingKey.set(-1);
            else if (key != GLFW.GLFW_KEY_ESCAPE) bindingKey.set(key);
            bindingKey = null;
            swallowChar = true;
            return true;
        }
        if (bindingModule != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                // cancel
            } else if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                bindingModule.setBind(-1);
                Shatter.notify(bindingModule.name + " unbound");
            } else {
                bindingModule.setBind(key);
                Shatter.notify(bindingModule.name + " bound to " + dev.shatter.util.KeyNames.get(key));
            }
            bindingModule = null;
            swallowChar = true; // the same key also sends a "typed character" - ignore it
            return true;
        }
        swallowChar = false;
        for (Panel p : panels) if (p.keyPressed(input)) return true;
        if (search.focused) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) { search.focused = false; return true; }
            if (search.keyPressed(input)) return true;
        }
        if (input.hasCtrlOrCmd() && key == GLFW.GLFW_KEY_F) { search.focused = true; return true; }
        ClickGuiModule gui = Shatter.modules().get(ClickGuiModule.class);
        int guiKey = gui.getBind() == -1 ? GLFW.GLFW_KEY_RIGHT_SHIFT : gui.getBind();
        if (key == guiKey && !search.focused) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (swallowChar) { swallowChar = false; return true; }
        for (Panel p : panels) if (p.charTyped(input)) return true;
        if (!search.focused && input.isValidChar() && !Character.isWhitespace(input.codepoint())) {
            search.focused = true; // start typing anywhere to search
        }
        if (search.focused) return search.charTyped(input);
        return super.charTyped(input);
    }

    // ------------------------------------------------------------------ helpers used by panels

    boolean matchesSearch(Module m) {
        if (search.text.isBlank()) return true;
        return m.name.toLowerCase().contains(search.text.toLowerCase().trim());
    }

    net.minecraft.client.MinecraftClient client() { return client; }

    int screenWidth() { return vw(); }
    int screenHeight() { return vh(); }

    /** Minimal single-line text input. */
    static final class TextBox {
        String text = "";
        boolean focused;
        final int max;

        TextBox(int max) { this.max = max; }

        boolean keyPressed(KeyInput input) {
            if (input.key() == GLFW.GLFW_KEY_BACKSPACE) {
                if (!text.isEmpty()) text = input.hasCtrlOrCmd() ? "" : text.substring(0, text.length() - 1);
                return true;
            }
            if (input.hasCtrlOrCmd() && input.key() == GLFW.GLFW_KEY_V) {
                String clip = net.minecraft.client.MinecraftClient.getInstance().keyboard.getClipboard();
                if (clip != null) append(clip.replace("\n", "").replace("\r", ""));
                return true;
            }
            return false;
        }

        boolean charTyped(CharInput input) {
            if (!input.isValidChar()) return false;
            append(input.asString());
            return true;
        }

        void append(String s) {
            text = (text + s);
            if (text.length() > max) text = text.substring(0, max);
        }
    }
}
