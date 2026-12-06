package dev.shatter.render;

import dev.shatter.mixin.GameRendererAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** World position -> screen position (GUI units), for tracers and 2D ESP boxes. */
public final class Projection {
    private static Vec3d camPos;
    private static final Quaternionf inv = new Quaternionf();
    private static float tanHalf, aspect, sw, sh;

    private Projection() {}

    /** Call once per frame before projecting. */
    public static void setup(float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Camera cam = mc.gameRenderer.getCamera();
        camPos = cam.getCameraPos();
        inv.set(cam.getRotation()).conjugate();
        float fov = ((GameRendererAccessor) mc.gameRenderer).shatter$getFov(cam, tickDelta, true);
        tanHalf = (float) Math.tan(Math.toRadians(fov) / 2);
        sw = mc.getWindow().getScaledWidth();
        sh = mc.getWindow().getScaledHeight();
        aspect = sw / sh;
    }

    /** Returns {x, y, inFront(1/0)}. Points behind the camera are mirrored so tracers still point the right way. */
    public static float[] project(Vec3d world) {
        Vector3f v = new Vector3f((float) (world.x - camPos.x), (float) (world.y - camPos.y), (float) (world.z - camPos.z));
        inv.transform(v);
        float depth = -v.z;
        boolean front = depth > 0.05f;
        if (!front) depth = Math.max(Math.abs(depth), 0.05f);
        float nx = v.x / (depth * tanHalf * aspect), ny = v.y / (depth * tanHalf);
        if (!front) { nx *= 10; ny *= 10; }
        return new float[]{(nx + 1) / 2 * sw, (1 - ny) / 2 * sh, front ? 1 : 0};
    }
}
