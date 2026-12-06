package dev.shatter.modules.misc;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

/** Reconnects to the last server after you get kicked (see DisconnectedScreenMixin). */
public class AutoReconnect extends Module {
    public final NumberSetting delay = number("Delay", "Seconds before reconnecting", 5, 1, 60, 1);

    public static ServerInfo lastServer;
    public static ServerAddress lastAddress;

    public AutoReconnect() { super("AutoReconnect", "Reconnects after a kick", Category.MISC); }

    public static AutoReconnect get() { return Shatter.modules() == null ? null : Shatter.modules().get(AutoReconnect.class); }

    @Override public boolean showInArrayList() { return false; }
}
