package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;

/** Don't slow down while eating / blocking / drawing a bow. (See ClientPlayerEntityMixin.) */
public class NoSlow extends Module {
    public NoSlow() { super("NoSlow", "Full speed while eating", Category.MOVEMENT); }
}
