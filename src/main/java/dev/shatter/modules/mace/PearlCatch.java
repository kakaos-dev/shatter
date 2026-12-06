package dev.shatter.modules.mace;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.KeySetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import dev.shatter.util.ItemUse;
import dev.shatter.util.RotationUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

/**
 * Pearl catch on one key: throws an ender pearl, then a wind charge that the pearl lands on,
 * so you teleport onto the wind charge and get launched.
 *  - Look: wind charge where you look, after the Catch Delay.
 *  - Upper: pearl straight up, wind charge straight up after the delay (big height).
 *  - Aim At Pearl: tracks your pearl and aims the wind charge where they meet.
 *  - Instant: both in the same tick (IPC, some servers block it).
 */
public class PearlCatch extends Module {
    private final KeySetting catchKey = key("Catch Key", "Throw pearl + catch it with a wind charge");
    private final ModeSetting mode = mode("Mode", "Look = where you look, Upper = straight up, Aim At Pearl = aims at the pearl, Instant = same tick", "Look", "Look", "Upper", "Aim At Pearl", "Instant");
    private final NumberSetting delay = number("Catch Delay", "Ticks between the pearl and the wind charge (1 tick = 50ms). Raise it a bit on high ping", 1, 0, 20, 1).visibleWhen(() -> !mode.is("Instant"));
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot after the catch", true);

    private int timer = -1, backSlot = -1;
    private EnderPearlEntity pearl;
    private float throwYaw, throwPitch;

    public PearlCatch() { super("PearlCatch", "Throw a pearl and catch it with a wind charge", Category.MACE); }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || key < 0 || key != catchKey.get() || timer >= 0 || mc.currentScreen != null) return;
        int p = InvUtil.findHotbar(Items.ENDER_PEARL), w = InvUtil.findHotbar(Items.WIND_CHARGE);
        if (p == -1) { Shatter.notify("No ender pearl in hotbar"); return; }
        if (w == -1) { Shatter.notify("No wind charge in hotbar"); return; }
        backSlot = mc.player.getInventory().getSelectedSlot();
        pearl = null;
        throwYaw = mc.player.getYaw();
        throwPitch = mode.is("Upper") ? -90f : mc.player.getPitch();
        ItemUse.use(p, throwYaw, throwPitch, false);
        if (mode.is("Instant")) {
            ItemUse.use(w, throwYaw, throwPitch, false);
            finish();
            return;
        }
        timer = delay.getInt();
        if (timer == 0) catchNow();
    }

    @Override
    public void onTick() {
        if (!inGame()) { timer = -1; return; }
        if (timer >= 0 && pearl == null) pearl = findPearl();
        if (timer > 0 && --timer == 0) catchNow();
    }

    private EnderPearlEntity findPearl() {
        EnderPearlEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EnderPearlEntity ep) || !ep.isAlive()) continue;
            if (ep.getOwner() != null && ep.getOwner() != mc.player) continue;
            double d = ep.squaredDistanceTo(mc.player.getEyePos());
            if (d < bestD && d < 30 * 30) { bestD = d; best = ep; }
        }
        return best;
    }

    private void catchNow() {
        timer = -1;
        int w = InvUtil.findHotbar(Items.WIND_CHARGE);
        if (w == -1) { finish(); return; }
        float yaw = throwYaw, pitch = throwPitch;
        if (mode.is("Aim At Pearl")) {
            if (pearl == null) pearl = findPearl();
            if (pearl != null) {
                Vec3d q = intercept(pearl);
                if (q != null) { float[] a = RotationUtil.angles(q); yaw = a[0]; pitch = a[1]; }
            }
        }
        ItemUse.use(w, yaw, pitch, false);
        finish();
    }

    /** Where the wind charge (constant speed, no gravity) meets the pearl (gravity, then drag, then move). */
    private Vec3d intercept(EnderPearlEntity e) {
        Vec3d eye = mc.player.getEyePos();
        double speed = net.minecraft.item.WindChargeItem.POWER;
        Vec3d pos = e.getEntityPos(), vel = e.getVelocity();
        Vec3d prev = pos;
        for (int m = 1; m <= 30; m++) {
            vel = vel.add(0, -0.03, 0).multiply(0.99);
            pos = pos.add(vel);
            double da = prev.distanceTo(eye) - speed * m, db = pos.distanceTo(eye) - speed * m;
            if (da == 0) return prev;
            if (Math.signum(da) != Math.signum(db)) return prev.add(pos.subtract(prev).multiply(da / (da - db)));
            prev = pos;
        }
        return null;
    }

    private void finish() {
        if (swapBack.get() && backSlot != -1) mc.player.getInventory().setSelectedSlot(backSlot);
        backSlot = -1;
        pearl = null;
    }

    @Override public String getInfo() { return mode.get(); }
}
