package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.util.math.Vec3d;

/** Faster horses, pigs, striders, camels (and boats if you want) while you ride them. */
public class EntitySpeed extends Module {
    private final NumberSetting speed = number("Speed", "Blocks per tick", 0.8, 0.1, 3, 0.05);
    private final BoolSetting boats = bool("Boats", "Also speed up boats", false);
    private final BoolSetting onlyOnGround = bool("Only On Ground", "Only while the mount is on the ground", false);

    public EntitySpeed() { super("EntitySpeed", "Ride mounts faster", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        Entity v = mc.player.getVehicle();
        if (v == null || (v instanceof AbstractBoatEntity && !boats.get())) return;
        if (onlyOnGround.get() && !v.isOnGround()) return;
        Vec3d dir = ElytraFly.inputDirection(mc.player.getYaw());
        if (dir == Vec3d.ZERO) return;
        double s = speed.get();
        v.setVelocity(dir.x * s, v.getVelocity().y, dir.z * s);
    }

    @Override public String getInfo() { return speed.display(); }
}
