package dev.shatter.util;

import dev.shatter.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;

/**
 * Attacks like a real left click: looks at the target and runs vanilla's own click.
 * Servers (2b2t) see exactly what a normal player sends.
 */
public final class Attack {
    private Attack() {}

    private static boolean aimed(MinecraftClient mc, Entity e) {
        return mc.crosshairTarget instanceof EntityHitResult h && h.getEntity() == e;
    }

    /** Returns true if the click hit {@code e}. Your camera stays where it was (the server is told the look first). */
    public static boolean click(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (aimed(mc, e)) return ((MinecraftClientAccessor) mc).shatter$doAttack();
        float yaw = p.getYaw(), pitch = p.getPitch();
        float[] a = RotationUtil.angles(e.getBoundingBox().getCenter());
        p.setYaw(a[0]);
        p.setPitch(a[1]);
        mc.gameRenderer.updateCrosshairTarget(1f);
        boolean hit = aimed(mc, e); // false = wall in the way or out of reach
        if (hit) {
            RotationUtil.lookPacket(e.getBoundingBox().getCenter());
            hit = ((MinecraftClientAccessor) mc).shatter$doAttack();
        }
        p.setYaw(yaw);
        p.setPitch(pitch);
        mc.gameRenderer.updateCrosshairTarget(1f);
        return hit;
    }
}
