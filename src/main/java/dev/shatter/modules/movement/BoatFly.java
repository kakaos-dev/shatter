package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.util.math.Vec3d;

/** Fly with a boat: Jump = up, Sprint key = down, otherwise it floats. */
public class BoatFly extends Module {
    private final NumberSetting speed = number("Speed", "Horizontal blocks per tick", 1.0, 0.1, 4, 0.05);
    private final NumberSetting vertical = number("Vertical", "Up/down blocks per tick", 0.4, 0.05, 2, 0.05);
    private final NumberSetting fall = number("Glide", "Sink speed when no key is held (0 = float)", 0.0, 0, 0.2, 0.01);

    private double holdY = Double.NaN;

    @Override public void onDisable() { holdY = Double.NaN; }

    public BoatFly() { super("BoatFly", "Fly with a boat", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        Entity v = mc.player.getVehicle();
        if (!(v instanceof AbstractBoatEntity)) { holdY = Double.NaN; return; }
        Vec3d dir = ElytraFly.inputDirection(mc.player.getYaw());
        boolean up = mc.options.jumpKey.isPressed(), down = physicallyDown(mc.options.sprintKey); // Sprint module holds the key, so read the real key
        if (up || down || Double.isNaN(holdY)) holdY = v.getY();
        else holdY -= fall.get();
        double y = up ? vertical.get() : down ? -vertical.get() : (holdY - v.getY()) + v.getFinalGravity(); // cancels boat gravity
        v.setYaw(mc.player.getYaw());
        v.setVelocity(dir.x * speed.get(), y, dir.z * speed.get());
    }

    private boolean physicallyDown(net.minecraft.client.option.KeyBinding kb) {
        var key = ((dev.shatter.mixin.KeyBindingAccessor) kb).shatter$getBoundKey();
        return key.getCategory() == net.minecraft.client.util.InputUtil.Type.KEYSYM && net.minecraft.client.util.InputUtil.isKeyPressed(mc.getWindow(), key.getCode());
    }

    @Override public String getInfo() { return speed.display(); }
}
