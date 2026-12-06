package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Freecam: your camera flies around freely, your body stays where it is (client side only).
 * WASD = move, Space = up, Shift = down, Sprint key = faster.
 */
public class Freecam extends Module {
    private final NumberSetting speed = number("Speed", "Blocks per tick", 1.0, 0.1, 5, 0.1);
    private final NumberSetting sprintMul = number("Sprint Multiplier", "Speed x this while holding sprint", 2.5, 1, 6, 0.5);
    private final BoolSetting smooth = bool("Smooth", "Smooth start and stop", true);
    private final BoolSetting resetOnDamage = bool("Disable On Damage", "Turn freecam off when you get hurt", true);

    private Vec3d pos = Vec3d.ZERO, prevPos = Vec3d.ZERO, vel = Vec3d.ZERO;
    private float yaw, pitch;
    private float lastHealth;

    public Freecam() { super("Freecam", "Fly the camera around, your body stays", Category.RENDER); }

    public static Freecam get() { return Shatter.modules() == null ? null : Shatter.modules().get(Freecam.class); }

    public boolean active() { return isEnabled() && inGame(); }

    @Override
    public void onEnable() {
        if (!inGame()) { setEnabledSilently(false); return; }
        pos = prevPos = mc.player.getCameraPosVec(1f);
        vel = Vec3d.ZERO;
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        lastHealth = mc.player.getHealth();
        if (mc.worldRenderer != null) mc.worldRenderer.scheduleTerrainUpdate();
    }

    @Override
    public void onDisable() {
        if (mc.worldRenderer != null) mc.worldRenderer.scheduleTerrainUpdate();
    }

    @Override
    public void onTick() {
        if (!inGame()) { setEnabled(false); return; }
        if (resetOnDamage.get() && mc.player.getHealth() < lastHealth) { setEnabled(false); return; }
        lastHealth = mc.player.getHealth();
        var o = mc.options;
        double f = (o.forwardKey.isPressed() ? 1 : 0) - (o.backKey.isPressed() ? 1 : 0);
        double s = (o.leftKey.isPressed() ? 1 : 0) - (o.rightKey.isPressed() ? 1 : 0);
        double u = (o.jumpKey.isPressed() ? 1 : 0) - (o.sneakKey.isPressed() ? 1 : 0);
        double sp = speed.get() * (o.sprintKey.isPressed() ? sprintMul.get() : 1);
        float rad = yaw * MathHelper.RADIANS_PER_DEGREE;
        double sin = MathHelper.sin(rad), cos = MathHelper.cos(rad);
        Vec3d want = new Vec3d(-sin * f + cos * s, u, cos * f + sin * s);
        if (want.lengthSquared() > 1) want = want.normalize();
        want = want.multiply(sp);
        vel = smooth.get() ? vel.lerp(want, 0.45) : want;
        prevPos = pos;
        pos = pos.add(vel);
    }

    public void look(double dx, double dy) {
        yaw += (float) (dx * 0.15);
        pitch = MathHelper.clamp(pitch + (float) (dy * 0.15), -90f, 90f);
    }

    public Vec3d pos(float tickProgress) { return prevPos.lerp(pos, tickProgress); }
    public float yaw() { return yaw; }
    public float pitch() { return pitch; }
}
