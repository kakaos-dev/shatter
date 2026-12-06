package dev.shatter.module;

public enum Category {
    COMBAT("Combat"),
    MACE("Mace"),
    MOVEMENT("Movement"),
    AUTOMATION("Automation"),
    PLAYER("Player"),
    RENDER("Render"),
    WORLD("World"),
    MISC("Misc"),
    CLIENT("Client");

    public final String title;

    Category(String title) { this.title = title; }
}
