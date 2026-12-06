package dev.shatter.modules.movement;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/** Tells the server you are on the ground while falling, so you take no fall damage. */
public class NoFall extends Module {
    public NoFall() { super("NoFall", "No fall damage", Category.MOVEMENT); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        var p = mc.player;
        if (p.isGliding() || p.getAbilities().flying || p.isCreative()) return;
        // Mace smash needs the fall distance on the server - don't reset it when AutoMace can use a mace
        var mace = dev.shatter.Shatter.modules().get(dev.shatter.modules.mace.AutoMace.class);
        if (mace != null && mace.isEnabled() && dev.shatter.util.InvUtil.findHotbar(net.minecraft.item.Items.MACE) != -1) return;
        if (p.fallDistance > 2.5 && p.getVelocity().y < 0) {
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, p.horizontalCollision));
        }
    }
}
