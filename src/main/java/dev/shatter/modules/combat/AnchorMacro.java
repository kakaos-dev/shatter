package dev.shatter.modules.combat;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.BlockUtil;
import dev.shatter.util.CrystalDamage;
import dev.shatter.util.InvUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Anchor macro: right click with a respawn anchor in your hand and it
 * places it -> charges it with glowstone -> (safe anchor: glowstone block between you) -> explodes it.
 * Every step has its own delay in ticks (1 tick = 50 ms).
 */
public class AnchorMacro extends Module {
    { section("STEPS"); }
    private final NumberSetting placeDelay = number("Place Delay", "Ticks after placing the anchor before charging", 1, 0, 20, 1);
    private final NumberSetting chargeDelay = number("Glowstone Delay", "Ticks between glowstone charges", 1, 0, 20, 1);
    private final NumberSetting charges = number("Charges", "How much glowstone to put in (1 is enough to explode)", 1, 1, 4, 1);
    private final BoolSetting safeAnchor = bool("Safe Anchor", "Put a glowstone block between you and the anchor", true);
    private final NumberSetting safeDelay = number("Safe Delay", "Ticks after the safe block before exploding", 1, 0, 20, 1).visibleWhen(safeAnchor::get);
    private final NumberSetting explodeDelay = number("Explode Delay", "Ticks after charging before exploding", 0, 0, 20, 1);
    { section("COMBO"); }
    private final BoolSetting doubleAnchor = bool("Double Anchor", "Place and blow a second anchor right after", false);
    private final NumberSetting doubleDelay = number("Double Delay", "Ticks between the 1st and 2nd anchor", 2, 0, 20, 1).visibleWhen(doubleAnchor::get);
    private final NumberSetting cooldown = number("Cooldown", "Ticks before the macro can start again", 4, 0, 40, 1);
    private final ModeSetting explodeWith = mode("Explode With", "What to hold when you blow it up", "Anchor", "Anchor", "Totem", "Any");
    private final BoolSetting swapBack = bool("Swap Back", "Go back to the anchor slot at the end", true);
    { section("SAFETY"); }
    private final BoolSetting antiSuicide = bool("Anti-Suicide", "Don't explode if it would kill you", true);
    private final BoolSetting onlyOnClick = bool("Only When Holding", "Stop the combo if you let go of right click", false);

    private enum Step { IDLE, PLACE, CHARGE, SAFE, EXPLODE }
    private Step step = Step.IDLE;
    private BlockPos pos;
    private int timer, anchorSlot, round, charged, cool;

    public AnchorMacro() { super("AnchorMacro", "Right click with an anchor: place, glowstone, safe block, explode", Category.COMBAT); }

    public static AnchorMacro get() { return Shatter.modules() == null ? null : Shatter.modules().get(AnchorMacro.class); }

    private boolean holdingAnchor() { return mc.player.getMainHandStack().isOf(Items.RESPAWN_ANCHOR); }

    /** We take over right click while holding an anchor or while a combo is running. */
    public boolean handlesUse() {
        return isEnabled() && inGame() && (holdingAnchor() || step != Step.IDLE);
    }

    @Override public void onDisable() { reset(); }

    private void reset() {
        if (step != Step.IDLE && swapBack.get() && inGame()) mc.player.getInventory().setSelectedSlot(anchorSlot);
        step = Step.IDLE;
        cool = cooldown.getInt();
    }

