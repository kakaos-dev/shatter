package dev.shatter.hud;

import com.google.gson.JsonObject;
import dev.shatter.setting.BoolSetting;
import net.minecraft.client.gui.DrawContext;

/**
 * One movable piece of the HUD. Position = anchor (0 = left/top, 0.5 = center, 1 = right/bottom)
 * + offset, so elements stay in the same corner on every screen size.
 */
public abstract class HudElement {
    public final String id;
    public final String name;
    public final BoolSetting enabled;
    private final float defAx, defAy, defOx, defOy;
    public float ax, ay, ox, oy;
    /** Size from the last frame (used for positioning and the editor). */
    public float w = 40, h = 12;
    public float x, y;

    protected HudElement(String id, String name, BoolSetting enabled, float ax, float ay, float ox, float oy) {
        this.id = id;
        this.name = name;
        this.enabled = enabled;
        this.defAx = ax; this.defAy = ay; this.defOx = ox; this.defOy = oy;
        reset();
    }

    public void reset() { ax = defAx; ay = defAy; ox = defOx; oy = defOy; }

    /** Screen position of the top-left corner. */
    public void computePos(float sw, float sh) {
        x = ax * sw - ax * w + ox;
        y = ay * sh - ay * h + oy;
        x = Math.max(0, Math.min(x, sw - w));
        y = Math.max(0, Math.min(y, sh - h));
    }

    /** Called by the editor after dragging the element to (nx, ny). */
    public void moveTo(float nx, float ny, float sw, float sh) {
        float cx = nx + w / 2, cy = ny + h / 2;
        ax = cx < sw / 3 ? 0 : cx > sw * 2 / 3 ? 1 : 0.5f;
        ay = cy < sh / 3 ? 0 : cy > sh * 2 / 3 ? 1 : 0.5f;
        ox = nx - (ax * sw - ax * w);
        oy = ny - (ay * sh - ay * h);
    }

    /** Right-aligned content when the element sits on the right side. */
    public boolean rightSide() { return ax > 0.75f; }
    public boolean bottomSide() { return ay > 0.75f; }

    /** Draw at x,y. Return {width, height}. preview = draw sample data (editor). */
    public abstract float[] render(DrawContext ctx, float x, float y, boolean preview);

    /** Is there something to show right now? (target HUD without target -> no) */
    public boolean hasContent() { return true; }

    public JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("ax", ax); o.addProperty("ay", ay); o.addProperty("ox", ox); o.addProperty("oy", oy);
        return o;
    }

    public void load(JsonObject o) {
        try {
            float nax = o.get("ax").getAsFloat(), nay = o.get("ay").getAsFloat();
            if (nax < 0 || nax > 1 || nay < 0 || nay > 1) return;
            ax = nax; ay = nay;
            ox = Math.max(-4000, Math.min(4000, o.get("ox").getAsFloat()));
            oy = Math.max(-4000, Math.min(4000, o.get("oy").getAsFloat()));
        } catch (RuntimeException ignored) {
        }
    }
}
