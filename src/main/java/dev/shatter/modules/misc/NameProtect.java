package dev.shatter.modules.misc;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.StringSetting;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.Optional;

/** Hides your real name (chat, tab list, menus) - good for recording videos. */
public class NameProtect extends Module {
    private final StringSetting alias = text("Name", "Name shown instead of yours", "Shatter");

    public NameProtect() { super("NameProtect", "Hide your name for videos", Category.MISC); }

    public static NameProtect get() { return Shatter.modules() == null ? null : Shatter.modules().get(NameProtect.class); }

    private String realName() { return mc.getSession().getUsername(); }

    /** Replaces the name in plain strings. */
    public static String protect(String s) {
        NameProtect n = get();
        if (n == null || !n.isEnabled() || s == null) return s;
        String real = n.realName();
        if (real == null || real.isEmpty()) return s;
        return s.replace(real, n.alias.get());
    }

    /** Replaces the name inside formatted text, keeping colors. */
    public static Text protect(Text text) {
        NameProtect n = get();
        if (n == null || !n.isEnabled() || text == null) return text;
        String real = n.realName();
        if (real == null || real.isEmpty() || !text.getString().contains(real)) return text;
        MutableText out = Text.empty();
        text.visit((style, str) -> {
            out.append(Text.literal(str.replace(real, n.alias.get())).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    @Override public boolean showInArrayList() { return false; }
}
