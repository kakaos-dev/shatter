package dev.shatter.modules.client;

import dev.shatter.gui.clickgui.ClickGuiScreen;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import org.lwjgl.glfw.GLFW;

/** Opens the ClickGUI. Default key: Right Shift (can be rebound like any module). */
public class ClickGuiModule extends Module {
    public ClickGuiModule() {
        super("ClickGUI", "Opens this menu", Category.CLIENT);
        setBind(GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    @Override public boolean isToggleable() { return false; }
    @Override public boolean showInArrayList() { return false; }

    @Override
    public void setEnabled(boolean value) {
        // acts like a button: open the GUI, never stays "on"
        if (value && mc.currentScreen == null) dev.shatter.Shatter.openLater(new ClickGuiScreen());
    }

    @Override public void toggle() { setEnabled(true); }
}
