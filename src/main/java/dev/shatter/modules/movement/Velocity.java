package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;

/** No knockback. (The packets are blocked in ClientPlayNetworkHandlerMixin.) */
public class Velocity extends Module {
    public final BoolSetting hits = bool("Hits", "No knockback from hits", true);
    public final BoolSetting explosions = bool("Explosions", "No knockback from crystals / TNT", true);

    public Velocity() { super("Velocity", "Take no knockback", Category.MOVEMENT); }
}
