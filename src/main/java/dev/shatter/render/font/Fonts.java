package dev.shatter.render.font;

/** All fonts SHATTER uses. Inter (UI) and Cinzel (logo) - both SIL Open Font License. */
public final class Fonts {
    public static final ShatterFont BODY = new ShatterFont("inter-medium.ttf", 9.5f, false);
    public static final ShatterFont BOLD = new ShatterFont("inter-bold.ttf", 9.5f, false);
    public static final ShatterFont SMALL = new ShatterFont("inter-medium.ttf", 8f, false);
    public static final ShatterFont TITLE = new ShatterFont("inter-bold.ttf", 12f, true);
    public static final ShatterFont MENU = new ShatterFont("inter-bold.ttf", 26f, true);
    public static final ShatterFont LOGO = new ShatterFont("cinzel-bold.ttf", 15f, true);
    /** Crisp brand word for the HUD / ClickGUI ("SHATTER"). */
    public static final ShatterFont BRAND = new ShatterFont("inter-bold.ttf", 11f, true);
    public static final ShatterFont LOGO_BIG = new ShatterFont("cinzel-bold.ttf", 26f, true);

    private Fonts() {}
}
