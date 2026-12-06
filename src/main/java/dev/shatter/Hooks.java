package dev.shatter;

import net.minecraft.client.sound.SoundInstance;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Extension points that add-ons (Premium) can listen to. */
public final class Hooks {
    private Hooks() {}
    public static Consumer<SoundInstance> sound;
    public static BiConsumer<Integer, BlockPos> globalEvent;
}
