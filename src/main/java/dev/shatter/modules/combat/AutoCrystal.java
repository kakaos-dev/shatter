package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.CrystalDamage;
import dev.shatter.util.InvUtil;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Basic AutoCrystal (v0.1): finds the best obsidian/bedrock spot next to an enemy, places a crystal and breaks it.
 * Safety: never places/breaks if it would deal more than "Max Self-Dmg" to you or kill you.
 */
public class AutoCrystal extends Module {
    // targeting
    { section("TARGETING"); }
    private final ModeSetting targets = mode("Targets", "Who to attack (Mobs is good for practice)", "Players", "Players", "Players+Mobs");
    private final NumberSetting targetRange = number("Target Range", "Max distance to an enemy", 10, 4, 16, 0.5);
    private final NumberSetting placeRange = number("Place Range", "How far you place crystals", 4.5, 1, 6, 0.1);
    private final NumberSetting breakRange = number("Break Range", "How far you hit crystals", 4.5, 1, 6, 0.1);
    private final NumberSetting wallRange = number("Wall Range", "Range when there is a block in the way", 3, 0, 6, 0.1);
    // damage
    { section("DAMAGE"); }
    private final NumberSetting minDamage = number("Min Damage", "Min damage to the enemy", 6, 0, 36, 0.5);
    private final NumberSetting maxSelf = number("Max Self-Dmg", "Max damage to yourself", 8, 0, 36, 0.5);
    private final NumberSetting facePlace = number("FacePlace HP", "Ignore Min Damage when enemy health is below this", 8, 0, 36, 0.5);
    private final BoolSetting antiSuicide = bool("Anti-Suicide", "Never do something that would kill you", true);
    // actions
    { section("ACTIONS"); }
    private final BoolSetting place = bool("Place", "Place crystals", true);
    private final BoolSetting doBreak = bool("Break", "Break crystals", true);
    private final NumberSetting placeDelay = number("Place Delay", "Ticks between places (0 = every tick)", 0, 0, 10, 1);
    private final NumberSetting breakDelay = number("Break Delay", "Ticks between hits (0 = every tick)", 0, 0, 10, 1);
    private final ModeSetting autoSwitch = mode("Switch", "Off / Normal: switch to crystals / Silent: switch and switch back", "Normal", "Off", "Normal", "Silent");
    private final BoolSetting rotate = bool("Rotate", "Look at the crystal (needed on strict anticheats)", false);
    private final BoolSetting swing = bool("Swing", "Swing your hand", true);
    private final BoolSetting pauseOnEat = bool("Pause On Eat", "Pause while eating or drinking", true);
    private final BoolSetting oldPlace = bool("1.12 Place", "Need 2 air blocks above (old servers)", false);

    private LivingEntity target;
    private float targetDamage;
    private int placeTimer, breakTimer;
    private final Map<Integer, Long> hitCrystals = new HashMap<>();

    public AutoCrystal() {
        super("AutoCrystal", "Places and breaks end crystals near enemies", Category.COMBAT);
    }

    @Override
    public void onEnable() {
        target = null;
        placeTimer = breakTimer = 0;
        hitCrystals.clear();
    }

    @Override
    public void onDisable() { target = null; }

    public LivingEntity getTarget() { return target; }

    @Override
    public String getInfo() { return target == null ? null : target.getName().getString(); }

    @Override
    public void onTick() {
        if (!inGame()) { target = null; return; }
        var p = mc.player;
        if (p.isDead() || p.isSpectator()) { target = null; return; }
        if (placeTimer > 0) placeTimer--;
        if (breakTimer > 0) breakTimer--;

        List<LivingEntity> targets = findTargets();
        target = targets.isEmpty() ? null : targets.get(0);
        if (target == null) return;
        dev.shatter.util.CombatTracker.markTarget(target);
        if (pauseOnEat.get() && p.isUsingItem() && (p.getActiveItem().getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD)
                || p.getActiveItem().isOf(Items.POTION))) return;

