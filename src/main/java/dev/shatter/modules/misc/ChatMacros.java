package dev.shatter.modules.misc;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.KeySetting;
import dev.shatter.setting.StringSetting;

/** Press a key -> send a chat message or a /command. */
public class ChatMacros extends Module {
    private static final int SLOTS = 5;
    private static final String[] DEFAULTS = {"gg", "/kit pvp", "/home", "/spawn", "ez"};
    private final KeySetting[] keys = new KeySetting[SLOTS];
    private final StringSetting[] texts = new StringSetting[SLOTS];
    private long last;

    public ChatMacros() {
        super("ChatMacros", "Keys that send messages or commands", Category.MISC);
        for (int i = 0; i < SLOTS; i++) {
            section("MACRO " + (i + 1));
            keys[i] = key("Key " + (i + 1), "Key for macro " + (i + 1));
            texts[i] = text("Text " + (i + 1), "Message, or a command starting with /", DEFAULTS[i]);
        }
    }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || mc.getNetworkHandler() == null) return;
        for (int i = 0; i < SLOTS; i++) {
            if (keys[i].get() != key || texts[i].get().isBlank()) continue;
            if (System.currentTimeMillis() - last < 300) return; // anti-spam
            last = System.currentTimeMillis();
            String t = texts[i].get().trim();
            if (t.startsWith("/")) mc.getNetworkHandler().sendChatCommand(t.substring(1));
            else mc.getNetworkHandler().sendChatMessage(t);
        }
    }

    @Override public boolean showInArrayList() { return false; }
}
