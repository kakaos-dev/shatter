package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Fly like in creative. Most servers kick for this - use with care. */
public class Flight extends Module {
    private final ModeSetting mode = mode("Mode", "Vanilla = creative flying. Velocity = direct control", "Vanilla", "Vanilla", "Velocity");
    private final NumberSetting speed = number("Speed", "Fly speed", 1.0, 0.1, 5, 0.1);
    private final BoolSetting antiKick = bool("Anti Kick", "Drop a tiny bit every second", true);
    private int ticks;

    public Flight() { super("Flight", "Fly in survival", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        var p = mc.player;
        ticks++;
        if (mode.is("Vanilla")) {
            p.getAbilities().flying = true;
            p.getAbilities().setFlySpeed(0.05f * speed.getFloat());
        } else {
            Vec3d dir = ElytraFly.inputDirection(p.getYaw());
            double vy = mc.options.jumpKey.isPressed() ? speed.get() * 0.6 : mc.options.sneakKey.isPressed() ? -speed.get() * 0.6 : 0;
            p.setVelocity(dir.x * speed.get(), vy, dir.z * speed.get());
        }
        if (antiKick.get() && ticks % 40 == 0 && !p.isOnGround()) {
            p.setVelocity(p.getVelocity().x, -0.04, p.getVelocity().z);
        }
    }

    @Override
    public void onDisable() {
        if (!inGame()) return;
        var a = mc.player.getAbilities();
        if (!mc.player.isCreative() && !mc.player.isSpectator()) {
            a.flying = false;
        }
        a.setFlySpeed(0.05f);
    }

    @Override public String getInfo() { return mode.get(); }
}
