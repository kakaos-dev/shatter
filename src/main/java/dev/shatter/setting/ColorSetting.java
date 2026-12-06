package dev.shatter.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** ARGB color. Saved as "#AARRGGBB". */
public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int argb) {
        super(name, description, argb);
    }

    public int red() { return (value >> 16) & 0xFF; }
    public int green() { return (value >> 8) & 0xFF; }
    public int blue() { return value & 0xFF; }
    public int alpha() { return (value >>> 24) & 0xFF; }

    public void setChannel(int channel, int v) {
        v = Math.max(0, Math.min(255, v));
        int shift = switch (channel) { case 0 -> 16; case 1 -> 8; case 2 -> 0; default -> 24; };
        set((value & ~(0xFF << shift)) | (v << shift));
    }

    public int channel(int channel) {
        return switch (channel) { case 0 -> red(); case 1 -> green(); case 2 -> blue(); default -> alpha(); };
    }

    @Override protected Integer validate(Integer v) { return v; }

    @Override public JsonElement toJson() { return new JsonPrimitive(String.format("#%08X", value)); }

    @Override public void fromJson(JsonElement json) {
        if (json == null || !json.isJsonPrimitive()) return;
        try {
            if (json.getAsJsonPrimitive().isNumber()) { set(json.getAsInt()); return; }
            String s = json.getAsString().trim();
            if (s.startsWith("#")) s = s.substring(1);
            if (s.length() == 6) s = "FF" + s;
            if (s.length() != 8) return;
            set((int) Long.parseLong(s, 16));
        } catch (NumberFormatException ignored) {
        }
    }
}
