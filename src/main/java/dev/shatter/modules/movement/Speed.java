package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Strafe speed: keeps your speed and lets you turn instantly mid-air. */
public class Speed extends Module {
    private final NumberSetting speed = number("Speed", "Blocks per tick", 0.32, 0.2, 1.0, 0.01);
    private final BoolSetting autoJump = bool("Auto Jump", "Bunny hop while moving", true);

    public Speed() { super("Speed", "Move faster (strafe)", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        var p = mc.player;
        if (p.isGliding() || p.getAbilities().flying || p.isTouchingWater() || p.isInLava() || p.hasVehicle() || p.isSneaking()) return;
        Vec3d dir = ElytraFly.inputDirection(p.getYaw());
        if (dir == Vec3d.ZERO) return;
        if (autoJump.get() && p.isOnGround()) p.jump();
        double s = speed.get();
        p.setVelocity(dir.x * s, p.getVelocity().y, dir.z * s);
    }

    @Override public String getInfo() { return speed.display(); }
}
