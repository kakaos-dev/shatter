package dev.shatter.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public class ModeSetting extends Setting<String> {
    public final List<String> modes;

    public ModeSetting(String name, String description, String defaultValue, String... modes) {
        super(name, description, defaultValue);
        this.modes = List.of(modes);
        if (!this.modes.contains(defaultValue)) throw new IllegalArgumentException("Default mode not in list: " + defaultValue);
    }

    public boolean is(String mode) { return value.equals(mode); }

    public int index() { return modes.indexOf(value); }

    public void cycle(int dir) {
        int i = Math.floorMod(index() + dir, modes.size());
        set(modes.get(i));
    }

    @Override protected String validate(String v) {
        if (v == null) return null;
        for (String m : modes) if (m.equalsIgnoreCase(v)) return m;
        return null;
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) set(json.getAsString());
    }
}
