package dev.shatter.util;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.util.hit.HitResult;

/**
 * Client-side copy of the vanilla explosion damage formula for an end crystal (power 6),
 * including armor, toughness, Protection / Blast Protection, Resistance and difficulty.
 */
public final class CrystalDamage {
    private static final float POWER = 6f;
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private CrystalDamage() {}

    /** Damage before armor if exposure were 100% - cheap upper bound used to skip bad spots early. */
    public static float maxRaw(LivingEntity e, Vec3d crystal) { return maxRaw(e, crystal, POWER); }

    public static float maxRaw(LivingEntity e, Vec3d crystal, float power) {
        double q = power * 2;
        double dist = Math.sqrt(e.squaredDistanceTo(crystal)) / q;
        if (dist > 1) return 0;
        double impact = 1 - dist;
        return (float) ((impact * impact + impact) / 2 * 7 * q + 1);
    }

    /** Full damage the entity would take from a crystal exploding at {@code crystal}. */
    public static float damage(LivingEntity e, Vec3d crystal) { return damage(e, crystal, POWER); }

    /** Same formula for any explosion power (crystal = 6, respawn anchor = 5). */
    public static float damage(LivingEntity e, Vec3d crystal, float power) {
        if (e == null || !e.isAlive()) return 0;
        if (e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) return 0;
        double q = power * 2;
        double dist = Math.sqrt(e.squaredDistanceTo(crystal)) / q;
        if (dist > 1) return 0;
        double exposure = exposure(crystal, e);
        double impact = (1 - dist) * exposure;
        float dmg = (float) ((impact * impact + impact) / 2 * 7 * q + 1);
        if (dmg <= 0) return 0;

        World world = e.getEntityWorld();
        if (e instanceof PlayerEntity) {
            Difficulty d = world.getDifficulty();
            if (d == Difficulty.PEACEFUL) dmg = 0;
            else if (d == Difficulty.EASY) dmg = Math.min(dmg / 2 + 1, dmg);
            else if (d == Difficulty.HARD) dmg *= 1.5f;
        }

        float armor = 0, toughness = 0;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = e.getEquippedStack(slot);
            if (s.isEmpty()) continue;
            final float[] acc = {0, 0};
            s.applyAttributeModifiers(slot, (attr, mod) -> {
                if (attr.matches(EntityAttributes.ARMOR)) acc[0] += (float) mod.value();
                else if (attr.matches(EntityAttributes.ARMOR_TOUGHNESS)) acc[1] += (float) mod.value();
            });
            armor += acc[0];
            toughness += acc[1];
        }
        // our own player: attributes are exact (includes effects/other sources)
        if (e == MinecraftClient.getInstance().player) {
            armor = e.getArmor();
            toughness = (float) e.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
        }
        DamageSource src = world.getDamageSources().explosion(null, null);
        dmg = DamageUtil.getDamageLeft(e, dmg, src, armor, toughness);

        StatusEffectInstance res = e.getStatusEffect(StatusEffects.RESISTANCE);
        if (res != null) dmg = Math.max(dmg * (1 - (res.getAmplifier() + 1) * 0.2f), 0);

        int epf = 0;
        for (EquipmentSlot slot : ARMOR) epf += protection(e.getEquippedStack(slot));
        dmg = DamageUtil.getInflictedDamage(dmg, Math.min(epf, 20));
        return Math.max(dmg, 0);
    }

    private static int protection(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int epf = 0;
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> en : stack.getEnchantments().getEnchantmentEntries()) {
            RegistryEntry<Enchantment> ench = en.getKey();
            int lvl = en.getIntValue();
            if (ench.matchesKey(Enchantments.PROTECTION)) epf += lvl;
            else if (ench.matchesKey(Enchantments.BLAST_PROTECTION)) epf += lvl * 2;
        }
        return epf;
    }

    /** Same sampling as vanilla ExplosionImpl.calculateReceivedDamage. */
    public static float exposure(Vec3d source, LivingEntity entity) {
        Box box = entity.getBoundingBox();
        double sx = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0);
        double sy = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0);
        double sz = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
        double ox = (1.0 - Math.floor(1.0 / sx) * sx) / 2.0;
        double oz = (1.0 - Math.floor(1.0 / sz) * sz) / 2.0;
        if (sx < 0 || sy < 0 || sz < 0) return 0;
        int hit = 0, total = 0;
        World world = entity.getEntityWorld();
        for (double a = 0; a <= 1; a += sx) {
            for (double b = 0; b <= 1; b += sy) {
                for (double c = 0; c <= 1; c += sz) {
                    Vec3d p = new Vec3d(MathHelper.lerp(a, box.minX, box.maxX) + ox, MathHelper.lerp(b, box.minY, box.maxY), MathHelper.lerp(c, box.minZ, box.maxZ) + oz);
                    if (world.raycast(new RaycastContext(p, source, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, entity)).getType() == HitResult.Type.MISS) hit++;
                    total++;
                }
            }
        }
        return total == 0 ? 0 : (float) hit / total;
    }
}
