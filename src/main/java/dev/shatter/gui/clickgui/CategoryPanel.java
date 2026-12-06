package dev.shatter.gui.clickgui;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.modules.client.ClickGuiModule;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.setting.*;
import dev.shatter.util.KeyNames;
import dev.shatter.Shatter;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

class CategoryPanel extends Panel {
    private enum Kind { MODULE, BOOL, NUMBER, MODE_SEGMENTED, MODE, COLOR, CHANNEL, BIND, GAP, LABEL, KEY, TEXT }

    private static final Set<Module> expanded = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<ColorSetting> colorOpen = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final String[] CHANNELS = {"R", "G", "B", "A"};

    private final Category category;
    private static final Map<Object, Float> anims = new IdentityHashMap<>();
    private StringSetting editing;
    private final ClickGuiScreen.TextBox editBox = new ClickGuiScreen.TextBox(StringSetting.MAX);

    private static float anim(Object key, boolean on, float rate) {
        float v = anims.getOrDefault(key, on ? 1f : 0f);
        v = dev.shatter.render.Anim.smooth(v, on ? 1f : 0f, rate);
        anims.put(key, v);
        return v;
    }

    CategoryPanel(ClickGuiScreen gui, Category category, int x, int y) {
        super(gui, category.title, x, y);
        this.category = category;
    }

    private List<Module> modules() {
        List<Module> list = new ArrayList<>();
        for (Module m : Shatter.modules().getByCategory(category)) if (gui.matchesSearch(m)) list.add(m);
        return list;
    }

    @Override boolean isHiddenBySearch() { return modules().isEmpty(); }

    @Override String countLabel() { return String.valueOf(modules().size()); }

    @Override
    List<Row> buildRows() {
        List<Row> rows = list();
        for (Module m : modules()) {
            rows.add(new Row(Kind.MODULE, m, 0, 15));
            if (!expanded.contains(m)) continue;
            rows.add(new Row(Kind.GAP, null, 0, 3));
            for (Setting<?> s : m.getSettings()) {
                if (!s.isVisible()) continue;
                if (s instanceof LabelSetting) rows.add(new Row(Kind.LABEL, s, 0, 13));
                else if (s instanceof KeySetting) rows.add(new Row(Kind.KEY, s, 0, 13));
                else if (s instanceof StringSetting) rows.add(new Row(Kind.TEXT, s, 0, 13));
                else if (s instanceof BoolSetting) rows.add(new Row(Kind.BOOL, s, 0, 13));
                else if (s instanceof NumberSetting) rows.add(new Row(Kind.NUMBER, s, 0, 19));
                else if (s instanceof ModeSetting ms) {
                    if (ms.name.equals("Mode") && ms.modes.size() <= 3) rows.add(new Row(Kind.MODE_SEGMENTED, s, 0, 16));
                    else rows.add(new Row(Kind.MODE, s, 0, 13));
                } else if (s instanceof ColorSetting cs) {
                    rows.add(new Row(Kind.COLOR, s, 0, 13));
                    if (colorOpen.contains(cs)) for (int c = 0; c < 4; c++) rows.add(new Row(Kind.CHANNEL, s, c, 12));
                }
            }
            if (m.isToggleable() || m instanceof ClickGuiModule) rows.add(new Row(Kind.BIND, m, 0, 13));
            rows.add(new Row(Kind.GAP, null, 0, 4));
        }
        return rows;
    }

