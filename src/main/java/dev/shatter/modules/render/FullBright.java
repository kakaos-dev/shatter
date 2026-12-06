package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;

/** See in the dark. Uses a fake gamma value only for the lightmap - your options.txt stays untouched. */
public class FullBright extends Module {
    private final NumberSetting brightness = number("Brightness", "How bright (1 = vanilla max)", 10, 1, 16, 0.5);
    private SimpleOption<Double> fake;
    private double fakeValue = -1;

    public FullBright() {
        super("FullBright", "See everything without torches", Category.RENDER);
    }

    public static SimpleOption<Double> gammaFor(GameOptions options) {
        FullBright fb = Shatter.modules() == null ? null : Shatter.modules().get(FullBright.class);
        if (fb == null || !fb.isEnabled()) return options.getGamma();
        double v = fb.brightness.get();
        if (fb.fake == null || fb.fakeValue != v) {
            // the constructor does not validate, so values above 1.0 are allowed here
            fb.fake = new SimpleOption<>("options.gamma", SimpleOption.emptyTooltip(), (t, val) -> Text.empty(),
                    SimpleOption.DoubleSliderCallbacks.INSTANCE, v, val -> {});
            fb.fakeValue = v;
        }
        return fb.fake;
    }
}
