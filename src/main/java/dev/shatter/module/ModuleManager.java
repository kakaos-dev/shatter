package dev.shatter.module;

import dev.shatter.Shatter;
import dev.shatter.modules.client.ClickGuiModule;
import dev.shatter.modules.client.HudModule;
import dev.shatter.modules.client.InterfaceModule;
import dev.shatter.modules.combat.AutoCrystal;
import dev.shatter.modules.combat.AutoTotem;
import dev.shatter.modules.movement.Sprint;
import dev.shatter.modules.render.FullBright;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

public class ModuleManager {
    /** True only in the Premium jar (the Premium code is not in the public source at all). */
    public static final boolean PAID = premium();

    private static boolean premium() {
        try { Class.forName("dev.shatter.premium.Premium", false, ModuleManager.class.getClassLoader()); return true; }
        catch (ClassNotFoundException e) { return false; }
    }

    private final List<Module> modules = new ArrayList<>();
    private final Map<Class<? extends Module>, Module> byClass = new HashMap<>();
    /** Modules that crashed - we log once and disable them instead of spamming the log every tick. */
    private final Set<Module> crashed = Collections.newSetFromMap(new IdentityHashMap<>());

    public void init() {
        // Combat
        add(new AutoTotem());
        add(new AutoCrystal());
        add(new dev.shatter.modules.combat.KillAura());
        add(new dev.shatter.modules.combat.Surround());
        add(new dev.shatter.modules.combat.Offhand());
        add(new dev.shatter.modules.combat.Criticals());
        add(new dev.shatter.modules.combat.AutoAnchor());
        add(new dev.shatter.modules.combat.CrystalMacro());
        add(new dev.shatter.modules.combat.AnchorMacro());
        add(new dev.shatter.modules.combat.AutoTrap());
        // Mace
        add(new dev.shatter.modules.mace.AutoMace());
        add(new dev.shatter.modules.mace.DensityAware());
        add(new dev.shatter.modules.mace.ElytraSwap());
        add(new dev.shatter.modules.mace.SpearSwap());
        add(new dev.shatter.modules.mace.WindCharge());
        add(new dev.shatter.modules.mace.AutoLaunch());
        add(new dev.shatter.modules.mace.PearlGappler());
        add(new dev.shatter.modules.mace.PearlCatch());
        // Movement
        add(new Sprint());
        add(new dev.shatter.modules.movement.ElytraFly());
        add(new dev.shatter.modules.movement.Flight());
        add(new dev.shatter.modules.movement.NoFall());
        add(new dev.shatter.modules.movement.Step());
        add(new dev.shatter.modules.movement.Velocity());
        add(new dev.shatter.modules.movement.NoSlow());
        add(new dev.shatter.modules.movement.Speed());
        // Player
        add(new dev.shatter.modules.player.AutoArmor());
        add(new dev.shatter.modules.player.AutoEat());
        add(new dev.shatter.modules.player.AutoRespawn());
        // Render
        add(new FullBright());
        add(new dev.shatter.modules.render.ESP());
        add(new dev.shatter.modules.render.Nametags());
        add(new dev.shatter.modules.render.NoRender());
        add(new dev.shatter.modules.render.Tracers());
        add(new dev.shatter.modules.render.StorageESP());
        add(new dev.shatter.modules.render.BlockESP());
        add(new dev.shatter.modules.render.Freecam());
        add(new dev.shatter.modules.render.Freelook());
        add(new dev.shatter.modules.render.Trails());
        add(new dev.shatter.modules.render.HitEffects());
        add(new dev.shatter.modules.render.Crosshair());
        add(new dev.shatter.modules.render.JumpCircles());
        add(new dev.shatter.modules.world.Ambience());
        add(new dev.shatter.modules.movement.TridentBoost());
        add(new dev.shatter.modules.movement.EntitySpeed());
        add(new dev.shatter.modules.movement.BoatFly());
        add(new dev.shatter.modules.player.AutoTool());
        add(new dev.shatter.modules.player.AutoReplenish());
        add(new dev.shatter.modules.render.Zoom());
        if (PAID) { // Premium modules only exist in the Premium jar
            try { Class.forName("dev.shatter.premium.Premium").getMethod("register", java.util.function.Consumer.class).invoke(null, (java.util.function.Consumer<Module>) this::add); }
            catch (Exception e) { Shatter.LOGGER.error("Premium failed to load", e); }
        }
        // Misc
        add(new dev.shatter.modules.misc.ChatMacros());
        add(new dev.shatter.modules.misc.Macros());
        add(new dev.shatter.modules.misc.Notifier());
        add(new dev.shatter.modules.misc.AntiAFK());
        add(new dev.shatter.modules.misc.AutoReconnect());
        add(new dev.shatter.modules.misc.NameProtect());
        // Client
        add(new HudModule());
        add(new ClickGuiModule());
        add(new dev.shatter.modules.client.HudEditorModule());
        add(new InterfaceModule());
        modules.sort(Comparator.comparing(m -> m.name.toLowerCase(Locale.ROOT)));
    }

