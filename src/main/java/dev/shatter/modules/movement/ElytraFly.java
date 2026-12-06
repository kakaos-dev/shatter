package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.util.math.Vec3d;

/** Better elytra flight. Boost = speeds you up where you look. Control = full WASD control + hover. */
public class ElytraFly extends Module {
    private final ModeSetting mode = mode("Mode", "Boost or Control", "Boost", "Boost", "Control");
    private final NumberSetting speed = number("Speed", "Horizontal speed (blocks/tick)", 1.8, 0.1, 5, 0.1);
    private final NumberSetting vSpeed = number("Vertical", "Up/down speed (Control)", 1.0, 0.1, 3, 0.1).visibleWhen(() -> mode.is("Control"));
    private final NumberSetting boost = number("Boost", "Acceleration per tick (Boost)", 0.05, 0.01, 0.3, 0.01).visibleWhen(() -> mode.is("Boost"));
    private final BoolSetting noFallFlying = bool("Anti Kick", "Fall a tiny bit while hovering", true).visibleWhen(() -> mode.is("Control"));
    private int ticks;

    public ElytraFly() { super("ElytraFly", "Fly faster with an elytra", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame() || !mc.player.isGliding()) return;
        var p = mc.player;
        ticks++;
        Vec3d look = p.getRotationVector();
        if (mode.is("Boost")) {
            if (!mc.options.forwardKey.isPressed()) return;
            Vec3d v = p.getVelocity().add(look.x * boost.get(), look.y * boost.get(), look.z * boost.get());
            double h = Math.sqrt(v.x * v.x + v.z * v.z);
            if (h > speed.get()) v = new Vec3d(v.x / h * speed.get(), v.y, v.z / h * speed.get());
            p.setVelocity(v);
        } else {
            Vec3d dir = inputDirection(p.getYaw());
            double vy = 0;
            if (mc.options.jumpKey.isPressed()) vy = vSpeed.get();
            else if (mc.options.sneakKey.isPressed()) vy = -vSpeed.get();
            else if (noFallFlying.get() && ticks % 20 == 0) vy = -0.04;
            p.setVelocity(dir.x * speed.get(), vy, dir.z * speed.get());
        }
    }

    /** WASD -> world direction (unit vector, or zero). */
    static Vec3d inputDirection(float yaw) {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        float f = 0, s = 0;
        if (mc.options.forwardKey.isPressed()) f++;
        if (mc.options.backKey.isPressed()) f--;
        if (mc.options.leftKey.isPressed()) s++;
        if (mc.options.rightKey.isPressed()) s--;
        if (f == 0 && s == 0) return Vec3d.ZERO;
        double rad = Math.toRadians(yaw);
        double sin = Math.sin(rad), cos = Math.cos(rad);
        double x = s * cos - f * sin, z = f * cos + s * sin;
        double len = Math.sqrt(x * x + z * z);
        return new Vec3d(x / len, 0, z / len);
    }

    @Override public String getInfo() { return mode.get(); }
}
