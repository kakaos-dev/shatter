package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Anim;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.KeySetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.util.InputUtil;

/** Hold the zoom key to zoom in smoothly. Scroll while zooming to zoom more or less. */
public class Zoom extends Module {
    private final KeySetting zoomKey = key("Zoom Key", "Hold to zoom (default C)");
    private final NumberSetting factor = number("Zoom", "How much it zooms", 4, 1.5, 15, 0.5);
    private final BoolSetting scroll = bool("Scroll", "Mouse wheel changes the zoom while zooming", true);
    private final BoolSetting smooth = bool("Smooth", "Smooth zoom animation", true);
    private final BoolSetting cinematic = bool("Cinematic Camera", "Smooth mouse while zoomed", true);

    private float cur = 1f, extra = 1f;
    private boolean wasZooming, prevCinematic;

    public Zoom() {
        super("Zoom", "Hold a key to zoom in", Category.RENDER);
        zoomKey.set(InputUtil.GLFW_KEY_C);
    }

    public static Zoom get() { return Shatter.modules() == null ? null : Shatter.modules().get(Zoom.class); }

    public boolean zooming() {
        return isEnabled() && inGame() && mc.currentScreen == null && zoomKey.get() >= 0 && InputUtil.isKeyPressed(mc.getWindow(), zoomKey.get());
    }

    /** Called with vanilla's FOV, returns the zoomed FOV. */
    public float apply(float fov) {
        boolean z = zooming();
        if (z != wasZooming) {
            if (z) { prevCinematic = mc.options.smoothCameraEnabled; if (cinematic.get()) mc.options.smoothCameraEnabled = true; extra = 1f; }
            else mc.options.smoothCameraEnabled = prevCinematic;
            wasZooming = z;
        }
        float target = z ? factor.get().floatValue() * extra : 1f;
        cur = smooth.get() ? Anim.smooth(cur, target, 14f) : target;
        if (Math.abs(cur - 1f) < 0.001f) return fov;
        return fov / cur;
    }

    /** True = the scroll was used for zoom (don't change hotbar slot). */
    public boolean onScroll(double amount) {
        if (!scroll.get() || !zooming()) return false;
        extra = (float) Math.max(0.3, Math.min(4, extra * (amount > 0 ? 1.15 : 1 / 1.15)));
        return true;
    }

    @Override public void onDisable() { if (wasZooming && inGame()) mc.options.smoothCameraEnabled = prevCinematic; wasZooming = false; cur = 1f; }
}
