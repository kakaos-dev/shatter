package dev.shatter.modules.mace;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.NumberSetting;
import net.minecraft.entity.LivingEntity;

/**
 * Picks the best mace for every hit (used by AutoMace):
 *  - long fall -> Density (more damage per block fallen)
 *  - heavy armor and a short fall -> Breach (ignores part of the armor)
 */
public class DensityAware extends Module {
    private final NumberSetting fallForDensity = number("Density Fall", "Fall at least this far -> use Density", 6, 1.5, 30, 0.5);
    private final NumberSetting armorForBreach = number("Breach Armor", "Target armor at least this -> use Breach (netherite = 20)", 15, 0, 30, 1);

    private String last = "Density";

    public DensityAware() { super("Density Aware", "AutoMace picks Density or Breach for each hit", Category.MACE); }

    public static DensityAware get() { return Shatter.modules() == null ? null : Shatter.modules().get(DensityAware.class); }

    public String choose(LivingEntity target, double fall) {
        if (fall >= fallForDensity.get()) last = "Density";
        else if (target.getArmor() >= armorForBreach.getInt()) last = "Breach";
        else last = "Density";
        return last;
    }

    @Override public String getInfo() { return last; }
}