        if (doBreak.get() && breakTimer == 0 && breakBest(targets)) breakTimer = breakDelay.getInt();
        if (place.get() && placeTimer == 0 && placeBest(targets)) placeTimer = placeDelay.getInt();

        long now = System.currentTimeMillis();
        hitCrystals.values().removeIf(t -> now - t > 1000);
    }

    // ------------------------------------------------------------------ targets

    private List<LivingEntity> findTargets() {
        List<LivingEntity> list = new ArrayList<>();
        double r2 = targetRange.get() * targetRange.get();
        if (targets.is("Players")) {
            for (PlayerEntity e : mc.world.getPlayers()) {
                if (e == mc.player || !e.isAlive() || e.isCreative() || e.isSpectator()) continue;
                if (e.squaredDistanceTo(mc.player) > r2) continue;
                list.add(e);
            }
        } else {
            double r = targetRange.get();
            for (Entity ent : mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(r), en -> en instanceof LivingEntity)) {
                LivingEntity e = (LivingEntity) ent;
                if (!e.isAlive() || e instanceof net.minecraft.entity.decoration.ArmorStandEntity && ((net.minecraft.entity.decoration.ArmorStandEntity) e).isMarker()) continue;
                if (e instanceof PlayerEntity pe && (pe.isCreative() || pe.isSpectator())) continue;
                if (e.squaredDistanceTo(mc.player) > r2) continue;
                list.add(e);
            }
        }
        list.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(mc.player)));
        return list.size() > 3 ? list.subList(0, 3) : list;
    }

    private float minDamageFor(LivingEntity t) {
        float hp = t.getHealth() + t.getAbsorptionAmount();
        return hp <= facePlace.get() ? 1.5f : minDamage.getFloat();
    }

    /** Checks self damage rules. */
    private boolean safeForMe(float self) {
        if (self > maxSelf.get()) return false;
        if (antiSuicide.get() && self >= mc.player.getHealth() + mc.player.getAbsorptionAmount() - 0.5f) return false;
        return true;
    }

    // ------------------------------------------------------------------ break

    private boolean breakBest(List<LivingEntity> targets) {
        Vec3d eyes = mc.player.getEyePos();
        double r = breakRange.get();
        EndCrystalEntity best = null;
        float bestDmg = 0;
        Box area = mc.player.getBoundingBox().expand(r + 1);
        for (Entity e : mc.world.getOtherEntities(mc.player, area, ent -> ent instanceof EndCrystalEntity && ent.isAlive())) {
            Vec3d pos = e.getEntityPos();
            Vec3d aim = e.getBoundingBox().getCenter();
            if (eyes.squaredDistanceTo(aim) > r * r) continue;
            if (!canSee(eyes, aim) && eyes.squaredDistanceTo(aim) > wallRange.get() * wallRange.get()) continue;
            Long last = hitCrystals.get(e.getId());
            if (last != null && System.currentTimeMillis() - last < 120) continue; // don't spam the same crystal
            float self = CrystalDamage.damage(mc.player, pos);
            if (!safeForMe(self)) continue;
            for (LivingEntity t : targets) {
                float dmg = CrystalDamage.damage(t, pos);
                if (dmg >= minDamageFor(t) && dmg > bestDmg) { bestDmg = dmg; best = (EndCrystalEntity) e; }
            }
        }
        if (best == null) return false;
        if (!dev.shatter.util.Attack.click(best)) return false; // real left click
        hitCrystals.put(best.getId(), System.currentTimeMillis());
        return true;
    }

    // ------------------------------------------------------------------ place

    private boolean placeBest(List<LivingEntity> targets) {
        Hand hand = null;
        int crystalSlot = -1;
        if (mc.player.getOffHandStack().isOf(Items.END_CRYSTAL)) hand = Hand.OFF_HAND;
        else if (mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) hand = Hand.MAIN_HAND;
        else if (!autoSwitch.is("Off")) {
            crystalSlot = InvUtil.findHotbar(Items.END_CRYSTAL);
            if (crystalSlot == -1) return false;
            hand = Hand.MAIN_HAND;
        }
        if (hand == null) return false;

        BlockPos bestPos = null;
        float bestDmg = 0;
        Vec3d eyes = mc.player.getEyePos();
        double r = placeRange.get();
        int ir = (int) Math.ceil(r);
        BlockPos center = mc.player.getBlockPos();
        BlockPos.Mutable mp = new BlockPos.Mutable();
        for (int x = -ir; x <= ir; x++) {
            for (int y = -ir; y <= ir; y++) {
                for (int z = -ir; z <= ir; z++) {
                    mp.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    Vec3d hit = new Vec3d(mp.getX() + 0.5, mp.getY() + 1.0, mp.getZ() + 0.5);
                    if (eyes.squaredDistanceTo(hit) > r * r) continue;
                    if (!canPlaceAt(mp)) continue;
                    // quick upper bound: skip spots that can't reach min damage on anyone
                    boolean any = false;
                    for (LivingEntity t : targets) if (CrystalDamage.maxRaw(t, hit) >= minDamageFor(t)) { any = true; break; }
                    if (!any) continue;
                    if (!canSeeBlock(eyes, mp) && eyes.squaredDistanceTo(hit) > wallRange.get() * wallRange.get()) continue;
                    float best = 0;
                    LivingEntity bestT = null;
                    for (LivingEntity t : targets) {
                        float d = CrystalDamage.damage(t, hit);
                        if (d >= minDamageFor(t) && d > best) { best = d; bestT = t; }
                    }
                    if (bestT == null || best <= bestDmg) continue;
                    float self = CrystalDamage.damage(mc.player, hit);
                    if (!safeForMe(self)) continue;
                    bestDmg = best;
                    bestPos = mp.toImmutable();
                }
            }
        }
        targetDamage = bestDmg;
        if (bestPos == null) return false;

        int prevSlot = mc.player.getInventory().getSelectedSlot();
        if (crystalSlot != -1) mc.player.getInventory().setSelectedSlot(crystalSlot);
        Vec3d hitVec = new Vec3d(bestPos.getX() + 0.5, bestPos.getY() + 1.0, bestPos.getZ() + 0.5);
        if (rotate.get()) lookAt(hitVec);
        BlockHitResult bhr = new BlockHitResult(hitVec, Direction.UP, bestPos, false);
        mc.interactionManager.interactBlock(mc.player, hand, bhr);
        if (swing.get()) mc.player.swingHand(hand);
        if (crystalSlot != -1 && autoSwitch.is("Silent")) mc.player.getInventory().setSelectedSlot(prevSlot);
        return true;
    }

    private boolean canPlaceAt(BlockPos pos) {
        BlockState base = mc.world.getBlockState(pos);
        if (!base.isOf(Blocks.OBSIDIAN) && !base.isOf(Blocks.BEDROCK)) return false;
        BlockPos up = pos.up();
        if (!mc.world.isAir(up)) return false;
        if (oldPlace.get() && !mc.world.isAir(up.up())) return false;
        Box box = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        // any entity in the way blocks placement (a crystal we're about to break doesn't count)
        for (Entity e : mc.world.getOtherEntities(null, box)) {
            if (e instanceof EndCrystalEntity && hitCrystals.containsKey(e.getId())) continue;
            if (!e.isSpectator()) return false;
        }
        return true;
    }

    private boolean canSee(Vec3d from, Vec3d to) {
        return mc.world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player)).getType() == HitResult.Type.MISS;
    }

    /** Can we see the top face of this block (the ray may end on the block itself)? */
    private boolean canSeeBlock(Vec3d from, BlockPos pos) {
        Vec3d to = new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        BlockHitResult r = mc.world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
        return r.getType() == HitResult.Type.MISS || r.getBlockPos().equals(pos);
    }

    private void lookAt(Vec3d v) {
        Vec3d eyes = mc.player.getEyePos();
        double dx = v.x - eyes.x, dy = v.y - eyes.y, dz = v.z - eyes.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(MathHelper.wrapDegrees(yaw), MathHelper.clamp(pitch, -90, 90), mc.player.isOnGround(), mc.player.horizontalCollision));
    }

    public float getTargetDamage() { return targetDamage; }
}