    @Override
    void drawRow(DrawContext ctx, Row row, int x, int y, boolean hovered, int mx, int my) {
        Kind kind = (Kind) row.kind;
        int left = x + 10, right = x + W - 9;
        if (kind != Kind.MODULE) Render2D.rect(ctx, x + 1, y, x + W - 1, y + row.h, 0x30000000);
        switch (kind) {
            case MODULE -> {
                Module m = (Module) row.obj;
                m.toggleAnim = dev.shatter.render.Anim.smooth(m.toggleAnim, m.isEnabled() && m.isToggleable() ? 1f : 0f, 14f);
                float a = m.toggleAnim;
                float hv = anim(m, hovered, 18f);
                if (a > 0.01f) {
                    Render2D.hGradient(ctx, x + 1, y, x + W - 1, y + row.h, Theme.withAlpha(Theme.accent1(), (int) (0x38 * a)), Theme.withAlpha(Theme.accent2(), (int) (0x0A * a)));
                    Render2D.roundRect(ctx, x + 1.5f, y + 2.5f, 2, row.h - 5, 1, Theme.withAlpha(Theme.accent(0.4f), (int) (255 * a)));
                }
                if (hv > 0.01f) Render2D.roundRect(ctx, x + 3, y + 1, W - 6, row.h - 2, 4, Theme.withAlpha(Render2D.lerpColor(0xFFFFFFFF, Theme.accent1(), 0.5f), (int) (0x1C * hv)));
                if (hovered) gui.hoverDescription = m.description;
                int color = !m.isToggleable() ? 0xFFD8D6E8 : Render2D.lerpColor(Theme.TEXT_DIM, Theme.TEXT, a);
                Render2D.text(ctx, m.name, x + 8 + Math.round(2 * hv), y + 4, color);
                int rx = right;
                if (!m.getSettings().isEmpty() || m.isToggleable()) {
                    String sym = expanded.contains(m) ? "-" : "+";
                    Render2D.text(ctx, sym, rx - Render2D.width(sym) + 2, y + 4, Theme.TEXT_MUTED);
                    rx -= 9;
                }
                if (gui.bindingModule == m) {
                    String t = "...";
                    Render2D.text(ctx, t, rx - Render2D.width(t), y + 4, Theme.accent2());
                } else if (m.getBind() != -1) {
                    String k = KeyNames.get(m.getBind());
                    int kw = Render2D.width(k) + 6;
                    Render2D.roundRect(ctx, rx - kw, y + 2, kw, 11, 3, 0x26FFFFFF);
                    Render2D.text(ctx, k, rx - kw + 3, y + 4, 0xFFB9B6CF);
                }
            }
            case BOOL -> {
                BoolSetting s = (BoolSetting) row.obj;
                if (hovered) gui.hoverDescription = s.description;
                Render2D.text(ctx, s.name, left, y + 3, hovered ? Theme.TEXT : 0xFFB9B6CF);
                toggleSwitch(ctx, right - 18, y + 2, anim(s, s.get(), 16f));
            }
            case NUMBER -> {
                NumberSetting s = (NumberSetting) row.obj;
                if (hovered) gui.hoverDescription = s.description + "  (right click = reset)";
                Render2D.text(ctx, s.name, left, y + 2, hovered ? Theme.TEXT : 0xFFB9B6CF);
                String v = s.display();
                Render2D.text(ctx, v, right - Render2D.width(v), y + 2, Theme.TEXT);
                int tx = left, tw = right - left, ty = y + 13;
                float t = (float) ((s.get() - s.min) / (s.max - s.min));
                Render2D.roundRect(ctx, tx, ty, tw, 3, 1.5f, 0xFF2A2838);
                float fill = tw * t;
                if (fill > 1) Render2D.gradientRoundRect(ctx, tx, ty, fill, 3, 1.5f, Theme.accent1(), Theme.accent(t));
                Render2D.glow(ctx, tx + fill, ty + 1.5f, 6, Theme.withAlpha(Theme.accent2(), 0x50));
                Render2D.circle(ctx, tx + fill, ty + 1.5f, 3.2f, 0xFFFFFFFF);
            }
            case MODE_SEGMENTED -> {
                ModeSetting s = (ModeSetting) row.obj;
                if (hovered) gui.hoverDescription = s.description;
                int n = s.modes.size(), bw = right - left, seg = bw / n;
                Render2D.roundRect(ctx, left, y + 2, bw, 12, 6, 0xFF1C1B29);
                for (int i = 0; i < n; i++) {
                    String mode = s.modes.get(i);
                    int sx = left + i * seg, w = i == n - 1 ? bw - i * seg : seg;
                    boolean sel = s.is(mode);
                    if (sel) {
                        Render2D.gradientRoundRect(ctx, sx + 1, y + 3, w - 2, 10, 5, Theme.accent1(), Theme.accent2());
                    }
                    Render2D.text(ctx, mode, sx + (w - Render2D.width(mode)) / 2, y + 4, sel ? Theme.TEXT : Theme.TEXT_DIM);
                }
            }
            case MODE -> {
                ModeSetting s = (ModeSetting) row.obj;
                if (hovered) gui.hoverDescription = s.description;
                Render2D.text(ctx, s.name, left, y + 3, hovered ? Theme.TEXT : 0xFFB9B6CF);
                String v = s.get();
                Render2D.text(ctx, v, right - Render2D.width(v), y + 3, Theme.accent(0.3f));
            }
            case COLOR -> {
                ColorSetting s = (ColorSetting) row.obj;
                if (hovered) gui.hoverDescription = s.description;
                Render2D.text(ctx, s.name, left, y + 3, hovered ? Theme.TEXT : 0xFFB9B6CF);
                Render2D.roundRect(ctx, right - 16, y + 2, 16, 9, 2, 0xFF000000 | s.get());
                Render2D.roundOutline(ctx, right - 16, y + 2, 16, 9, 2, 0x60FFFFFF);
            }
            case CHANNEL -> {
                ColorSetting s = (ColorSetting) row.obj;
                int c = row.extra;
                Render2D.text(ctx, CHANNELS[c], left + 4, y + 2, Theme.TEXT_DIM);
                int tx = left + 14, tw = right - tx - 18, ty = y + 5;
                int val = s.channel(c);
                int full = c == 0 ? 0xFFFF0000 : c == 1 ? 0xFF00FF00 : c == 2 ? 0xFF0000FF : 0xFFFFFFFF;
                Render2D.hGradient(ctx, tx, ty, tx + tw, ty + 3, 0xFF000000, full);
                int kx = tx + tw * val / 255;
                Render2D.roundRect(ctx, kx - 2, ty - 2, 5, 7, 2, 0xFFFFFFFF);
                String v = String.valueOf(val);
                Render2D.text(ctx, v, right - Render2D.width(v), y + 2, Theme.TEXT_DIM);
            }
            case BIND -> {
                Module m = (Module) row.obj;
                if (hovered) gui.hoverDescription = "Click, then press a key. Right click = unbind";
                Render2D.text(ctx, "Bind", left, y + 3, hovered ? Theme.TEXT : 0xFFB9B6CF);
                String v = gui.bindingModule == m ? "press a key..." : KeyNames.get(m.getBind());
                Render2D.text(ctx, v, right - Render2D.width(v), y + 3, gui.bindingModule == m ? Theme.accent2() : Theme.TEXT_DIM);
            }
            case LABEL -> {
                String t = ((LabelSetting) row.obj).name;
                int lx = left;
                for (char c : t.toCharArray()) lx += Render2D.text(ctx, String.valueOf(c), lx, y + 4, Theme.withAlpha(Theme.accent1(), 0xC0)) + 1;
                Render2D.rect(ctx, lx + 3, y + 8, right, y + 9, 0x18FFFFFF);
            }
            case KEY -> {
                KeySetting s = (KeySetting) row.obj;
                if (hovered) gui.hoverDescription = s.description + "  (right click = clear)";
                Render2D.text(ctx, s.name, left, y + 3, hovered ? Theme.TEXT : 0xFFB9B6CF);
                boolean listening = gui.bindingKey == s;
                String v = listening ? "press a key..." : KeyNames.get(s.get());
                Render2D.text(ctx, v, right - Render2D.width(v), y + 3, listening ? Theme.accent2() : s.get() == -1 ? Theme.TEXT_MUTED : Theme.TEXT);
            }
            case TEXT -> {
                StringSetting s = (StringSetting) row.obj;
                if (hovered) gui.hoverDescription = s.description + "  (click to edit, Enter = save)";
                boolean ed = editing == s;
                int nameW = Render2D.text(ctx, s.name, left, y + 3, hovered || ed ? Theme.TEXT : 0xFFB9B6CF);
                int bx = left + nameW + 5, bw = right - bx;
                Render2D.roundRect(ctx, bx, y + 1, bw, 11, 2, ed ? 0xFF231F35 : 0xFF1C1B29);
                if (ed) Render2D.roundOutline(ctx, bx, y + 1, bw, 11, 2, Theme.withAlpha(Theme.accent1(), 0xC0));
                String v = ed ? editBox.text : s.get();
                // show the end of the text if it's too long
                while (Render2D.width(v) > bw - 6 && v.length() > 0) v = ed ? v.substring(1) : v.substring(0, v.length() - 1);
                Render2D.text(ctx, v, bx + 3, y + 3, ed ? Theme.TEXT : 0xFFD8D6E8);
                if (ed && (System.currentTimeMillis() / 500) % 2 == 0) {
                    int cx = bx + 3 + Render2D.width(v);
                    Render2D.rect(ctx, cx, y + 2, cx + 1, y + 11, Theme.TEXT);
                }
            }
            case GAP -> {}
        }
    }

