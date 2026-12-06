package dev.shatter.modules.misc;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.util.Hand;

/** Stops servers from kicking you for being AFK. */
public class AntiAFK extends Module {
    private final NumberSetting interval = number("Interval", "Seconds between actions", 15, 3, 120, 1);
    private final BoolSetting jump = bool("Jump", "Jump", true);
    private final BoolSetting swing = bool("Swing", "Swing your arm", true);
    private final BoolSetting turn = bool("Turn", "Turn your head a bit", true);
    private int timer;

    public AntiAFK() { super("AntiAFK", "Don't get kicked for being AFK", Category.MISC); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        if (++timer < interval.getInt() * 20) return;
        timer = 0;
        var p = mc.player;
        if (jump.get() && p.isOnGround()) p.jump();
        if (swing.get()) p.swingHand(Hand.MAIN_HAND);
        if (turn.get()) p.setYaw(p.getYaw() + (p.getRandom().nextBoolean() ? 15 : -15));
    }
}
