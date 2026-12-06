package dev.shatter.modules.client;

import dev.shatter.Shatter;
import dev.shatter.gui.hud.HudEditorScreen;
import dev.shatter.module.Category;
import dev.shatter.module.Module;

/** Opens the HUD editor (also in the ClickGUI top bar: "Edit HUD"). */
public class HudEditorModule extends Module {
    public HudEditorModule() { super("HUD Editor", "Drag your HUD elements around", Category.CLIENT); }

    @Override public boolean isToggleable() { return false; }
    @Override public boolean showInArrayList() { return false; }

    @Override
    public void setEnabled(boolean value) {
        if (value && inGame()) Shatter.openLater(new HudEditorScreen(mc.currentScreen));
    }

    @Override public void toggle() { setEnabled(true); }
}
