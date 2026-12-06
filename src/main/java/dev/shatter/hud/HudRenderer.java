package dev.shatter.hud;

import com.google.gson.JsonObject;
import dev.shatter.Shatter;
import dev.shatter.module.Module;
import dev.shatter.modules.client.HudModule;
import dev.shatter.modules.combat.AutoCrystal;
import dev.shatter.modules.combat.AutoTotem;
import dev.shatter.modules.combat.KillAura;
import dev.shatter.render.Anim;
import dev.shatter.render.Render2D;
import dev.shatter.render.Textures;
import dev.shatter.render.Theme;
import dev.shatter.render.font.Fonts;
import dev.shatter.util.CombatTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.*;

/** The SHATTER HUD: a list of movable elements (see the HUD editor). */
public class HudRenderer {
    private final HudModule hud;
    public final List<HudElement> elements = new ArrayList<>();

    private final Map<Module, Float> listAnim = new IdentityHashMap<>();
    private final Map<Module, Float> listY = new IdentityHashMap<>();
    private double lastX, lastZ, bps;
    private long lastSpeedTime;
    private LivingEntity lastTarget;
    private long lastTargetTime;
    private float hpAnim = -1;

    public HudRenderer(HudModule hud) {
        this.hud = hud;
        elements.add(new Watermark());
        elements.add(new KeystrokesEl());
        elements.add(new TargetHud());
        elements.add(new ArrayListEl());
        elements.add(new Session());
        elements.add(new Coords());
        elements.add(new Potions());
        elements.add(new Totems());
    }

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    public float scale() { return hud.scale.getFloat(); }
    public float sw() { return mc().getWindow().getScaledWidth() / scale(); }
    public float sh() { return mc().getWindow().getScaledHeight() / scale(); }

    // ------------------------------------------------------------------ layout save/load

    public void load(JsonObject o) {
        if (o == null) return;
        for (HudElement e : elements) if (o.has(e.id) && o.get(e.id).isJsonObject()) e.load(o.getAsJsonObject(e.id));
    }

    public JsonObject save() {
        JsonObject o = new JsonObject();
        for (HudElement e : elements) o.add(e.id, e.save());
        return o;
    }

    // ------------------------------------------------------------------ render

