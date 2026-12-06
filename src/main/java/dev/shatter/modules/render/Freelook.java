package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;

/** Freelook: look around with the camera while your player keeps looking (and walking) the same way. */
public class Freelook extends Module {
    private final BoolSetting thirdPerson = bool("Third Person", "Switch to third person while freelooking", true);
    private final BoolSetting invertPitch = bool("Invert Pitch", "Up and down reversed", false);

    private float yaw, pitch;
    private Perspective prev;

    public Freelook() { super("Freelook", "Look around without turning your player", Category.RENDER); }

    public static Freelook get() { return Shatter.modules() == null ? null : Shatter.modules().get(Freelook.class); }

    public boolean active() {
        if (!isEnabled() || !inGame()) return false;
        Freecam fc = Freecam.get();
        return fc == null || !fc.active();
    }

    @Override
    public void onEnable() {
        if (!inGame()) { setEnabledSilently(false); return; }
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        prev = mc.options.getPerspective();
        if (thirdPerson.get()) mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    @Override
    public void onDisable() {
        if (prev != null && thirdPerson.get()) mc.options.setPerspective(prev);
        prev = null;
    }

    public void look(double dx, double dy) {
        yaw += (float) (dx * 0.15);
        pitch = MathHelper.clamp(pitch + (float) ((invertPitch.get() ? -dy : dy) * 0.15), -90f, 90f);
    }

    public float yaw() { return yaw; }
    public float pitch() { return pitch; }
}
