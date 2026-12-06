package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.NumberSetting;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

/** Walk up full blocks without jumping. */
public class Step extends Module {
    private final NumberSetting height = number("Height", "How high you can step", 1.0, 0.6, 2.5, 0.1);

    public Step() { super("Step", "Walk up blocks", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        EntityAttributeInstance a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (a != null && a.getBaseValue() != height.get()) a.setBaseValue(height.get());
    }

    @Override
    public void onDisable() {
        if (!inGame()) return;
        EntityAttributeInstance a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (a != null) a.setBaseValue(0.6);
    }

    @Override public String getInfo() { return height.display(); }
}
