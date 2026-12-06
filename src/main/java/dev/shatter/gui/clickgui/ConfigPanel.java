package dev.shatter.gui.clickgui;

import dev.shatter.Shatter;
import dev.shatter.config.ConfigManager;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** "Configs" tab: load / save / new / rename / delete / export code / import code. */
class ConfigPanel extends Panel {
    private enum Kind { CONFIG, BUTTONS, INPUT, HINT, GAP }
    private enum Action { SAVE, NEW, RENAME, DELETE, EXPORT, IMPORT }

    private static final Action[][] BUTTON_ROWS = {
            {Action.SAVE, Action.NEW}, {Action.RENAME, Action.DELETE}, {Action.EXPORT, Action.IMPORT}};

    private Action naming;            // NEW or RENAME while typing a name
    private final ClickGuiScreen.TextBox input = new ClickGuiScreen.TextBox(24);
    private long deleteArmedUntil;

    ConfigPanel(ClickGuiScreen gui, int x, int y) {
        super(gui, "Configs", x, y);
    }

    @Override String countLabel() { return String.valueOf(Shatter.config().list().size()); }

    @Override
    List<Row> buildRows() {
        List<Row> rows = list();
        rows.add(new Row(Kind.GAP, null, 0, 2));
        for (String name : Shatter.config().list()) rows.add(new Row(Kind.CONFIG, name, 0, 14));
        rows.add(new Row(Kind.GAP, null, 0, 3));
        if (naming != null) rows.add(new Row(Kind.INPUT, null, 0, 18));
        for (int i = 0; i < BUTTON_ROWS.length; i++) rows.add(new Row(Kind.BUTTONS, null, i, 16));
        rows.add(new Row(Kind.HINT, null, 0, 12));
        return rows;
    }

    @Override
    void drawRow(DrawContext ctx, Row row, int x, int y, boolean hovered, int mx, int my) {
        int left = x + 6, right = x + W - 6;
        switch ((Kind) row.kind) {
            case CONFIG -> {
                String name = (String) row.obj;
                boolean active = name.equals(Shatter.config().getCurrent());
                if (active) {
                    Render2D.hGradient(ctx, x + 1, y, x + W - 1, y + row.h, Theme.withAlpha(Theme.accent1(), 0x38), Theme.withAlpha(Theme.accent2(), 0x0A));
                    Render2D.vGradient(ctx, x + 1, y + 1, x + 3, y + row.h - 1, Theme.accent1(), Theme.accent2());
                }
                if (hovered) {
                    Render2D.rect(ctx, x + 1, y, x + W - 1, y + row.h, Theme.ROW_HOVER);
                    gui.hoverDescription = active ? "Active config (auto-saves)" : "Click to load " + name;
                }
                Render2D.text(ctx, name, x + 8, y + 3, active ? Theme.TEXT : Theme.TEXT_DIM);
                if (active) Render2D.text(ctx, "active", right - Render2D.width("active"), y + 3, Theme.accent(0.4f));
            }
            case INPUT -> {
                Render2D.roundRect(ctx, left, y + 2, right - left, 14, 3, 0xFF1C1B29);
                Render2D.roundOutline(ctx, left, y + 2, right - left, 14, 3, Theme.withAlpha(Theme.accent1(), 0xC0));
                String label = naming == Action.NEW ? "New: " : "Rename: ";
                int lx = left + 4 + Render2D.text(ctx, label, left + 4, y + 5, Theme.TEXT_DIM);
                Render2D.text(ctx, input.text, lx, y + 5, Theme.TEXT);
                if ((System.currentTimeMillis() / 500) % 2 == 0) {
                    int cx = lx + Render2D.width(input.text);
                    Render2D.rect(ctx, cx, y + 4, cx + 1, y + 14, Theme.TEXT);
                }
            }
            case BUTTONS -> {
                Action[] actions = BUTTON_ROWS[row.extra];
                int bw = (right - left - 4) / 2;
                for (int i = 0; i < actions.length; i++) {
                    int bx = left + i * (bw + 4);
                    boolean hov = Render2D.hovered(mx, my, bx, y + 1, bw, 14);
                    Action a = actions[i];
                    boolean armed = a == Action.DELETE && System.currentTimeMillis() < deleteArmedUntil;
                    int bg = armed ? 0xFF5A1E2E : hov ? 0xFF2A2840 : 0xFF1C1B29;
                    Render2D.roundRect(ctx, bx, y + 1, bw, 14, 3, bg);
                    if (hov) Render2D.roundOutline(ctx, bx, y + 1, bw, 14, 3, Theme.withAlpha(Theme.accent1(), 0x90));
                    String label = armed ? "Sure?" : title(a);
                    Render2D.text(ctx, label, bx + (bw - Render2D.width(label)) / 2, y + 4, hov || armed ? Theme.TEXT : 0xFFB9B6CF);
                    if (hov) gui.hoverDescription = describe(a);
                }
            }
            case HINT -> Render2D.text(ctx, "Share via Discord", left + 2, y + 2, Theme.TEXT_MUTED);
            case GAP -> {}
        }
    }

