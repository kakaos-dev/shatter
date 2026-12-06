package dev.shatter.render;

import dev.shatter.Shatter;
import dev.shatter.modules.client.InterfaceModule;
import dev.shatter.render.font.Fonts;
import dev.shatter.render.font.ShatterFont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

/**
 * All low-level drawing lives here (shapes, glow, text), so a Minecraft update only needs
 * changes in this file and the mixins instead of in every module.
 */
public final class Render2D {
    private Render2D() {}

    public static TextRenderer font() { return MinecraftClient.getInstance().textRenderer; }

    /** True = smooth TrueType font, false = Minecraft pixel font (Client > Interface > Font). */
    public static boolean smooth() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return (m == null || m.font.is("Smooth")) && Fonts.BODY.available();
    }

    private static float sf() { return Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor()); }

    // ------------------------------------------------------------------ rectangles

    public static void rect(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        if (x2 <= x1 || y2 <= y1) return;
        ctx.fill(x1, y1, x2, y2, color);
    }

    /** Float rectangle (sub-pixel precise, uses real screen pixels). */
    public static void rectF(DrawContext ctx, float x1, float y1, float x2, float y2, int color) {
        if (x2 <= x1 || y2 <= y1) return;
        float s = sf();
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.scale(1 / s, 1 / s);
        ctx.fill(Math.round(x1 * s), Math.round(y1 * s), Math.round(x2 * s), Math.round(y2 * s), color);
        m.popMatrix();
    }

    private static void quarter(DrawContext ctx, Identifier tex, float x, float y, float r, int u, int v, int color) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(r / 64f, r / 64f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, 0, 0, u, v, 64, 64, 64, 64, 128, 128, color);
        m.popMatrix();
    }

    /** Anti-aliased rounded rectangle. */
    public static void roundRect(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r < 0.5f) { rectF(ctx, x, y, x + w, y + h, color); return; }
        Identifier c = Textures.CIRCLE.id();
        quarter(ctx, c, x, y, r, 0, 0, color);
        quarter(ctx, c, x + w - r, y, r, 64, 0, color);
        quarter(ctx, c, x, y + h - r, r, 0, 64, color);
        quarter(ctx, c, x + w - r, y + h - r, r, 64, 64, color);
        rectF(ctx, x + r, y, x + w - r, y + r, color);
        rectF(ctx, x, y + r, x + w, y + h - r, color);
        rectF(ctx, x + r, y + h - r, x + w - r, y + h, color);
    }

    /** Rounded rectangle with a left -> right gradient (no overlapping layers, so no seams). */
    public static void gradientRoundRect(DrawContext ctx, float x, float y, float w, float h, float r, int left, int right) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r < 0.5f) { hGradientF(ctx, x, y, x + w, y + h, left, right); return; }
        Identifier c = Textures.CIRCLE.id();
        float t = r / w; // color at the end of the rounded part
        int l2 = lerpColor(left, right, t), r2 = lerpColor(left, right, 1 - t);
        quarter(ctx, c, x, y, r, 0, 0, left);
        quarter(ctx, c, x, y + h - r, r, 0, 64, left);
        rectF(ctx, x, y + r, x + r, y + h - r, left);
        quarter(ctx, c, x + w - r, y, r, 64, 0, right);
        quarter(ctx, c, x + w - r, y + h - r, r, 64, 64, right);
        rectF(ctx, x + w - r, y + r, x + w, y + h - r, right);
        hGradientF(ctx, x + r, y, x + w - r, y + h, l2, r2);
    }

    /** Thin anti-aliased rounded outline (about 1 screen pixel). */
    public static void roundOutline(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
        float t = 1f / sf();
        Identifier ring = Textures.RING.id();
        quarter(ctx, ring, x, y, r, 0, 0, color);
        quarter(ctx, ring, x + w - r, y, r, 64, 0, color);
        quarter(ctx, ring, x, y + h - r, r, 0, 64, color);
        quarter(ctx, ring, x + w - r, y + h - r, r, 64, 64, color);
        rectF(ctx, x + r, y, x + w - r, y + t, color);
        rectF(ctx, x + r, y + h - t, x + w - r, y + h, color);
        rectF(ctx, x, y + r, x + t, y + h - r, color);
        rectF(ctx, x + w - t, y + r, x + w, y + h - r, color);
    }

    public static void circle(DrawContext ctx, float cx, float cy, float radius, int color) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(cx - radius, cy - radius);
        m.scale(radius * 2 / 128f, radius * 2 / 128f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Textures.CIRCLE.id(), 0, 0, 0, 0, 128, 128, 128, 128, 128, 128, color);
        m.popMatrix();
    }

    /** Soft round light. */
    public static void glow(DrawContext ctx, float cx, float cy, float radius, int color) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(cx - radius, cy - radius);
        m.scale(radius * 2 / 128f, radius * 2 / 128f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Textures.GLOW.id(), 0, 0, 0, 0, 128, 128, 128, 128, 128, 128, color);
        m.popMatrix();
    }

    /** Soft shadow / glow around a box (9-slice of a blurred rounded rect). spread = size of the soft edge. */
    public static void softShadow(DrawContext ctx, float x, float y, float w, float h, float spread, int color) {
        Identifier t = Textures.SHADOW.id();
        float c = spread; // corner size on screen
        float x0 = x - spread, y0 = y - spread, x1 = x + w + spread, y1 = y + h + spread;
        float midW = (x1 - x0) - 2 * c, midH = (y1 - y0) - 2 * c;
        // corners
        slice(ctx, t, x0, y0, c, c, 0, 0, 32, 32, color);
        slice(ctx, t, x1 - c, y0, c, c, 64, 0, 32, 32, color);
        slice(ctx, t, x0, y1 - c, c, c, 0, 64, 32, 32, color);
        slice(ctx, t, x1 - c, y1 - c, c, c, 64, 64, 32, 32, color);
        // edges + center
        if (midW > 0) {
            slice(ctx, t, x0 + c, y0, midW, c, 32, 0, 32, 32, color);
            slice(ctx, t, x0 + c, y1 - c, midW, c, 32, 64, 32, 32, color);
        }
        if (midH > 0) {
            slice(ctx, t, x0, y0 + c, c, midH, 0, 32, 32, 32, color);
            slice(ctx, t, x1 - c, y0 + c, c, midH, 64, 32, 32, 32, color);
        }
        if (midW > 0 && midH > 0) slice(ctx, t, x0 + c, y0 + c, midW, midH, 32, 32, 32, 32, color);
    }

    private static void slice(DrawContext ctx, Identifier t, float x, float y, float w, float h, int u, int v, int rw, int rh, int color) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(w / rw, h / rh);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, t, 0, 0, u, v, rw, rh, rw, rh, 96, 96, color);
        m.popMatrix();
    }

    public static void vGradient(DrawContext ctx, int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return;
        ctx.fillGradient(x1, y1, x2, y2, top, bottom);
    }

    /** Left -> right gradient (vanilla only has top -> bottom, so we rotate it). */
    public static void hGradient(DrawContext ctx, int x1, int y1, int x2, int y2, int left, int right) {
        hGradientF(ctx, x1, y1, x2, y2, left, right);
    }

    public static void hGradientF(DrawContext ctx, float x1, float y1, float x2, float y2, int left, int right) {
        float w = x2 - x1, h = y2 - y1;
        if (w <= 0 || h <= 0) return;
        float s = sf();
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x1, y1);
        m.scale(1 / s, 1 / s);
        m.rotate((float) (-Math.PI / 2));
        ctx.fillGradient(-Math.round(h * s), 0, 0, Math.round(w * s), left, right);
        m.popMatrix();
    }

    /** Smooth line with thickness (GUI units). */
    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x1, y1);
        m.rotate((float) Math.atan2(dy, dx));
        rectF(ctx, 0, -thickness / 2, len, thickness / 2, color);
        m.popMatrix();
    }

    // ------------------------------------------------------------------ text

    private static ShatterFont f(boolean bold) { return bold ? Fonts.BOLD : Fonts.BODY; }

    /** Text, top of capitals at y (same position as the vanilla font). Supports "§l" for bold. */
    public static int text(DrawContext ctx, String s, int x, int y, int color) {
        return Math.round(textF(ctx, s, x, y, color));
    }

    public static float textF(DrawContext ctx, String s, float x, float y, int color) {
        if (color >>> 24 == 0) color |= 0xFF000000;
        boolean bold = s.startsWith("§l");
        if (bold) s = s.substring(2);
        if (smooth()) return f(bold).draw(ctx, s, x, y + 0.5f, color);
        Text t = bold ? Text.literal(s).formatted(Formatting.BOLD) : Text.literal(s);
        ctx.drawText(font(), t, Math.round(x), Math.round(y), color, false);
        return font().getWidth(t);
    }

    public static int textShadow(DrawContext ctx, String s, int x, int y, int color) {
        if (smooth()) {
            boolean bold = s.startsWith("§l");
            if (bold) s = s.substring(2);
            return Math.round(f(bold).drawShadow(ctx, s, x, y + 0.5f, color));
        }
        ctx.drawText(font(), s, x, y, color, true);
        return font().getWidth(s);
    }

    public static int width(String s) {
        boolean bold = s.startsWith("§l");
        if (bold) return boldWidth(s.substring(2));
        return smooth() ? Math.round(Fonts.BODY.width(s)) : font().getWidth(s);
    }

    public static int boldWidth(String s) {
        return smooth() ? Math.round(Fonts.BOLD.width(s)) : font().getWidth(Text.literal(s).formatted(Formatting.BOLD));
    }

    /** Text with a left-to-right gradient. spacing adds extra space between letters. */
    public static int gradientText(DrawContext ctx, String s, int x, int y, boolean bold, boolean shadow, int spacing, int c1, int c2) {
        return Math.round(gradientText(ctx, smooth() ? f(bold) : null, s, x, y, bold, shadow, spacing, c1, c2));
    }

    /** Gradient text with any font (null = vanilla). */
    public static float gradientText(DrawContext ctx, ShatterFont font, String s, float x, float y, boolean bold, boolean shadow, float spacing, int c1, int c2) {
        float cx = x;
        int len = s.length();
        for (int i = 0; i < len; i++) {
            String ch = String.valueOf(s.charAt(i));
            int color = lerpColor(c1, c2, len <= 1 ? 0 : (float) i / (len - 1));
            float w;
            if (font != null) {
                w = shadow ? font.drawShadow(ctx, ch, cx, y + 0.5f, color) : font.draw(ctx, ch, cx, y + 0.5f, color);
            } else {
                Text t = bold ? Text.literal(ch).formatted(Formatting.BOLD) : Text.literal(ch);
                ctx.drawText(font(), t, Math.round(cx), Math.round(y), color, shadow);
                w = font().getWidth(t);
            }
            cx += w + spacing;
        }
        return cx - x - (len > 0 ? spacing : 0);
    }

    public static float gradientWidth(ShatterFont font, String s, float spacing) {
        return font.width(s) + spacing * Math.max(0, s.length() - 1);
    }

    public static void scaledText(DrawContext ctx, Text text, float x, float y, float scale, int color, boolean shadow) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        ctx.drawText(font(), text, 0, 0, color, shadow);
        m.popMatrix();
    }

    public static void texture(DrawContext ctx, Identifier id, int x, int y, int w, int h, int texW, int texH, int color) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, texW, texH, texW, texH, color);
    }

    /** Texture drawn at float position/size (smooth movement). */
    public static void textureF(DrawContext ctx, Identifier id, float x, float y, float w, float h, int texW, int texH, int color) {
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(w / texW, h / texH);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, texW, texH, texW, texH, texW, texH, color);
        m.popMatrix();
    }

    // ------------------------------------------------------------------ helpers

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static boolean hovered(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** Old per-frame smoothing (kept for compatibility). Prefer {@link Anim#smooth}. */
    public static float approach(float current, float target, float speed) {
        float d = target - current;
        if (Math.abs(d) < 0.001f) return target;
        return current + d * Math.min(1f, speed);
    }
}
