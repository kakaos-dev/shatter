package dev.shatter.modules.render;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Anim;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;

/** A clean SHATTER crosshair that replaces the vanilla one. */
public class Crosshair extends Module {
    private final ModeSetting style = mode("Style", "Crosshair shape", "Cross", "Cross", "Dot", "Circle", "Cross + Dot");
    private final NumberSetting size = number("Size", "Line length", 4, 1, 12, 0.5);
    private final NumberSetting gap = number("Gap", "Space in the middle", 2, 0, 8, 0.5);
    private final NumberSetting thickness = number("Thickness", "Line thickness", 1, 0.5, 3, 0.25);
    private final BoolSetting dynamic = bool("Dynamic", "Opens up while you move", true);
    private final BoolSetting cooldown = bool("Cooldown Ring", "Ring that fills up with your attack cooldown", true);
    private final BoolSetting targetColor = bool("Target Color", "Turns pink when aiming at an entity", true);
    private final BoolSetting outline = bool("Outline", "Dark outline (easier to see)", true);

    private float spread;

    public Crosshair() { super("Crosshair", "Custom crosshair with cooldown ring", Category.RENDER); }

    public static Crosshair get() { return Shatter.modules() == null ? null : Shatter.modules().get(Crosshair.class); }

    public boolean replacesVanilla() { return isEnabled() && inGame() && mc.options.getPerspective() == Perspective.FIRST_PERSON; }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!replacesVanilla() || mc.options.hudHidden || mc.currentScreen != null && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) return;
        float cx = mc.getWindow().getScaledWidth() / 2f, cy = mc.getWindow().getScaledHeight() / 2f;
        double speed = mc.player.getVelocity().horizontalLength();
        float want = dynamic.get() ? (float) Math.min(4, speed * 14) : 0;
        spread = Anim.smooth(spread, want, 12f);
        boolean onTarget = mc.crosshairTarget instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity;
        int col = targetColor.get() && onTarget ? 0xFFFF4DD8 : Theme.accent1();
        float g = gap.get().floatValue() + spread, l = size.get().floatValue(), th = thickness.get().floatValue();
        String st = style.get();
        if (st.startsWith("Cross")) {
            arm(ctx, cx, cy - g - l, cx, cy - g, th, col);
            arm(ctx, cx, cy + g, cx, cy + g + l, th, col);
            arm(ctx, cx - g - l, cy, cx - g, cy, th, col);
            arm(ctx, cx + g, cy, cx + g + l, cy, th, col);
        }
        if (st.equals("Dot") || st.equals("Cross + Dot")) {
            if (outline.get()) Render2D.circle(ctx, cx, cy, th + 1f, 0x90000000);
            Render2D.circle(ctx, cx, cy, th + 0.3f, col);
        }
        if (st.equals("Circle")) ring(ctx, cx, cy, g + l * 0.6f, 1f, th, col);
        if (cooldown.get()) {
            float p = mc.player.getAttackCooldownProgress(tickDelta);
            if (p < 1f) {
                float r = g + l + 4;
                ring(ctx, cx, cy, r, 1f, 1f, 0x40FFFFFF);
                ring(ctx, cx, cy, r, p, 1.2f, Theme.accent2());
            }
        }
    }

    private void arm(DrawContext ctx, float x1, float y1, float x2, float y2, float th, int col) {
        if (outline.get()) Render2D.line(ctx, x1 - (x1 == x2 ? 0 : 0.5f), y1 - (y1 == y2 ? 0 : 0.5f), x2 + (x1 == x2 ? 0 : 0.5f), y2 + (y1 == y2 ? 0 : 0.5f), th + 1f, 0x90000000);
        Render2D.line(ctx, x1, y1, x2, y2, th, col);
    }

    private void ring(DrawContext ctx, float cx, float cy, float r, float part, float th, int col) {
        int seg = 40;
        int n = Math.max(1, Math.round(seg * part));
        for (int i = 0; i < n; i++) {
            double a1 = -Math.PI / 2 + i / (double) seg * Math.PI * 2, a2 = -Math.PI / 2 + (i + 1) / (double) seg * Math.PI * 2;
            Render2D.line(ctx, cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, cx + (float) Math.cos(a2) * r, cy + (float) Math.sin(a2) * r, th, col);
        }
    }

    @Override public String getInfo() { return style.get(); }
}