    @Override
    public void onTick() {
        if (!inGame()) { step = Step.IDLE; return; }
        if (cool > 0) cool--;
        if (timer > 0) { timer--; return; }
        if (step == Step.IDLE) { tryStart(); return; }
        if (onlyOnClick.get() && !mc.options.useKey.isPressed()) { reset(); return; }
        if (mc.player.squaredDistanceTo(Vec3d.ofCenter(pos)) > 6 * 6) { reset(); return; }
        int glow = InvUtil.findHotbar(Items.GLOWSTONE);
        switch (step) {
            case PLACE -> {
                BlockState st = mc.world.getBlockState(pos);
                if (!st.isOf(Blocks.RESPAWN_ANCHOR)) {
                    int slot = InvUtil.findHotbar(Items.RESPAWN_ANCHOR);
                    if (slot == -1 || !BlockUtil.place(pos, slot, true)) { reset(); return; }
                }
                charged = 0;
                step = Step.CHARGE;
                timer = placeDelay.getInt();
            }
            case CHARGE -> {
                BlockState st = mc.world.getBlockState(pos);
                if (!st.isOf(Blocks.RESPAWN_ANCHOR)) { reset(); return; }
                if (glow == -1) { Shatter.notify("No glowstone in hotbar"); reset(); return; }
                if (st.get(RespawnAnchorBlock.CHARGES) < charges.getInt() && charged < charges.getInt()) {
                    mc.player.getInventory().setSelectedSlot(glow);
                    mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit());
                    mc.player.swingHand(Hand.MAIN_HAND);
                    charged++;
                    timer = chargeDelay.getInt();
                    if (charged < charges.getInt()) return;
                }
                step = safeAnchor.get() ? Step.SAFE : Step.EXPLODE;
                if (step == Step.EXPLODE) timer = explodeDelay.getInt();
            }
            case SAFE -> {
                BlockPos safe = safeSpot(pos);
                if (safe != null && glow != -1) BlockUtil.place(safe, glow, true);
                step = Step.EXPLODE;
                timer = Math.max(safeDelay.getInt(), explodeDelay.getInt());
            }
            case EXPLODE -> {
                BlockState st = mc.world.getBlockState(pos);
                if (!st.isOf(Blocks.RESPAWN_ANCHOR) || st.get(RespawnAnchorBlock.CHARGES) == 0) { reset(); return; }
                if (antiSuicide.get()) {
                    float self = CrystalDamage.damage(mc.player, Vec3d.ofCenter(pos), 5f);
                    if (self >= mc.player.getHealth() + mc.player.getAbsorptionAmount() - 0.5f) {
                        Shatter.notify("Anchor would kill you - not exploding");
                        reset();
                        return;
                    }
                }
                int slot = explodeSlot();
                if (slot == -1) { reset(); return; }
                mc.player.getInventory().setSelectedSlot(slot);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit());
                mc.player.swingHand(Hand.MAIN_HAND);
                round++;
                if (doubleAnchor.get() && round < 2) {
                    step = Step.PLACE;
                    timer = doubleDelay.getInt();
                } else {
                    reset();
                }
            }
            default -> {}
        }
    }

    private void tryStart() {
        if (cool > 0 || mc.currentScreen != null || !mc.options.useKey.isPressed() || !holdingAnchor()) return;
        if (mc.world.getRegistryKey() == World.NETHER) return; // anchors don't explode in the Nether
        if (!(mc.crosshairTarget instanceof BlockHitResult bh) || bh.getType() != HitResult.Type.BLOCK) return;
        BlockPos target = bh.getBlockPos();
        boolean existing = mc.world.getBlockState(target).isOf(Blocks.RESPAWN_ANCHOR);
        pos = existing ? target : target.offset(bh.getSide());
        if (!existing && (!BlockUtil.isReplaceable(pos) || !BlockUtil.isFree(pos))) return;
        anchorSlot = mc.player.getInventory().getSelectedSlot();
        round = 0;
        step = Step.PLACE;
        onTick(); // place right away in this tick
    }

    private BlockHitResult hit() {
        return new BlockHitResult(Vec3d.ofCenter(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }

    /** Anything but glowstone explodes a charged anchor. */
    private int explodeSlot() {
        if (explodeWith.is("Totem")) { int t = InvUtil.findHotbar(Items.TOTEM_OF_UNDYING); if (t != -1) return t; }
        if (explodeWith.is("Anchor") || explodeWith.is("Totem")) { int a = InvUtil.findHotbar(Items.RESPAWN_ANCHOR); if (a != -1) return a; }
        for (int i = 0; i < 9; i++) if (!mc.player.getInventory().getStack(i).isOf(Items.GLOWSTONE)) return i;
        return -1;
    }

    /** The block next to the anchor on your side, where a glowstone shield goes. */
    private BlockPos safeSpot(BlockPos anchor) {
        Vec3d d = mc.player.getEntityPos().subtract(Vec3d.ofCenter(anchor));
        Direction dir = Direction.getFacing(d.x, 0, d.z);
        BlockPos s = anchor.offset(dir);
        if (s.equals(mc.player.getBlockPos()) || s.equals(mc.player.getBlockPos().up())) return null; // that's where you stand
        if (!BlockUtil.isReplaceable(s) || !BlockUtil.isFree(s)) return null;
        return s;
    }

    @Override public String getInfo() { return doubleAnchor.get() ? "Double" : safeAnchor.get() ? "Safe" : null; }
}
