package dev.shatter.setting;

import com.google.gson.JsonElement;

/** Not a real option - just a small section title in the GUI (e.g. "TAPS & TECH"). Never saved. */
public class LabelSetting extends Setting<String> {
    public LabelSetting(String title) { super(title, "", title); }

    @Override protected String validate(String v) { return v; }
    @Override public JsonElement toJson() { return null; }
    @Override public void fromJson(JsonElement json) {}
}
