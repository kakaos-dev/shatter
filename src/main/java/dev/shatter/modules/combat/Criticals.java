package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.ModeSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/** Makes every hit a critical hit. */
public class Criticals extends Module {
    private final ModeSetting mode = mode("Mode", "Packet = invisible tiny hop. Jump = real mini jump", "Packet", "Packet", "Jump");

    public Criticals() { super("Criticals", "Every hit is a critical hit", Category.COMBAT); }

    @Override
    public void onAttack(Entity target) {
        if (!inGame() || !(target instanceof LivingEntity) || target instanceof EndCrystalEntity) return;
        var p = mc.player;
        if (!p.isOnGround() || p.isTouchingWater() || p.isInLava() || p.isClimbing() || p.hasVehicle()) return;
        if (mode.is("Packet")) {
            double x = p.getX(), y = p.getY(), z = p.getZ();
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, p.horizontalCollision));
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, p.horizontalCollision));
        } else {
            p.jump();
        }
    }

    @Override public String getInfo() { return mode.get(); }
}
