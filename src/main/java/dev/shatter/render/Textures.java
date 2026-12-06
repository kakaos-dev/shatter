package dev.shatter.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import dev.shatter.Shatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads SHATTER's PNGs straight from the jar. (Fabric API normally adds mod assets to the
 * resource manager; we don't depend on Fabric API, so we register the textures ourselves.)
 */
public final class Textures {
    public static final Tex HERO = new Tex("hero", 1024, 1024);
    public static final Tex LOGO_OUTLINE = new Tex("logo_outline", 64, 64);
    public static final Tex GEM = new Tex("gem", 48, 48);
    public static final Tex ICON = new Tex("icon", 256, 256);
    public static final Tex CIRCLE = new Tex("circle", 128, 128);
    public static final Tex RING = new Tex("ring", 128, 128);
    public static final Tex GLOW = new Tex("glow", 128, 128);
    public static final Tex SHADOW = new Tex("shadow", 96, 96);

    private static final Map<String, Boolean> loaded = new HashMap<>();

    private Textures() {}

    public record Tex(String name, int width, int height) {
        public Identifier id() {
            ensure(this);
            return Identifier.of(Shatter.MOD_ID, "textures/gui/" + name);
        }
    }

    private static void ensure(Tex tex) {
        if (loaded.containsKey(tex.name)) return;
        loaded.put(tex.name, Boolean.TRUE);
        String path = "/assets/shatter/textures/" + tex.name + ".png";
        try (InputStream in = Textures.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing " + path);
            NativeImage img = NativeImage.read(in);
            Identifier id = Identifier.of(Shatter.MOD_ID, "textures/gui/" + tex.name);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture(id.toString(), img));
        } catch (Exception e) {
            Shatter.LOGGER.error("[SHATTER] Could not load texture " + path, e);
        }
    }

    /** Texture with linear filtering so scaled logos stay smooth. */
    static final class SmoothTexture extends NativeImageBackedTexture {
        SmoothTexture(String name, NativeImage image) {
            super(() -> name, image);
            this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        }
    }
}
