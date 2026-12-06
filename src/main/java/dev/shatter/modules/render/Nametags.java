package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.util.CombatTracker;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/** Adds health, ping and totem pops to player name tags. */
public class Nametags extends Module {
    private final BoolSetting health = bool("Health", "Show health", true);
    private final BoolSetting ping = bool("Ping", "Show ping", true);
    private final BoolSetting pops = bool("Pops", "Show totem pops", true);

    public Nametags() { super("Nametags", "Better player name tags", Category.RENDER); }

    public static Text decorate(PlayerEntity p, Text name) {
        Nametags n = Shatter.modules() == null ? null : Shatter.modules().get(Nametags.class);
        if (n == null || !n.isEnabled() || name == null) return name;
        MutableText t = Text.empty();
        if (n.ping.get() && mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            if (e != null) t.append(Text.literal(e.getLatency() + "ms ").formatted(Formatting.GRAY));
        }
        t.append(name);
        if (n.health.get()) {
            float hp = p.getHealth() + p.getAbsorptionAmount();
            Formatting c = hp > 15 ? Formatting.GREEN : hp > 8 ? Formatting.YELLOW : Formatting.RED;
            t.append(Text.literal(String.format(Locale.ROOT, " %.1f", hp)).formatted(c));
        }
        if (n.pops.get()) {
            int pc = CombatTracker.getPops(p);
            if (pc > 0) t.append(Text.literal(" -" + pc).formatted(Formatting.LIGHT_PURPLE));
        }
        return t;
    }
}