    private static String title(Action a) {
        return switch (a) {
            case SAVE -> "Save"; case NEW -> "New"; case RENAME -> "Rename";
            case DELETE -> "Delete"; case EXPORT -> "Export"; case IMPORT -> "Import";
        };
    }

    private static String describe(Action a) {
        return switch (a) {
            case SAVE -> "Save the active config now";
            case NEW -> "Create a new config from your current settings";
            case RENAME -> "Rename the active config";
            case DELETE -> "Delete the active config (click twice)";
            case EXPORT -> "Copy a share code to your clipboard";
            case IMPORT -> "Load a share code from your clipboard";
        };
    }

    @Override
    void clickRow(Row row, int x, int y, double mx, double my, int button) {
        int left = x + 6, right = x + W - 6;
        ConfigManager cfg = Shatter.config();
        switch ((Kind) row.kind) {
            case CONFIG -> {
                String name = (String) row.obj;
                if (!name.equals(cfg.getCurrent())) {
                    cfg.saveAll();
                    if (cfg.loadConfig(name)) Shatter.notify("Loaded config " + name);
                    else Shatter.notify("Could not load " + name);
                }
            }
            case BUTTONS -> {
                int bw = (right - left - 4) / 2;
                int i = mx < left + bw + 2 ? 0 : 1;
                run(BUTTON_ROWS[row.extra][i]);
            }
            case INPUT -> {}
            default -> {}
        }
    }

    private void run(Action a) {
        ConfigManager cfg = Shatter.config();
        switch (a) {
            case SAVE -> { cfg.saveAll(); Shatter.notify("Saved " + cfg.getCurrent()); }
            case NEW -> startNaming(Action.NEW, "");
            case RENAME -> startNaming(Action.RENAME, cfg.getCurrent());
            case DELETE -> {
                if (System.currentTimeMillis() > deleteArmedUntil) { deleteArmedUntil = System.currentTimeMillis() + 2500; return; }
                deleteArmedUntil = 0;
                String old = cfg.getCurrent();
                String next = null;
                for (String n : cfg.list()) if (!n.equals(old)) { next = n; break; }
                if (next == null) { Shatter.notify("You need at least one config"); return; }
                cfg.loadConfig(next);
                if (cfg.delete(old)) Shatter.notify("Deleted " + old);
            }
            case EXPORT -> {
                cfg.saveAll();
                gui.client().keyboard.setClipboard(cfg.exportCode());
                Shatter.notify("Config code copied to clipboard!");
            }
            case IMPORT -> {
                String clip = gui.client().keyboard.getClipboard();
                String name = cfg.importCode(clip);
                if (name == null) Shatter.notify("No valid SHATTER code in clipboard");
                else Shatter.notify("Imported as " + name);
            }
        }
    }

    private void startNaming(Action a, String preset) {
        naming = a;
        input.text = preset;
        input.focused = true;
        gui.search.focused = false;
    }

    private void finishNaming() {
        ConfigManager cfg = Shatter.config();
        String name = ConfigManager.sanitize(input.text);
        if (name.isEmpty()) { Shatter.notify("Use letters, numbers, - or _"); return; }
        if (naming == Action.NEW) {
            if (cfg.create(name)) Shatter.notify("Created " + name);
            else { Shatter.notify(name + " already exists"); return; }
        } else if (naming == Action.RENAME) {
            String old = cfg.getCurrent();
            if (name.equals(old)) { naming = null; return; }
            if (cfg.rename(old, name)) Shatter.notify("Renamed to " + name);
            else { Shatter.notify(name + " already exists"); return; }
        }
        naming = null;
        input.focused = false;
    }

    @Override
    boolean keyPressed(KeyInput in) {
        if (naming == null) return false;
        if (in.key() == GLFW.GLFW_KEY_ESCAPE) { naming = null; input.focused = false; return true; }
        if (in.key() == GLFW.GLFW_KEY_ENTER || in.key() == GLFW.GLFW_KEY_KP_ENTER) { finishNaming(); return true; }
        input.keyPressed(in);
        return true; // swallow everything while typing a name
    }

    @Override
    boolean charTyped(CharInput in) {
        if (naming == null) return false;
        input.charTyped(in);
        return true;
    }
}
