package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;

/** Hides annoying effects. The actual hiding happens in the render mixins. */
public class NoRender extends Module {
    public final BoolSetting fire = bool("Fire", "No fire on your screen", true);
    public final BoolSetting totem = bool("Totem Pop", "No big totem animation", true);
    public final BoolSetting hurtCam = bool("Hurt Cam", "No screen shake when hit", true);

    public NoRender() { super("NoRender", "Hide fire, totem animation, hurt shake", Category.RENDER); }

    public static boolean on(java.util.function.Function<NoRender, BoolSetting> s) {
        NoRender n = Shatter.modules() == null ? null : Shatter.modules().get(NoRender.class);
        return n != null && n.isEnabled() && s.apply(n).get();
    }
}