    private void add(Module m) {
        modules.add(m);
        byClass.put(m.getClass(), m);
    }

    public List<Module> getModules() { return Collections.unmodifiableList(modules); }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> clazz) { return (T) byClass.get(clazz); }

    public Module get(String name) {
        for (Module m : modules) if (m.name.equalsIgnoreCase(name)) return m;
        return null;
    }

    public List<Module> getByCategory(Category c) {
        List<Module> list = new ArrayList<>();
        for (Module m : modules) if (m.category == c) list.add(m);
        return list;
    }

    public int enabledCount() {
        int n = 0;
        for (Module m : modules) if (m.isEnabled() && m.isToggleable()) n++;
        return n;
    }

    public void onTick() {
        dev.shatter.util.CombatTracker.tick();
        for (Module m : modules) {
            if (!m.isEnabled()) continue;
            try {
                m.onTick();
            } catch (Throwable t) {
                handleCrash(m, t);
            }
        }
    }

    public void onRender2D(DrawContext context, float tickDelta) { onRender2D(context, tickDelta, false); }

    public void onRender2D(DrawContext context, float tickDelta, boolean worldLayer) {
        for (Module m : modules) {
            if (!m.isEnabled() || m.isWorldOverlay() != worldLayer) continue;
            try {
                m.onRender2D(context, tickDelta);
            } catch (Throwable t) {
                handleCrash(m, t);
            }
        }
    }

    /** Called when a key is pressed while no screen is open. */
    public void onKey(int key) {
        if (key < 0) return;
        // safety net: Right Shift always opens the GUI if ClickGUI has no key, so you can never lock yourself out
        ClickGuiModule gui = get(ClickGuiModule.class);
        if (gui != null && gui.getBind() == -1 && key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) { gui.toggle(); return; }
        for (Module m : modules) {
            if (m.getBind() == key) m.toggle();
        }
        for (Module m : modules) {
            if (!m.isEnabled() && !m.alwaysListenKeys()) continue;
            try {
                m.onKeyPressed(key);
            } catch (Throwable t) {
                handleCrash(m, t);
            }
        }
    }

    /** Called before / after every attack the player makes. */
    public void onAttack(net.minecraft.entity.Entity target, boolean post) {
        if (!post) dev.shatter.util.CombatTracker.onAttack(target);
        for (Module m : modules) {
            if (!m.isEnabled()) continue;
            try {
                if (post) m.onAttackPost(target); else m.onAttack(target);
            } catch (Throwable t) {
                handleCrash(m, t);
            }
        }
    }

    private void handleCrash(Module m, Throwable t) {
        if (crashed.add(m)) Shatter.LOGGER.error("[SHATTER] Module " + m.name + " crashed and was disabled", t);
        m.setEnabled(false);
        Shatter.notify(m.name + " hit an error and was turned off");
    }
}