    @Override
    boolean keyPressed(net.minecraft.client.input.KeyInput in) {
        if (editing == null) return false;
        int k = in.key();
        if (k == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) { editing = null; return true; }
        if (k == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || k == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
            editing.set(editBox.text);
            editing = null;
            return true;
        }
        editBox.keyPressed(in);
        return true;
    }

    @Override
    boolean charTyped(net.minecraft.client.input.CharInput in) {
        if (editing == null) return false;
        editBox.charTyped(in);
        return true;
    }

    void stopEditing() {
        if (editing != null) editing.set(editBox.text);
        editing = null;
    }

    @Override
    void clickRow(Row row, int x, int y, double mx, double my, int button) {
        Kind kind = (Kind) row.kind;
        int left = x + 10, right = x + W - 9;
        switch (kind) {
            case MODULE -> {
                stopEditing();
                Module m = (Module) row.obj;
                if (button == 0) {
                    if (m instanceof dev.shatter.modules.client.HudEditorModule) gui.client().setScreen(new dev.shatter.gui.hud.HudEditorScreen(gui));
                    else if (m.isToggleable()) m.toggle();
                    else toggleExpanded(m);
                } else if (button == 1) {
                    toggleExpanded(m);
                } else if (button == 2) {
                    gui.bindingModule = m;
                }
            }
            case BOOL -> { if (button == 0 || button == 1) ((BoolSetting) row.obj).toggle(); }
            case NUMBER -> {
                NumberSetting s = (NumberSetting) row.obj;
                if (button == 1) { s.reset(); return; }
                Slider sl = new Slider(s, left, right - left);
                sl.update(mx);
                gui.activeSlider = sl;
            }
            case MODE_SEGMENTED -> {
                ModeSetting s = (ModeSetting) row.obj;
                int n = s.modes.size(), seg = (right - left) / n;
                int i = (int) Math.max(0, Math.min(n - 1, (mx - left) / seg));
                s.set(s.modes.get(i));
            }
            case MODE -> ((ModeSetting) row.obj).cycle(button == 1 ? -1 : 1);
            case COLOR -> {
                ColorSetting s = (ColorSetting) row.obj;
                if (button == 1) { s.reset(); return; }
                if (!colorOpen.remove(s)) colorOpen.add(s);
            }
            case CHANNEL -> {
                int tx = left + 14, tw = right - tx - 18;
                Slider sl = new Slider((ColorSetting) row.obj, row.extra, tx, tw);
                sl.update(mx);
                gui.activeSlider = sl;
            }
            case BIND -> {
                Module m = (Module) row.obj;
                if (button == 1) m.setBind(-1);
                else gui.bindingModule = m;
            }
            case KEY -> {
                KeySetting s = (KeySetting) row.obj;
                if (button == 1) s.set(-1);
                else gui.bindingKey = s;
            }
            case TEXT -> {
                StringSetting s = (StringSetting) row.obj;
                if (editing != s) {
                    stopEditing();
                    editing = s;
                    editBox.text = s.get();
                    gui.search.focused = false;
                }
            }
            case LABEL, GAP -> {}
        }
    }

    @Override
    boolean wheelRow(Row row, double v) {
        if (row.kind == Kind.NUMBER) {
            NumberSetting s = (NumberSetting) row.obj;
            double step = s.step > 0 ? s.step : (s.max - s.min) / 100;
            s.set(s.get() + Math.signum(v) * step);
            return true;
        }
        if (row.kind == Kind.MODE || row.kind == Kind.MODE_SEGMENTED) {
            ((ModeSetting) row.obj).cycle(v > 0 ? -1 : 1);
            return true;
        }
        return false;
    }

    private static void toggleExpanded(Module m) {
        if (!expanded.remove(m)) expanded.add(m);
    }
}
