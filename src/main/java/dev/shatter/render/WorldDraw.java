package dev.shatter.render;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** 3D shapes drawn on the HUD layer by projecting world points (call Projection.setup first). */
public final class WorldDraw {
    private WorldDraw() {}

    private static final int[][] EDGES = {{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};

    /** Wireframe box. Returns false if it is (partly) behind the camera. */
    public static boolean box(DrawContext ctx, Box b, int color, float thickness, boolean fill) {
        float[][] p = new float[8][];
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            Vec3d c = new Vec3d((i & 1) == 0 ? b.minX : b.maxX, ((i >> 1) & 1) == 0 ? b.minY : b.maxY, ((i >> 2) & 1) == 0 ? b.minZ : b.maxZ);
            p[i] = Projection.project(c);
            if (p[i][2] == 0) return false;
            minX = Math.min(minX, p[i][0]); minY = Math.min(minY, p[i][1]);
            maxX = Math.max(maxX, p[i][0]); maxY = Math.max(maxY, p[i][1]);
        }
        if (maxX - minX > 3000 || maxY - minY > 3000) return false;
        if (fill) {
            float w = maxX - minX, h = maxY - minY;
            Render2D.roundRect(ctx, minX, minY, w, h, Math.min(3, Math.min(w, h) / 3), (color & 0xFFFFFF) | 0x1E000000);
        }
        for (int[] e : EDGES) Render2D.line(ctx, p[e[0]][0], p[e[0]][1], p[e[1]][0], p[e[1]][1], thickness, color);
        return true;
    }

    /** Flat square on top of a block (y = top), e.g. light level markers. */
    public static boolean flat(DrawContext ctx, double x, double y, double z, double size, int color, boolean cross) {
        double o = (1 - size) / 2;
        float[] a = Projection.project(new Vec3d(x + o, y, z + o));
        float[] b = Projection.project(new Vec3d(x + 1 - o, y, z + o));
        float[] c = Projection.project(new Vec3d(x + 1 - o, y, z + 1 - o));
        float[] d = Projection.project(new Vec3d(x + o, y, z + 1 - o));
        if (a[2] == 0 || b[2] == 0 || c[2] == 0 || d[2] == 0) return false;
        Render2D.line(ctx, a[0], a[1], b[0], b[1], 1f, color);
        Render2D.line(ctx, b[0], b[1], c[0], c[1], 1f, color);
        Render2D.line(ctx, c[0], c[1], d[0], d[1], 1f, color);
        Render2D.line(ctx, d[0], d[1], a[0], a[1], 1f, color);
        if (cross) {
            Render2D.line(ctx, a[0], a[1], c[0], c[1], 1f, color);
            Render2D.line(ctx, b[0], b[1], d[0], d[1], 1f, color);
        }
        return true;
    }
}
