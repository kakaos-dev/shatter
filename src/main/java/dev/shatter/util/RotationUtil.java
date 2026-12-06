package dev.shatter.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class RotationUtil {
    private RotationUtil() {}

    public static float[] angles(Vec3d target) {
        var p = MinecraftClient.getInstance().player;
        Vec3d eyes = p.getEyePos();
        double dx = target.x - eyes.x, dy = target.y - eyes.y, dz = target.z - eyes.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
        return new float[]{MathHelper.wrapDegrees(yaw), MathHelper.clamp(pitch, -90, 90)};
    }

    /** "Silent" rotation: tells the server we look there, our camera stays. */
    public static void lookPacket(Vec3d target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float[] a = angles(target);
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(a[0], a[1], mc.player.isOnGround(), mc.player.horizontalCollision));
    }
}
