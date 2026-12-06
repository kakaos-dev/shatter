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
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Crystal macro (hold right click with crystals in your hand):
 * places obsidian where you click (if needed), spams crystals on it and breaks them.
 * The anchor part is its own module now: {@link AnchorMacro}.
 * All delays are in ticks (1 tick = 50 ms).
 */
public class CrystalMacro extends Module {
    { section("PLACE"); }
    private final NumberSetting placeDelay = number("Place Delay", "Ticks between crystal places (1 tick = 50ms)", 0, 0, 20, 1);
    private final BoolSetting placeObsidian = bool("Place Obsidian", "Put obsidian where you click if it's not obsidian", true);
    private final NumberSetting obsidianDelay = number("Obsidian Delay", "Ticks to wait after placing obsidian before the crystal", 0, 0, 20, 1).visibleWhen(placeObsidian::get);
    private final BoolSetting onBedrock = bool("On Bedrock", "Also place crystals on bedrock", true);
    { section("BREAK"); }
    private final BoolSetting breakCrystals = bool("Break", "Hit the crystal you are looking at", true);
    private final NumberSetting breakDelay = number("Break Delay", "Ticks between hits (1 tick = 50ms)", 0, 0, 20, 1).visibleWhen(breakCrystals::get);
    private final BoolSetting instantBreak = bool("Instant Break", "Hit the crystal in the same tick you place it", true).visibleWhen(breakCrystals::get);
    private final ModeSetting breakMode = mode("Break Target", "Look = only the one you aim at, Near = also the one you just placed", "Look", "Look", "Near").visibleWhen(breakCrystals::get);
    { section("SAFETY"); }
    private final BoolSetting antiSuicide = bool("Anti-Suicide", "Don't break a crystal that would kill you", true);
    private final NumberSetting maxSelf = number("Max Self-Dmg", "Don't break if it does more damage to you than this", 20, 1, 36, 0.5).visibleWhen(antiSuicide::get);
    private final BoolSetting noObbyBreak = bool("No Obby Break", "Never start mining obsidian while holding crystals", true);

    private int placeTimer, breakTimer;
    private BlockPos lastPlaced;

    public CrystalMacro() { super("CrystalMacro", "Hold right click with crystals: obsidian + place + break", Category.COMBAT); }

    public static CrystalMacro get() { return Shatter.modules() == null ? null : Shatter.modules().get(CrystalMacro.class); }

    private boolean holdingCrystal() { return mc.player.getMainHandStack().isOf(Items.END_CRYSTAL); }

    /** True = we handle right click, vanilla should not (called from MinecraftClient.doItemUse). */
    public boolean handlesUse() {
        return isEnabled() && inGame() && holdingCrystal();
    }

    /** Stop vanilla from mining obsidian/bedrock while you spam crystals. */
    public boolean blocksBreaking() {
        if (!isEnabled() || !inGame() || !noObbyBreak.get() || !holdingCrystal()) return false;
        if (!(mc.crosshairTarget instanceof BlockHitResult b) || b.getType() != HitResult.Type.BLOCK) return false;
        BlockState s = mc.world.getBlockState(b.getBlockPos());
        return s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.BEDROCK);
    }

    @Override
    public void onTick() {
        if (placeTimer > 0) placeTimer--;
        if (breakTimer > 0) breakTimer--;
        if (!inGame() || mc.currentScreen != null || !mc.options.useKey.isPressed() || !holdingCrystal()) return;

        HitResult hr = mc.crosshairTarget;
        if (hr instanceof EntityHitResult eh && eh.getEntity() instanceof EndCrystalEntity c) {
            tryBreak(c);
            return;
        }
        if (breakCrystals.get() && breakMode.is("Near") && lastPlaced != null) {
            for (Entity e : crystalsOn(lastPlaced)) { if (tryBreak((EndCrystalEntity) e)) return; }
        }
        if (!(hr instanceof BlockHitResult bh) || hr.getType() != HitResult.Type.BLOCK || placeTimer > 0) return;
        BlockPos pos = bh.getBlockPos();
        BlockState st = mc.world.getBlockState(pos);
        boolean base = st.isOf(Blocks.OBSIDIAN) || onBedrock.get() && st.isOf(Blocks.BEDROCK);
        if (!base) {
            if (!placeObsidian.get()) return;
            BlockPos obby = pos.offset(bh.getSide());
            int slot = InvUtil.findHotbar(Items.OBSIDIAN);
            if (slot == -1 || !BlockUtil.isReplaceable(obby) || !BlockUtil.isFree(obby)) return;
            var inv = mc.player.getInventory();
            int prev = inv.getSelectedSlot();
            inv.setSelectedSlot(slot);
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bh);
            inv.setSelectedSlot(prev);
            if (obsidianDelay.getInt() > 0) { placeTimer = obsidianDelay.getInt(); return; }
            pos = obby;
            if (!mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN)) return;
        }
        if (!canPlaceCrystal(pos)) return;
        BlockHitResult top = new BlockHitResult(new Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5), Direction.UP, pos, false);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, top);
        mc.player.swingHand(Hand.MAIN_HAND);
        placeTimer = placeDelay.getInt();
        lastPlaced = pos;
        if (breakCrystals.get() && instantBreak.get()) {
            for (Entity e : crystalsOn(pos)) { if (tryBreak((EndCrystalEntity) e)) break; }
        }
    }

    private java.util.List<Entity> crystalsOn(BlockPos pos) {
        return mc.world.getOtherEntities(null, new Box(pos.up()), en -> en instanceof EndCrystalEntity);
    }

    private boolean tryBreak(EndCrystalEntity c) {
        if (!breakCrystals.get() || breakTimer > 0) return false;
        if (c.squaredDistanceTo(mc.player.getEyePos()) > 5.5 * 5.5) return false;
        if (antiSuicide.get()) {
            float self = CrystalDamage.damage(mc.player, c.getEntityPos());
            float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
            if (self > maxSelf.get() || self >= hp - 0.5f) return false;
        }
        if (!dev.shatter.util.Attack.click(c)) return false;
        breakTimer = breakDelay.getInt();
        return true;
    }

    private boolean canPlaceCrystal(BlockPos pos) {
        BlockPos up = pos.up();
        if (!mc.world.isAir(up)) return false;
        Box box = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        return mc.world.getOtherEntities(null, box, e -> !e.isSpectator() && !(e instanceof EndCrystalEntity)).isEmpty();
    }
}
