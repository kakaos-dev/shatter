package dev.shatter;

import dev.shatter.config.ConfigManager;
import dev.shatter.gui.menu.ShatterMenuScreen;
import dev.shatter.module.ModuleManager;
import dev.shatter.render.Notifications;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Shatter implements ClientModInitializer {
    public static final String NAME = "SHATTER";
    public static final String AUTHOR = "Kakaos";
    public static final String MOD_ID = "shatter";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);
    public static String VERSION = "0.1.0";

    private static ModuleManager modules;
    private static ConfigManager config;

    @Override
    public void onInitializeClient() {
        VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(VERSION);
        modules = new ModuleManager();
        modules.init();
        config = new ConfigManager(FabricLoader.getInstance().getGameDir());
        config.init();
        LOGGER.info("[SHATTER] v{} by " + AUTHOR + " loaded - {} modules. Open the menu with Right Shift.", VERSION, modules.getModules().size());
    }

    public static MinecraftClient mc() { return MinecraftClient.getInstance(); }
    public static ModuleManager modules() { return modules; }
    public static ConfigManager config() { return config; }

    public static void notify(String text) { Notifications.push(text); }

    // ---- called from mixins ----

    private static Screen pendingScreen;

    /** Opens a screen at the start of the next tick (so the key that opened it doesn't also close it). */
    public static void openLater(Screen screen) { pendingScreen = screen; }

    public static void onTick() {
        if (pendingScreen != null) {
            Screen s = pendingScreen;
            pendingScreen = null;
            if (mc().currentScreen == null) mc().setScreen(s);
        }
        if (modules == null) return;
        modules.onTick();
        config.tick();
    }

    public static void onRender2D(DrawContext context, float tickDelta) {
        if (modules == null) return;
        modules.onRender2D(context, tickDelta);
        Notifications.render(context);
    }

    /** World overlays (ESP, trails...) drawn before the vanilla HUD so the HUD stays on top. */
    public static void onRenderWorldLayer(DrawContext context, float tickDelta) {
        if (modules != null) modules.onRender2D(context, tickDelta, true);
    }

    public static void onKey(int key) {
        if (modules != null) modules.onKey(key);
    }

    public static void onStop() {
        if (config != null) config.saveAll();
    }

    /** Swaps the vanilla title screen for the SHATTER main menu (if enabled). */
    public static Screen replaceScreen(Screen screen, boolean worldIsNull) {
        if (config == null || !config.isCustomMainMenu()) return screen;
        if (screen != null && screen.getClass() == TitleScreen.class) return new ShatterMenuScreen();
        if (screen == null && worldIsNull) return new ShatterMenuScreen();
        return screen;
    }
}