    public void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = mc();
        if (mc.player == null || mc.world == null) return;
        if (mc.getDebugHud().shouldShowDebugHud()) return;
        if (mc.currentScreen instanceof HudEditorScreenMarker) return; // the editor draws them itself
        updateSpeed();
        boolean guiOpen = mc.currentScreen instanceof dev.shatter.gui.clickgui.ClickGuiScreen;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.scale(scale(), scale());
        for (HudElement e : elements) {
            if (!e.enabled.get() || !e.hasContent()) continue;
            if (guiOpen && (e instanceof Watermark || e instanceof ArrayListEl || e instanceof Session || e instanceof KeystrokesEl)) continue;
            draw(ctx, e, false);
        }
        m.popMatrix();
    }

    /** Positions and draws one element (also used by the editor). */
    public void draw(DrawContext ctx, HudElement e, boolean preview) {
        e.computePos(sw(), sh());
        float[] size = e.render(ctx, e.x, e.y, preview);
        e.w = Math.max(8, size[0]);
        e.h = Math.max(8, size[1]);
    }

    // ------------------------------------------------------------------ shared look

    static void box(DrawContext ctx, float x, float y, float w, float h) {
        Render2D.softShadow(ctx, x, y + 1, w, h, 7, 0x60000000);
        Render2D.softShadow(ctx, x, y, w, h, 6, Theme.withAlpha(Theme.accent1(), 0x22));
        Render2D.roundRect(ctx, x, y, w, h, 6, 0xC80D0C17);
        Render2D.roundOutline(ctx, x, y, w, h, 6, Theme.withAlpha(Render2D.lerpColor(0xFFFFFFFF, Theme.accent1(), 0.6f), 0x40));
    }

    private float text(DrawContext ctx, String s, float x, float y, int color) {
        if (Render2D.smooth()) return hud.shadow.get() ? Fonts.BODY.drawShadow(ctx, s, x, y + 0.5f, color) : Fonts.BODY.draw(ctx, s, x, y + 0.5f, color);
        ctx.drawText(Render2D.font(), s, Math.round(x), Math.round(y), color, hud.shadow.get());
        return Render2D.font().getWidth(s);
    }

    private float bold(DrawContext ctx, String s, float x, float y, int color) {
        if (Render2D.smooth()) return hud.shadow.get() ? Fonts.BOLD.drawShadow(ctx, s, x, y + 0.5f, color) : Fonts.BOLD.draw(ctx, s, x, y + 0.5f, color);
        return Render2D.text(ctx, "§l" + s, Math.round(x), Math.round(y), color);
    }

    private static float tw(String s) { return Render2D.width(s); }
    private static float bw(String s) { return Render2D.boldWidth(s); }

    private static int ping(PlayerEntity p) {
        if (mc().getNetworkHandler() == null) return 0;
        PlayerListEntry e = mc().getNetworkHandler().getPlayerListEntry(p.getUuid());
        return e == null ? 0 : e.getLatency();
    }

    private void updateSpeed() {
        PlayerEntity p = mc().player;
        long now = System.currentTimeMillis();
        if (now - lastSpeedTime >= 250) {
            double dt = (now - lastSpeedTime) / 1000.0;
            if (lastSpeedTime != 0 && dt < 2) {
                double dx = p.getX() - lastX, dz = p.getZ() - lastZ;
                bps = Math.sqrt(dx * dx + dz * dz) / dt;
            }
            lastX = p.getX();
            lastZ = p.getZ();
            lastSpeedTime = now;
        }
    }

    /** Marker so the HUD does not draw twice while the editor is open. */
    public interface HudEditorScreenMarker {}

    // ================================================================== elements

    class Watermark extends HudElement {
        Watermark() { super("watermark", "Watermark", hud.watermark, 0, 0, 4, 4); }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            MinecraftClient mc = mc();
            String fps = String.valueOf(mc.getCurrentFps());
            String ping = ping(mc.player) + "ms";
            String server = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Singleplayer";
            if (server.length() > 22) server = server.substring(0, 22) + "...";
            boolean smooth = Render2D.smooth();
            float titleW = smooth ? Render2D.gradientWidth(Fonts.BRAND, "SHATTER", 2.2f) : Render2D.boldWidth("SHATTER") + 12;
            boolean showFps = hud.watermarkFps.get();
            float infoW = showFps ? Math.max(tw(fps + " fps · " + ping), tw(server)) : tw(server);
            float w = 8 + 13 + 5 + titleW + 8 + 1 + 7 + infoW + 8, h = 25;
            box(ctx, x, y, w, h);
            Render2D.glow(ctx, x + 13.5f, y + h / 2, 10, Theme.withAlpha(Theme.accent2(), 0x45));
            Render2D.textureF(ctx, Textures.LOGO_OUTLINE.id(), x + 7, y + 6, 13, 13, 64, 64, 0xFFFFFFFF);
            float tx = x + 25;
            if (smooth) {
                Render2D.gradientText(ctx, Fonts.BRAND, "SHATTER", tx, y + 8f, true, false, 2.2f, Render2D.lerpColor(Theme.accent1(), 0xFFFFFFFF, 0.2f), Theme.accent2());
            } else {
                Render2D.gradientText(ctx, "SHATTER", Math.round(tx), Math.round(y + 8), true, hud.shadow.get(), 2, Theme.accent1(), Theme.accent2());
            }
            float dx = tx + titleW + 7;
            Render2D.rectF(ctx, dx, y + 5, dx + 0.5f, y + h - 5, 0x40FFFFFF);
            float ix = dx + 7;
            if (showFps) {
                float fx = ix + text(ctx, fps, ix, y + 4.5f, 0xFF8CE07A);
                text(ctx, " fps · " + ping, fx, y + 4.5f, Theme.TEXT_DIM);
                text(ctx, server, ix, y + 14.5f, Theme.TEXT_DIM);
            } else {
                text(ctx, server, ix, y + 9.5f, Theme.TEXT_DIM);
            }
            return new float[]{w, h};
        }
    }

    class KeystrokesEl extends HudElement {
        KeystrokesEl() { super("keystrokes", "Keystrokes", hud.keystrokes, 0, 0, 4, 33); }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            int h = Keystrokes.render(ctx, Math.round(x), Math.round(y));
            return new float[]{Keystrokes.WIDTH, h};
        }
    }

    class TargetHud extends HudElement {
        TargetHud() { super("target", "Target HUD", hud.targetHud, 0, 0.5f, 4, -10); }

        private LivingEntity target() {
            AutoCrystal ac = Shatter.modules().get(AutoCrystal.class);
            LivingEntity t = ac != null && ac.isEnabled() ? ac.getTarget() : null;
            if (t == null) {
                var aa = Shatter.modules().get(dev.shatter.modules.combat.AutoAnchor.class);
                if (aa != null && aa.isEnabled()) t = aa.getTarget();
            }
            if (t == null) {
                KillAura ka = Shatter.modules().get(KillAura.class);
                if (ka != null && ka.isEnabled()) t = ka.getTarget();
            }
            if (t != null) { lastTarget = t; lastTargetTime = System.currentTimeMillis(); }
            else if (lastTarget != null && lastTarget.isAlive() && System.currentTimeMillis() - lastTargetTime < 1500) t = lastTarget;
            return t;
        }

        @Override public boolean hasContent() { return target() != null; }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            LivingEntity t = target();
            if (t == null && preview) t = mc().player;
            if (t == null) return new float[]{w, h};
            float w = 136, h = 52;
            box(ctx, x, y, w, h);
            Render2D.roundRect(ctx, x + 6, y + 6, 22, 22, 5, 0xFF0E0D16);
            Render2D.glow(ctx, x + 17, y + 17, 16, Theme.withAlpha(Theme.accent1(), 0x40));
            if (t instanceof AbstractClientPlayerEntity ap) {
                PlayerSkinDrawer.draw(ctx, ap.getSkin(), Math.round(x) + 7, Math.round(y) + 7, 20);
            } else {
                String l = t.getName().getString().substring(0, 1).toUpperCase(Locale.ROOT);
                bold(ctx, l, x + 17 - tw(l) / 2, y + 13, Theme.accent(0.5f));
            }
            bold(ctx, dev.shatter.modules.misc.NameProtect.protect(t.getName().getString()), x + 33, y + 7, Theme.TEXT);
            String sub = preview && t == mc().player ? "preview" : t instanceof PlayerEntity tp
                    ? String.format(Locale.ROOT, "%.1fm · %dms", t.distanceTo(mc().player), ping(tp))
                    : String.format(Locale.ROOT, "%.1fm", t.distanceTo(mc().player));
            text(ctx, sub, x + 33, y + 18, Theme.TEXT_DIM);
            float hp = t.getHealth() + t.getAbsorptionAmount();
            float max = t.getMaxHealth() + t.getAbsorptionAmount();
            float frac = Math.max(0, Math.min(1, hp / Math.max(1, max)));
            hpAnim = hpAnim < 0 ? frac : Anim.smooth(hpAnim, frac, 8f);
            float bx = x + 6, by = y + 33, bwd = w - 12;
            Render2D.roundRect(ctx, bx, by, bwd, 4, 2, 0xFF262337);
            float fill = bwd * hpAnim;
            if (fill > 2) {
                Render2D.glow(ctx, bx + fill, by + 2, 6, 0x60FF7A6D);
                Render2D.gradientRoundRect(ctx, bx, by, fill, 4, 2, 0xFFFF4D6D, 0xFFFF9E57);
            }
            text(ctx, String.format(Locale.ROOT, "❤ %.1f", hp), bx, by + 8, 0xFFFF7A8A);
            text(ctx, "⛨ " + t.getArmor(), bx + 46, by + 8, Theme.TEXT_DIM);
            int pops = CombatTracker.getPops(t);
            if (pops > 0) {
                String ps = "-" + pops + " pops";
                text(ctx, ps, x + w - 6 - tw(ps), by + 8, Theme.accent(0.6f));
            }
            float ix = x + w - 5;
            EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
            var m = ctx.getMatrices();
            for (EquipmentSlot s : slots) {
                ItemStack st = t.getEquippedStack(s);
                if (st.isEmpty()) continue;
                ix -= 12;
                m.pushMatrix();
                m.translate(ix, y + 5);
                m.scale(0.7f, 0.7f);
                ctx.drawItem(st, 0, 0);
                m.popMatrix();
            }
            return new float[]{w, h};
        }
    }

    class ArrayListEl extends HudElement {
        ArrayListEl() { super("arraylist", "Module List", hud.arrayList, 1, 0, -4, 4); }

        private float entryW(Module m) {
            float w = bw(m.name);
            String info = m.getInfo();
            if (info != null) w += 4 + tw(info);
            return w;
        }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            List<Module> mods = new ArrayList<>();
            for (Module m : Shatter.modules().getModules()) {
                boolean on = (m.isEnabled() || preview && mods.size() < 4 && m.showInArrayList()) && m.showInArrayList() && m.isToggleable();
                float a = Anim.smooth(listAnim.getOrDefault(m, 0f), on ? 1f : 0f, 12f);
                listAnim.put(m, a);
                if (a > 0.02f) mods.add(m);
            }
            mods.sort(Comparator.comparingDouble((Module m) -> -entryW(m)));
            if (bottomSide()) Collections.reverse(mods);
            float maxW = 0;
            for (Module m : mods) maxW = Math.max(maxW, entryW(m) + 12);
            boolean right = rightSide();
            float cy = 0;
            int i = 0;
            for (Module m : mods) {
                float a = listAnim.get(m);
                float ew = entryW(m) + 12, eh = 13;
                float targetY = cy;
                float yy = listY.containsKey(m) ? Anim.smooth(listY.get(m), targetY, 14f) : targetY;
                listY.put(m, yy);
                float slide = (1 - a) * (ew + 6);
                float ex = right ? x + maxW - ew + slide : x - slide;
                float ey = y + yy;
                int color = Theme.wave(i * 0.08f);
                Render2D.roundRect(ctx, ex, ey, ew, eh, 4, Theme.withAlpha(0x0D0C17, (int) (0xC8 * a)));
                float barX = right ? ex + ew - 2 : ex;
                Render2D.glow(ctx, barX + 1, ey + eh / 2, 7, Theme.withAlpha(color, (int) (0x70 * a)));
                Render2D.roundRect(ctx, barX, ey + 2, 2, eh - 4, 1, Theme.withAlpha(color, (int) (255 * a)));
                float tx = right ? ex + 5 : ex + 7;
                float nx = tx + bold(ctx, m.name, tx, ey + 3, Theme.withAlpha(0xFFFFFF, (int) (255 * a)));
                String info = m.getInfo();
                if (info != null) text(ctx, info, nx + 4, ey + 3, Theme.withAlpha(0x9A97B3, (int) (255 * a)));
                cy = targetY + (eh + 1.5f) * a;
                i++;
            }
            return new float[]{Math.max(maxW, 40), Math.max(cy, 12)};
        }
    }

    class Session extends HudElement {
        Session() { super("session", "Session", hud.session, 0.5f, 0, 0, 4); }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            long secs = CombatTracker.sessionMillis() / 1000;
            String time = secs >= 3600 ? (secs / 3600) + "h " + (secs % 3600 / 60) + "m" : (secs / 60) + "m";
            String[][] parts = {{"Kills ", String.valueOf(CombatTracker.kills())}, {"Deaths ", String.valueOf(CombatTracker.deaths())}, {"Session ", time}};
            float w = 0;
            for (String[] p : parts) w += tw(p[0]) + bw(p[1]);
            w += 17 * (parts.length - 1) + 22;
            float h = 17;
            Render2D.softShadow(ctx, x, y, w, h, 7, Theme.withAlpha(Theme.accent1(), 0x30));
            Render2D.roundRect(ctx, x, y, w, h, 8.5f, 0xC80D0C17);
            Render2D.roundOutline(ctx, x, y, w, h, 8.5f, Theme.withAlpha(Theme.accent1(), 0x50));
            float cx = x + 11;
            for (int i = 0; i < parts.length; i++) {
                cx += text(ctx, parts[i][0], cx, y + 5, 0xFFCFC9E6);
                cx += bold(ctx, parts[i][1], cx, y + 5, Theme.accent(0.3f));
                if (i < parts.length - 1) {
                    Render2D.rectF(ctx, cx + 8, y + 5, cx + 8.5f, y + 12, 0x40FFFFFF);
                    cx += 17;
                }
            }
            return new float[]{w, h};
        }
    }

    class Coords extends HudElement {
        Coords() { super("coords", "Coordinates", hud.coords, 0, 1, 4, -4); }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            PlayerEntity p = mc().player;
            boolean nether = p.getEntityWorld().getRegistryKey() == World.NETHER;
            boolean end = p.getEntityWorld().getRegistryKey() == World.END;
            List<String[]> lines = new ArrayList<>();
            lines.add(new String[]{"XYZ ", String.format(Locale.ROOT, "%.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ())});
            if (!end) lines.add(new String[]{nether ? "Overworld " : "Nether ", nether
                    ? String.format(Locale.ROOT, "%.0f / %.0f", p.getX() * 8, p.getZ() * 8)
                    : String.format(Locale.ROOT, "%.0f / %.0f", p.getX() / 8, p.getZ() / 8)});
            lines.add(new String[]{"Dir ", dirName(p.getYaw()) + " (" + axis(p.getHorizontalFacing()) + ")"});
            lines.add(new String[]{"BPS ", String.format(Locale.ROOT, "%.1f", bps)});
            float w = 0;
            for (String[] l : lines) w = Math.max(w, tw(l[0]) + tw(l[1]));
            w += 15;
            float h = lines.size() * 10.5f + 7;
            box(ctx, x, y, w, h);
            float ly = y + 5;
            for (String[] l : lines) {
                float lx = x + 7 + text(ctx, l[0], x + 7, ly, Theme.TEXT_DIM);
                text(ctx, l[1], lx, ly, 0xFFE4DCFF);
                ly += 10.5f;
            }
            return new float[]{w, h};
        }

        private String dirName(float yaw) {
            String[] n = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            return n[Math.floorMod(Math.round(yaw / 45f), 8)];
        }

        private String axis(Direction d) {
            return switch (d) { case NORTH -> "-Z"; case SOUTH -> "+Z"; case WEST -> "-X"; case EAST -> "+X"; default -> ""; };
        }
    }

    class Potions extends HudElement {
        Potions() { super("potions", "Potions", hud.potions, 1, 1, -4, -24); }

        @Override public boolean hasContent() { return !mc().player.getStatusEffects().isEmpty(); }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            List<StatusEffectInstance> effects = new ArrayList<>(mc().player.getStatusEffects());
            if (effects.isEmpty() && preview) {
                effects.add(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 252, 1));
                effects.add(new StatusEffectInstance(StatusEffects.SPEED, 20 * 168, 1));
                effects.add(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 390, 0));
            }
            effects.sort(Comparator.comparingInt(e -> -e.getDuration()));
            float maxW = 0;
            List<String[]> rows = new ArrayList<>();
            for (var e : effects) {
                String name = e.getEffectType().value().getName().getString() + (e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : "");
                String dur = e.isInfinite() ? "∞" : String.format(Locale.ROOT, "%d:%02d", e.getDuration() / 20 / 60, e.getDuration() / 20 % 60);
                rows.add(new String[]{name, dur, String.valueOf(e.getEffectType().value().getColor())});
                maxW = Math.max(maxW, bw(name) + tw(dur) + 20);
            }
            float cy = y;
            for (String[] r : rows) {
                float w = bw(r[0]) + tw(r[1]) + 20;
                float rx = rightSide() ? x + maxW - w : x;
                int color = Render2D.lerpColor(0xFF000000 | Integer.parseInt(r[2]), 0xFFFFFFFF, 0.25f);
                Render2D.softShadow(ctx, rx, cy, w, 14, 5, Theme.withAlpha(color, 0x30));
                Render2D.roundRect(ctx, rx, cy, w, 14, 7, 0xC80D0C17);
                Render2D.roundOutline(ctx, rx, cy, w, 14, 7, Theme.withAlpha(color, 0x60));
                bold(ctx, r[0], rx + 8, cy + 3.5f, color);
                text(ctx, r[1], rx + w - 8 - tw(r[1]), cy + 3.5f, 0xFFCFC9E6);
                cy += 16;
            }
            return new float[]{Math.max(maxW, 40), Math.max(cy - y, 14)};
        }

        private String roman(int n) {
            return switch (n) { case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V"; default -> String.valueOf(n); };
        }
    }

    class Totems extends HudElement {
        Totems() { super("totems", "Totem Count", hud.totems, 0.5f, 1, 108, -3); }

        private int count() {
            AutoTotem at = Shatter.modules().get(AutoTotem.class);
            if (at != null && at.isEnabled()) return at.getTotemCount();
            var inv = mc().player.getInventory();
            int n = mc().player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? 1 : 0;
            for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) n += inv.getStack(i).getCount();
            return n;
        }

        @Override public boolean hasContent() { return count() > 0; }

        @Override
        public float[] render(DrawContext ctx, float x, float y, boolean preview) {
            int count = count();
            Render2D.glow(ctx, x + 8, y + 9, 12, count <= 2 ? 0x60FF4040 : 0x50FFD45C);
            ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), Math.round(x), Math.round(y) + 1);
            String s = "×" + count;
            float w = bold(ctx, s, x + 18, y + 5, count <= 2 ? 0xFFFF5D5D : 0xFFFFD45C);
            return new float[]{18 + w + 2, 18};
        }
    }
}
