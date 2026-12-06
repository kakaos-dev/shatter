package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.RotationUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Comparator;

/** Attacks the closest enemy in range, waiting for the 1.9 attack cooldown. */
public class KillAura extends Module {
    private final NumberSetting range = number("Range", "Attack reach", 3.6, 2, 6, 0.1);
    private final NumberSetting wallRange = number("Wall Range", "Reach through blocks", 0, 0, 6, 0.1);
    private final ModeSetting priority = mode("Priority", "Which enemy first", "Distance", "Distance", "Health");
    private final BoolSetting players = bool("Players", "Attack players", true);
    private final BoolSetting hostiles = bool("Hostiles", "Attack monsters", false);
    private final BoolSetting animals = bool("Animals", "Attack animals", false);
    private final BoolSetting cooldown = bool("Wait Cooldown", "Hit only at full charge (max damage)", true);
    private final BoolSetting weaponOnly = bool("Weapon Only", "Only when holding a sword/axe/mace", true);
    private final BoolSetting pauseOnEat = bool("Pause On Eat", "Don't attack while eating", true);

    private LivingEntity target;

    public KillAura() { super("KillAura", "Automatically hits enemies near you", Category.COMBAT); }

    public LivingEntity getTarget() { return target; }

    @Override public void onDisable() { target = null; }

    @Override
    public void onTick() {
        target = null;
        if (!inGame() || mc.player.isDead() || mc.player.isSpectator()) return;
        if (pauseOnEat.get() && mc.player.isUsingItem()) return;
        if (weaponOnly.get() && !isWeapon(mc.player.getMainHandStack())) return;
        double r = range.get();
        Vec3d eyes = mc.player.getEyePos();
        target = mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(r + 1), this::valid).stream()
                .map(e -> (LivingEntity) e)
                .filter(e -> {
                    Vec3d p = closest(e, eyes);
                    double d2 = eyes.squaredDistanceTo(p);
                    if (d2 > r * r) return false;
                    return canSee(eyes, p) || d2 <= wallRange.get() * wallRange.get();
                })
                .min(priority.is("Health")
                        ? Comparator.comparingDouble(e -> e.getHealth() + e.getAbsorptionAmount())
                        : Comparator.comparingDouble(e -> e.squaredDistanceTo(mc.player)))
                .orElse(null);
        if (target == null) return;
        if (cooldown.get() && mc.player.getAttackCooldownProgress(0.5f) < 1f) return;
        dev.shatter.util.Attack.click(target);
    }

    private boolean valid(Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || le.isInvulnerable()) return false;
        if (e instanceof PlayerEntity p) return players.get() && !p.isCreative() && !p.isSpectator();
        if (e instanceof Monster) return hostiles.get();
        if (e instanceof AnimalEntity) return animals.get();
        return false;
    }

    private static Vec3d closest(LivingEntity e, Vec3d eyes) {
        var b = e.getBoundingBox();
        return new Vec3d(Math.max(b.minX, Math.min(eyes.x, b.maxX)), Math.max(b.minY, Math.min(eyes.y, b.maxY)), Math.max(b.minZ, Math.min(eyes.z, b.maxZ)));
    }

    private boolean canSee(Vec3d from, Vec3d to) {
        return mc.world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player)).getType() == HitResult.Type.MISS;
    }

    static boolean isWeapon(ItemStack s) {
        return s.isIn(ItemTags.SWORDS) || s.isIn(ItemTags.AXES) || s.isOf(Items.MACE) || s.isOf(Items.TRIDENT);
    }

    @Override public String getInfo() { return target == null ? null : target.getName().getString(); }
}
