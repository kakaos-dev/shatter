package dev.shatter.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    public final double min, max, step;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public int getInt() { return (int) Math.round(value); }
    public float getFloat() { return value.floatValue(); }

    @Override protected Double validate(Double v) {
        if (v == null || v.isNaN() || v.isInfinite()) return null;
        double clamped = Math.max(min, Math.min(max, v));
        if (step > 0) clamped = Math.round((clamped - min) / step) * step + min;
        // kill floating point noise like 4.500000001
        clamped = Math.round(clamped * 1000.0) / 1000.0;
        return Math.max(min, Math.min(max, clamped));
    }

    public String display() {
        if (step >= 1) return String.valueOf((long) Math.round(value));
        if (step >= 0.1) return String.format(java.util.Locale.ROOT, "%.1f", value);
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) set(json.getAsDouble());
    }
}
