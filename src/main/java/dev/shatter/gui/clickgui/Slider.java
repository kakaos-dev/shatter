package dev.shatter.gui.clickgui;

import dev.shatter.setting.ColorSetting;
import dev.shatter.setting.NumberSetting;

/** The slider currently being dragged. */
final class Slider {
    private final NumberSetting number;
    private final ColorSetting color;
    private final int channel;
    private final int x, w;

    Slider(NumberSetting number, int x, int w) { this.number = number; this.color = null; this.channel = 0; this.x = x; this.w = w; }
    Slider(ColorSetting color, int channel, int x, int w) { this.number = null; this.color = color; this.channel = channel; this.x = x; this.w = w; }

    void update(double mouseX) {
        double t = Math.max(0, Math.min(1, (mouseX - x) / w));
        if (number != null) number.set(number.min + (number.max - number.min) * t);
        else color.setChannel(channel, (int) Math.round(t * 255));
        dev.shatter.Shatter.config().markDirty();
    }
}
