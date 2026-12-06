package dev.shatter.modules.movement;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;

/**
 * Riptide trident boost.
 *  - Multiplier: how much stronger the riptide launch is.
 *  - Anywhere: use riptide without water or rain (movement is client side, so it still flies you;
 *    the server won't do the spin attack damage there, and some anticheats flag it).
 */
public class TridentBoost extends Module {
    private final NumberSetting multiplier = number("Multiplier", "Riptide launch strength (1 = vanilla)", 2.0, 0.5, 6, 0.1);
    private final BoolSetting anywhere = bool("Anywhere", "Riptide without water or rain", true);
    private final BoolSetting noFallAfter = bool("Cancel Fall", "Slow down at the top so you don't take a big fall", false);
    private final NumberSetting maxSpeed = number("Max Speed", "Cap the launch speed (blocks per tick)", 8, 1, 20, 0.5);

    private int topTicks = -1;

    public TridentBoost() { super("TridentBoost", "Stronger riptide, also without water", Category.MOVEMENT); }

    public static TridentBoost get() { return Shatter.modules() == null ? null : Shatter.modules().get(TridentBoost.class); }

    public boolean active() { return isEnabled() && inGame(); }
    public boolean anywhere() { return active() && anywhere.get(); }

    /** Scales the riptide velocity vanilla is about to add. */
    public double[] scale(double x, double y, double z) {
        double m = multiplier.get();
        x *= m; y *= m; z *= m;
        double len = Math.sqrt(x * x + y * y + z * z), cap = maxSpeed.get();
        if (len > cap) { double f = cap / len; x *= f; y *= f; z *= f; }
        topTicks = 0;
        return new double[]{x, y, z};
    }

    @Override
    public void onTick() {
        if (!inGame() || topTicks < 0) return;
        var p = mc.player;
        topTicks++;
        if (noFallAfter.get() && topTicks > 3 && p.getVelocity().y < 0 && p.getVelocity().y > -0.2) {
            p.setVelocity(p.getVelocity().x, -0.05, p.getVelocity().z);
            p.fallDistance = 0;
        }
        if (p.isOnGround() || p.isTouchingWater() || topTicks > 100) topTicks = -1;
    }

    @Override public String getInfo() { return "x" + multiplier.display(); }
}
