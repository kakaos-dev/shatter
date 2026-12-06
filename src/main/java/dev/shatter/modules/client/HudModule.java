package dev.shatter.modules.client;

import dev.shatter.hud.HudRenderer;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import net.minecraft.client.gui.DrawContext;

public class HudModule extends Module {
    public final BoolSetting watermark = bool("Watermark", "SHATTER logo, FPS, ping and server", true);
    public final BoolSetting watermarkFps = bool("Watermark FPS", "Show FPS and ping in the watermark and ClickGUI (turn off for streams/screenshots)", true);
    public final BoolSetting arrayList = bool("ArrayList", "List of enabled modules", true);
    public final BoolSetting coords = bool("Coords", "Coordinates, nether coords, direction, speed", true);
    public final BoolSetting targetHud = bool("Target HUD", "Info about your current target", true);
    public final BoolSetting totems = bool("Totem Count", "Totems left, next to the hotbar", true);
    public final BoolSetting keystrokes = bool("Keystrokes", "W A S D, mouse buttons and CPS", true);
    public final BoolSetting session = bool("Session", "Kills, deaths and play time (top middle)", true);
    public final BoolSetting potions = bool("Potions", "Your effects bottom-right (hides the vanilla icons)", true);
    public final BoolSetting shadow = bool("Text Shadow", "Shadow behind HUD text", true);
    public final dev.shatter.setting.NumberSetting scale = number("Scale", "Size of the whole HUD", 1.0, 0.6, 1.6, 0.05);

    public final HudRenderer renderer = new HudRenderer(this);

    public HudModule() {
        super("HUD", "SHATTER overlay (move it with Edit HUD)", Category.CLIENT);
        setEnabledSilently(true);
    }

    @Override public boolean showInArrayList() { return false; }

    @Override
    public void onRender2D(DrawContext context, float tickDelta) {
        renderer.render(context, tickDelta);
    }
}
