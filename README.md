# SHATTER

Anarchy & crystal PvP client for **Minecraft 1.21.11** (Fabric).

> v0.4 – early development build. Only needs **Fabric Loader** (no Fabric API required).

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.11 (or create a Fabric 1.21.11 instance in Prism Launcher).
2. Download `shatter-x.y.z.jar` from [Releases](../../releases).
3. Put it in your `mods` folder and start the game.

## Controls

| Key / action | What it does |
|---|---|
| **Right Shift** | Open the ClickGUI |
| Left click a module | Turn it on / off |
| Right click a module | Show its settings |
| Middle click a module | Set a keybind (Esc = cancel, Del = remove) |
| Right click a slider | Reset to default |
| Drag a panel header | Move the panel |
| Start typing | Search modules |

## Modules (v0.4)

- **Combat:** AutoCrystal, AutoAnchor, CrystalMacro (crystal / anchor / safe anchor / double anchor macros), AutoTotem, KillAura, Surround, AutoTrap, Offhand, Criticals
- **Mace:** AutoMace (swap + auto hit while falling)
- **Movement:** Sprint, ElytraFly, Flight, NoFall, Step, Velocity, NoSlow, Speed
- **Player:** AutoArmor, AutoEat, AutoRespawn
- **Render:** FullBright, ESP, Nametags, NoRender, Tracers, StorageESP
- **Misc:** ChatMacros, Macros, Notifier, AntiAFK, AutoReconnect, NameProtect
- **Client:** HUD, HUD Editor, ClickGUI, Interface (themes, smooth font, particles, GUI scale)

## Menus

Singleplayer, Multiplayer and Options get the SHATTER look too (Client > Interface > Menu Style).

## HUD Editor

Click **Edit HUD** in the ClickGUI. Drag elements anywhere (they snap to edges and the center),
right click to hide/show, **R** resets everything.

## Configs

Configs are saved in `.minecraft/shatter/configs`. In the ClickGUI **Configs** tab you can
save, create, rename and delete configs, and **Export** a short share code (`SHATTER-...`) to your
clipboard. Paste a code from Discord with **Import**. Codes only contain settings – never code.

## Building

```
./gradlew build
```

The jar ends up in `build/libs/`.

## Credits

- Fonts: [Inter](https://github.com/rsms/inter) and [Cinzel](https://github.com/NDISCOVER/Cinzel) – SIL Open Font License 1.1 (license files in `assets/shatter/fonts`)

- [Fabric](https://fabricmc.net/) – mod loader & toolchain

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

© SHATTER by Kakaos – All rights reserved.
