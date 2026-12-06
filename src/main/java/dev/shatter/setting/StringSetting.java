package dev.shatter.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Short text (chat macros). Max 256 chars, no line breaks. */
public class StringSetting extends Setting<String> {
    public static final int MAX = 256;

    public StringSetting(String name, String description, String value) { super(name, description, value); }

    @Override protected String validate(String v) {
        if (v == null) return null;
        v = v.replace("\n", "").replace("\r", "").replace("§", "");
        return v.length() > MAX ? v.substring(0, MAX) : v;
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) set(json.getAsString());
    }
}
