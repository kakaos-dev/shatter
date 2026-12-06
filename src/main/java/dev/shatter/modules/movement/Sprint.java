package dev.shatter.modules.movement;

import dev.shatter.mixin.KeyBindingAccessor;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.ModeSetting;
import net.minecraft.client.util.InputUtil;

/**
 * Legit: holds the sprint key for you - vanilla decides if you can sprint, so it is safe on Paper/anticheats.
 * Omni: also sprints sideways/backwards (blatant).
 */
public class Sprint extends Module {
    private final ModeSetting mode = mode("Mode", "Legit = same as holding Ctrl. Omni = sprint in every direction", "Legit", "Legit", "Omni");

    public Sprint() {
        super("Sprint", "Always sprint", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        if (mode.is("Legit")) {
            mc.options.sprintKey.setPressed(true);
        } else {
            var p = mc.player;
            boolean moving = p.input.getMovementInput().lengthSquared() > 1.0E-4f;
            boolean canSprint = moving && !p.isSneaking() && !p.isUsingItem() && !p.horizontalCollision
                    && (p.getHungerManager().getFoodLevel() > 6 || p.getAbilities().allowFlying) && !p.isTouchingWater();
            if (canSprint) p.setSprinting(true);
        }
    }

    @Override
    public void onDisable() {
        // give the sprint key back its real state
        InputUtil.Key key = ((KeyBindingAccessor) mc.options.sprintKey).shatter$getBoundKey();
        boolean physicallyDown = key.getCategory() == InputUtil.Type.KEYSYM && InputUtil.isKeyPressed(mc.getWindow(), key.getCode());
        mc.options.sprintKey.setPressed(physicallyDown);
    }

    @Override public String getInfo() { return mode.get(); }
}
