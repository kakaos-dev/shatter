package dev.shatter.modules.misc;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Tells you in chat when players pop totems or die. */
public class Notifier extends Module {
    private final BoolSetting pops = bool("Totem Pops", "Message when a player pops a totem", true);
    private final BoolSetting deaths = bool("Deaths", "Message when a player dies", true);
    private final BoolSetting self = bool("Include Me", "Also for your own pops", false);

    public Notifier() { super("Notifier", "Totem pop & death messages", Category.MISC); }

    public static Notifier get() { return Shatter.modules() == null ? null : Shatter.modules().get(Notifier.class); }

    public void onPop(Entity e, int count) {
        if (!isEnabled() || !pops.get() || !(e instanceof PlayerEntity) || e == mc.player && !self.get()) return;
        send(Text.literal(e.getName().getString()).formatted(Formatting.WHITE)
                .append(Text.literal(" popped ").formatted(Formatting.GRAY))
                .append(Text.literal(String.valueOf(count)).formatted(Formatting.LIGHT_PURPLE))
                .append(Text.literal(count == 1 ? " totem" : " totems").formatted(Formatting.GRAY)));
    }

    public void onDeath(Entity e, int popped) {
        if (!isEnabled() || !deaths.get() || !(e instanceof PlayerEntity) || e == mc.player && !self.get()) return;
        send(Text.literal(e.getName().getString()).formatted(Formatting.WHITE)
                .append(Text.literal(" died after popping ").formatted(Formatting.GRAY))
                .append(Text.literal(String.valueOf(popped)).formatted(Formatting.LIGHT_PURPLE))
                .append(Text.literal(popped == 1 ? " totem" : " totems").formatted(Formatting.GRAY)));
    }

    private static void send(Text msg) {
        Text prefix = Text.literal("[").formatted(Formatting.DARK_GRAY)
                .append(Text.literal("SHATTER").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                .append(Text.literal("] ").formatted(Formatting.DARK_GRAY));
        mc.inGameHud.getChatHud().addMessage(Text.empty().append(prefix).append(msg));
    }

    @Override public boolean showInArrayList() { return false; }
}
