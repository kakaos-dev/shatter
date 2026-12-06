package dev.shatter.render.font;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import dev.shatter.Shatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTTPackContext;
import org.lwjgl.stb.STBTTPackedchar;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.stb.STBTruetype.*;

/**
 * Smooth TrueType text (no more pixel font). Glyphs are baked with stb_truetype at the
 * real screen resolution (GUI scale), so text is sharp at every scale.
 */
public final class ShatterFont {
    private static int counter;

    private final String resource;
    private final float size;          // em size in GUI units
    private final boolean asciiOnly;
    private ByteBuffer ttf;
    private STBTTFontinfo info;

    private int bakedScale = -1;
    private Identifier tex;
    private int atlasW, atlasH;
    private STBTTPackedchar.Buffer ascii, latin;
    private float capHeight;           // GUI units
    private float lineHeight;          // GUI units
    private boolean broken;

    public ShatterFont(String resource, float size, boolean asciiOnly) {
        this.resource = resource;
        this.size = size;
        this.asciiOnly = asciiOnly;
    }

    // ------------------------------------------------------------------ baking

    private boolean ensure() {
        if (broken) return false;
        int sf = Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor());
        if (sf == bakedScale && tex != null) return true;
        try {
            bake(sf);
            return true;
        } catch (Throwable t) {
            broken = true;
            Shatter.LOGGER.error("[SHATTER] Font " + resource + " failed, falling back to the Minecraft font", t);
            return false;
        }
    }

    private void bake(int sf) throws Exception {
        if (ttf == null) {
            try (InputStream in = ShatterFont.class.getResourceAsStream("/assets/shatter/fonts/" + resource)) {
                if (in == null) throw new IllegalStateException("missing font " + resource);
                byte[] bytes = in.readAllBytes();
                ttf = MemoryUtil.memAlloc(bytes.length);
                ttf.put(bytes).flip();
            }
            info = STBTTFontinfo.malloc();
            if (!stbtt_InitFont(info, ttf)) throw new IllegalStateException("bad font " + resource);
        }
        float px = size * sf;
        float scale = stbtt_ScaleForPixelHeight(info, px);
        try (MemoryStack st = MemoryStack.stackPush()) {
            IntBuffer a = st.mallocInt(1), d = st.mallocInt(1), g = st.mallocInt(1);
            stbtt_GetFontVMetrics(info, a, d, g);
            lineHeight = (a.get(0) - d.get(0)) * scale / sf;
            IntBuffer x0 = st.mallocInt(1), y0 = st.mallocInt(1), x1 = st.mallocInt(1), y1 = st.mallocInt(1);
            stbtt_GetCodepointBox(info, 'H', x0, y0, x1, y1);
            capHeight = y1.get(0) * scale / sf;
        }
        if (ascii != null) ascii.free();
        if (latin != null) latin.free();
        ascii = STBTTPackedchar.malloc(95);
        latin = asciiOnly ? null : STBTTPackedchar.malloc(384 - 160);

        int w = 256;
        ByteBuffer bitmap = null;
        while (true) {
            if (bitmap != null) MemoryUtil.memFree(bitmap);
            bitmap = MemoryUtil.memCalloc(w * w);
            boolean ok;
            try (STBTTPackContext pc = STBTTPackContext.malloc()) {
                stbtt_PackBegin(pc, bitmap, w, w, 0, 2, MemoryUtil.NULL);
                stbtt_PackSetOversampling(pc, 2, 1);
                ok = stbtt_PackFontRange(pc, ttf, 0, px, 32, ascii);
                if (ok && latin != null) ok = stbtt_PackFontRange(pc, ttf, 0, px, 160, latin);
                stbtt_PackEnd(pc);
            }
            if (ok) break;
            if (w >= 4096) throw new IllegalStateException("font atlas too big");
            w *= 2;
        }
        atlasW = atlasH = w;
        NativeImage img = new NativeImage(w, w, true);
        for (int y = 0; y < w; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = bitmap.get(y * w + x) & 0xFF;
                img.setColorArgb(x, y, (alpha << 24) | 0xFFFFFF);
            }
        }
        MemoryUtil.memFree(bitmap);
        Identifier id = Identifier.of(Shatter.MOD_ID, "font/" + resource.replace(".ttf", "") + "_" + (int) (size * 10) + "_" + (counter++));
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture(id.toString(), img));
        if (tex != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(tex);
        tex = id;
        bakedScale = sf;
    }

    static final class SmoothTexture extends NativeImageBackedTexture {
        SmoothTexture(String name, NativeImage image) {
            super(() -> name, image);
            this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        }
    }

    private STBTTPackedchar glyph(int c) {
        if (c >= 32 && c < 127) return ascii.get(c - 32);
        if (latin != null && c >= 160 && c < 384) return latin.get(c - 160);
        return null;
    }

    // ------------------------------------------------------------------ metrics

    public boolean available() { return ensure(); }

    public float capHeight() { return ensure() ? capHeight : 7; }

    public float lineHeight() { return ensure() ? lineHeight : 9; }

    public float width(String s) {
        if (!ensure()) return MinecraftClient.getInstance().textRenderer.getWidth(s);
        float w = 0;
        float sf = bakedScale;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '§' && i + 1 < s.length()) { i++; continue; }
            STBTTPackedchar g = glyph(ch);
            if (g == null) w += MinecraftClient.getInstance().textRenderer.getWidth(String.valueOf(ch));
            else w += g.xadvance() / sf;
        }
        return w;
    }

    // ------------------------------------------------------------------ drawing

    /** Draws text with its cap-height top at y. Returns the width. */
    public float draw(DrawContext ctx, String s, float x, float y, int color) {
        if (color >>> 24 == 0) color |= 0xFF000000;
        if (!ensure()) {
            ctx.drawText(MinecraftClient.getInstance().textRenderer, s, (int) x, (int) y, color, false);
            return MinecraftClient.getInstance().textRenderer.getWidth(s);
        }
        float sf = bakedScale;
        float baseline = y + capHeight;
        float pen = x;
        Matrix3x2fStack m = ctx.getMatrices();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '§' && i + 1 < s.length()) { i++; continue; } // ignore legacy codes
            STBTTPackedchar g = glyph(ch);
            if (g == null) {
                // not in this font -> Minecraft font for that one character
                String one = String.valueOf(ch);
                ctx.drawText(MinecraftClient.getInstance().textRenderer, one, Math.round(pen), Math.round(baseline - 7), color, false);
                pen += MinecraftClient.getInstance().textRenderer.getWidth(one);
                continue;
            }
            int aw = g.x1() - g.x0(), ah = g.y1() - g.y0();
            if (aw > 0 && ah > 0 && ch != ' ') {
                float qx = pen + g.xoff() / sf, qy = baseline + g.yoff() / sf;
                float qw = (g.xoff2() - g.xoff()) / sf, qh = (g.yoff2() - g.yoff()) / sf;
                m.pushMatrix();
                m.translate(qx, qy);
                m.scale(qw / aw, qh / ah);
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, 0, 0, g.x0(), g.y0(), aw, ah, aw, ah, atlasW, atlasH, color);
                m.popMatrix();
            }
            pen += g.xadvance() / sf;
        }
        return pen - x;
    }

    public float drawShadow(DrawContext ctx, String s, float x, float y, int color) {
        int a = (color >>> 24) == 0 ? 255 : color >>> 24;
        draw(ctx, s, x + 0.6f, y + 0.6f, ((a * 2 / 5) << 24));
        return draw(ctx, s, x, y, color);
    }

    /** Soft colored halo behind the text (the "mystic glow"). */
    public void drawGlow(DrawContext ctx, String s, float x, float y, int glowColor, float radius) {
        int a = Math.max(1, (glowColor >>> 24) / 10);
        int c = (glowColor & 0xFFFFFF) | (a << 24);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4;
            draw(ctx, s, x + (float) Math.cos(ang) * radius, y + (float) Math.sin(ang) * radius, c);
        }
    }
}
