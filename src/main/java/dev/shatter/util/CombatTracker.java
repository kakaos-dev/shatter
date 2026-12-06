package dev.shatter.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Session stats for the HUD (kills, deaths, time) and totem pop counts. */
public final class CombatTracker {
    private static final long KILL_WINDOW = 8000;
    private static final Map<UUID, Long> lastHit = new HashMap<>();
    private static final Map<UUID, Integer> pops = new HashMap<>();
    private static int kills, deaths;
    private static long sessionStart = System.currentTimeMillis();
    private static boolean wasDead;

    private CombatTracker() {}

    public static void onAttack(Entity e) {
        if (e instanceof PlayerEntity) lastHit.put(e.getUuid(), System.currentTimeMillis());
    }

    /** AutoCrystal targets also count as "hit" (crystal kills). */
    public static void markTarget(Entity e) { onAttack(e); }

    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) { wasDead = false; return; }
        boolean dead = mc.player.isDead();
        if (dead && !wasDead) deaths++;
        wasDead = dead;
    }

    /** Totem pop (entity status 35). Returns the new count. */
    public static int onPop(Entity e) {
        return pops.merge(e.getUuid(), 1, Integer::sum);
    }

    /** Death (entity status 3). Returns how many totems they popped. */
    public static int onDeath(Entity e) {
        Long t = lastHit.remove(e.getUuid());
        if (e instanceof PlayerEntity && e != MinecraftClient.getInstance().player && t != null && System.currentTimeMillis() - t < KILL_WINDOW) kills++;
        Integer p = pops.remove(e.getUuid());
        return p == null ? 0 : p;
    }

    public static int getPops(Entity e) { return pops.getOrDefault(e.getUuid(), 0); }
    public static int kills() { return kills; }
    public static int deaths() { return deaths; }
    public static long sessionMillis() { return System.currentTimeMillis() - sessionStart; }

    public static void reset() {
        kills = deaths = 0;
        sessionStart = System.currentTimeMillis();
        pops.clear();
        lastHit.clear();
    }
}
