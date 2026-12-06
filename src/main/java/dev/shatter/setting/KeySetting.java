package dev.shatter.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A key (GLFW code, -1 = none). Used by macros. */
public class KeySetting extends Setting<Integer> {
    public KeySetting(String name, String description, int key) { super(name, description, key); }

    @Override protected Integer validate(Integer v) { return v == null ? null : Math.max(-1, Math.min(512, v)); }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) set(json.getAsInt());
    }
}
