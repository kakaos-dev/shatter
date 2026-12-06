package dev.shatter.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

/** Base class for every module option. Values are always validated, never trusted. */
public abstract class Setting<T> {
    public final String name;
    public final String description;
    protected final T defaultValue;
    protected T value;
    private BooleanSupplier visible = () -> true;
    private Runnable onChange = () -> {};

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public T get() { return value; }

    public void set(T newValue) {
        T valid = validate(newValue);
        if (valid == null) return;
        boolean changed = !valid.equals(value);
        value = valid;
        if (changed) {
            onChange.run();
            if (dev.shatter.Shatter.config() != null) dev.shatter.Shatter.config().markDirty();
        }
    }

    public void reset() { set(defaultValue); }

    public T getDefault() { return defaultValue; }

    public boolean isVisible() { return visible.getAsBoolean(); }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibleWhen(BooleanSupplier condition) {
        this.visible = condition;
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S onChange(Runnable r) {
        this.onChange = r;
        return (S) this;
    }

    /** Returns a valid version of the value, or null to reject it. */
    protected abstract T validate(T v);

    public abstract JsonElement toJson();

    /** Reads a value from JSON. Bad / unexpected data is ignored (keeps the current value). */
    public abstract void fromJson(JsonElement json);
}
