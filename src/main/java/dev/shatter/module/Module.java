package dev.shatter.module;

import dev.shatter.Shatter;
import dev.shatter.setting.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A SHATTER feature. Subclasses add settings in their constructor and override the hooks they need.
 * All hooks are called on the render/game thread and are wrapped in try/catch by the ModuleManager.
 */
public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    public final String name;
    public final String description;
    public final Category category;

    private boolean enabled;
    private int bind = -1; // GLFW key code, -1 = none
    private final List<Setting<?>> settings = new ArrayList<>();

    /** Animation helper for GUIs (0..1). */
    public float toggleAnim;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    protected BoolSetting bool(String name, String desc, boolean def) { return add(new BoolSetting(name, desc, def)); }
    protected NumberSetting number(String name, String desc, double def, double min, double max, double step) { return add(new NumberSetting(name, desc, def, min, max, step)); }
    protected ModeSetting mode(String name, String desc, String def, String... modes) { return add(new ModeSetting(name, desc, def, modes)); }
    protected ColorSetting color(String name, String desc, int argb) { return add(new ColorSetting(name, desc, argb)); }
    protected KeySetting key(String name, String desc) { return add(new KeySetting(name, desc, -1)); }
    protected StringSetting text(String name, String desc, String def) { return add(new StringSetting(name, desc, def)); }
    protected void section(String title) { add(new LabelSetting(title)); }

    public List<Setting<?>> getSettings() { return Collections.unmodifiableList(settings); }

    public Setting<?> getSetting(String name) {
        for (Setting<?> s : settings) if (s.name.equalsIgnoreCase(name)) return s;
        return null;
    }

    public boolean isEnabled() { return enabled; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        try {
            if (value) onEnable(); else onDisable();
        } catch (Throwable t) {
            Shatter.LOGGER.error("[SHATTER] Error while toggling " + name, t);
        }
        if (Shatter.config() != null) Shatter.config().markDirty();
    }

    /** Sets the state without calling onEnable/onDisable (used when loading configs before the world exists). */
    public void setEnabledSilently(boolean value) { enabled = value; }

    public int getBind() { return bind; }

    public void setBind(int key) {
        bind = key;
        if (Shatter.config() != null) Shatter.config().markDirty();
    }

    /** Extra info shown in the ArrayList, e.g. the current mode. */
    public String getInfo() { return null; }

    /** If false the module does not show in the ArrayList (e.g. ClickGUI). */
    public boolean showInArrayList() { return true; }

    /** True = onKeyPressed is called even while the module is off (e.g. setting corners). */
    public boolean alwaysListenKeys() { return false; }

    /** True = drawn under the HUD (things placed in the world: ESP boxes, trails...). */
    public boolean isWorldOverlay() { return false; }

    /** Modules that act like a button (ClickGUI) instead of staying on. */
    public boolean isToggleable() { return true; }

    protected static boolean inGame() { return mc.player != null && mc.world != null && mc.interactionManager != null; }

    // ---- hooks ----
    public void onEnable() {}
    public void onDisable() {}
    /** Called at the start of every client tick (20x per second). */
    public void onTick() {}
    /** Called when a key is pressed in game (no screen open) while this module is enabled. */
    public void onKeyPressed(int key) {}
    /** Called right before you attack an entity (left click, KillAura...). */
    public void onAttack(net.minecraft.entity.Entity target) {}
    /** Called right after you attacked an entity. */
    public void onAttackPost(net.minecraft.entity.Entity target) {}
    /** Called every frame after the vanilla HUD. */
    public void onRender2D(DrawContext context, float tickDelta) {}
}
