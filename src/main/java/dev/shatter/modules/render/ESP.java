package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ColorSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

/** Glowing outlines through walls (uses the vanilla glow shader, very fast). */
public class ESP extends Module {
    private final BoolSetting players = bool("Players", "Outline players", true);
    private final BoolSetting crystals = bool("Crystals", "Outline end crystals", true);
    private final BoolSetting items = bool("Items", "Outline dropped items", false);
    private final BoolSetting hostiles = bool("Hostiles", "Outline monsters", false);
    private final BoolSetting themeColor = bool("Theme Color", "Players use the SHATTER accent color", true);
    private final ColorSetting playerColor = color("Player Color", "Player outline color", 0xFFB06BFF).visibleWhen(() -> !this.themeColor.get());
    private final ColorSetting crystalColor = color("Crystal Color", "Crystal outline color", 0xFFFF4DD8);

    public ESP() { super("ESP", "See players and crystals through walls", Category.RENDER); }

    public static ESP get() { return Shatter.modules() == null ? null : Shatter.modules().get(ESP.class); }

    public boolean shouldOutline(Entity e) {
        if (e == mc.player) return false;
        if (e instanceof PlayerEntity) return players.get();
        if (e instanceof EndCrystalEntity) return crystals.get();
        if (e instanceof ItemEntity) return items.get();
        if (e instanceof Monster) return hostiles.get();
        return false;
    }

    public int colorFor(Entity e) {
        if (e instanceof PlayerEntity) return (themeColor.get() ? Theme.accent2() : playerColor.get()) & 0xFFFFFF;
        if (e instanceof EndCrystalEntity) return crystalColor.get() & 0xFFFFFF;
        if (e instanceof ItemEntity) return 0xFFFFFF;
        return 0xFF5555;
    }
}
