package dev.shatter.config;

import com.google.gson.*;
import dev.shatter.Shatter;
import dev.shatter.module.Module;
import dev.shatter.setting.Setting;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Saves / loads configs as JSON in .minecraft/shatter/configs.
 * Configs only ever contain plain values (numbers, true/false, modes, colors) - never code.
 * Everything that is read is validated; unknown modules / settings are ignored.
 */
public class ConfigManager {
    public static final String CODE_PREFIX = "SHATTER-";
    private static final int FORMAT_VERSION = 1;
    private static final int MAX_CODE_JSON_BYTES = 256 * 1024;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path root;
    private final Path configDir;
    private final Path clientFile;

    private String current = "default";
    private boolean customMainMenu = true;
    private JsonObject guiState = new JsonObject();

    private boolean dirty;
    private long lastSave;

    public ConfigManager(Path gameDir) {
        this.root = gameDir.resolve("shatter");
        this.configDir = root.resolve("configs");
        this.clientFile = root.resolve("client.json");
    }

    // ------------------------------------------------------------------ lifecycle

    public void init() {
        try {
            Files.createDirectories(configDir);
        } catch (IOException e) {
            Shatter.LOGGER.error("[SHATTER] Could not create config folder", e);
        }
        loadClientFile();
        if (!exists(current)) {
            current = "default";
            saveConfig(current);
        } else {
            loadConfig(current);
        }
        dirty = false;
    }

    public void markDirty() { dirty = true; }

    /** Auto-save at most every 3 seconds, only when something changed. */
    public void tick() {
        if (dirty && System.currentTimeMillis() - lastSave > 3000) saveAll();
    }

    public void saveAll() {
        saveConfig(current);
        saveClientFile();
        dirty = false;
        lastSave = System.currentTimeMillis();
    }

    // ------------------------------------------------------------------ client.json (not shared)

    private void loadClientFile() {
        JsonObject o = readJson(clientFile);
        if (o == null) return;
        if (o.has("currentConfig") && o.get("currentConfig").isJsonPrimitive()) {
            String c = sanitize(o.get("currentConfig").getAsString());
            if (!c.isEmpty()) current = c;
        }
        if (o.has("customMainMenu") && o.get("customMainMenu").isJsonPrimitive()) customMainMenu = o.get("customMainMenu").getAsBoolean();
        if (o.has("gui") && o.get("gui").isJsonObject()) guiState = o.getAsJsonObject("gui");
        if (o.has("hud") && o.get("hud").isJsonObject()) hud().load(o.getAsJsonObject("hud"));
    }

    private void saveClientFile() {
        JsonObject o = new JsonObject();
        o.addProperty("currentConfig", current);
        o.addProperty("customMainMenu", customMainMenu);
        o.add("gui", guiState);
        o.add("hud", hud().save());
        writeJson(clientFile, o);
    }

    private static dev.shatter.hud.HudRenderer hud() {
        return Shatter.modules().get(dev.shatter.modules.client.HudModule.class).renderer;
    }

    public void saveClient() { saveClientFile(); }

    public boolean isCustomMainMenu() { return customMainMenu; }

    public void setCustomMainMenu(boolean v) {
        customMainMenu = v;
        saveClientFile();
    }

    public JsonObject getGuiState() { return guiState; }

    // ------------------------------------------------------------------ configs

    public String getCurrent() { return current; }

    public List<String> list() {
        List<String> names = new ArrayList<>();
        try (Stream<Path> s = Files.list(configDir)) {
            s.forEach(p -> {
                String f = p.getFileName().toString();
                if (f.endsWith(".json")) names.add(f.substring(0, f.length() - 5));
            });
        } catch (IOException ignored) {
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public boolean exists(String name) { return Files.isRegularFile(file(name)); }

    public boolean saveConfig(String name) {
        name = sanitize(name);
        if (name.isEmpty()) return false;
        return writeJson(file(name), toJson(true));
    }

    public boolean loadConfig(String name) {
        name = sanitize(name);
        JsonObject o = readJson(file(name));
        if (o == null) return false;
        applyJson(o, true);
        current = name;
        saveClientFile();
        return true;
    }

    /** Saves the current settings under a new name and switches to it. */
    public boolean create(String name) {
        name = sanitize(name);
        if (name.isEmpty() || exists(name)) return false;
        saveConfig(current);
        current = name;
        boolean ok = saveConfig(name);
        saveClientFile();
        return ok;
    }

    public boolean rename(String from, String to) {
        from = sanitize(from);
        to = sanitize(to);
        if (to.isEmpty() || !exists(from) || exists(to)) return false;
        try {
            Files.move(file(from), file(to));
        } catch (IOException e) {
            return false;
        }
        if (current.equals(from)) current = to;
        saveClientFile();
        return true;
    }

    public boolean delete(String name) {
        name = sanitize(name);
        if (name.equals(current)) return false; // never delete the active config
        try {
            return Files.deleteIfExists(file(name));
        } catch (IOException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ share codes

    /** Short code for Discord: SHATTER-<base64(deflate(json))>. Keybinds are not included. */
    public String exportCode() {
        byte[] json = new Gson().toJson(toJson(false)).getBytes(StandardCharsets.UTF_8);
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        d.setInput(json);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return CODE_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    /** Imports a code into a new config. Returns the new config name, or null if the code is invalid. */
    public String importCode(String code) {
        if (code == null) return null;
        code = code.trim();
        if (!code.startsWith(CODE_PREFIX)) return null;
        try {
            byte[] data = Base64.getUrlDecoder().decode(code.substring(CODE_PREFIX.length()));
            Inflater inf = new Inflater();
            inf.setInput(data);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            while (!inf.finished()) {
                int n = inf.inflate(buf);
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                out.write(buf, 0, n);
                if (out.size() > MAX_CODE_JSON_BYTES) { inf.end(); return null; } // zip-bomb guard
            }
            inf.end();
            JsonElement el = JsonParser.parseString(out.toString(StandardCharsets.UTF_8));
            if (!el.isJsonObject()) return null;
            JsonObject o = el.getAsJsonObject();
            if (!o.has("modules") || !o.get("modules").isJsonObject()) return null;
            saveConfig(current);
            applyJson(o, false);
            String name = uniqueName(o.has("name") && o.get("name").isJsonPrimitive() ? o.get("name").getAsString() : "imported");
            current = name;
            saveConfig(name);
            saveClientFile();
            return name;
        } catch (IllegalArgumentException | DataFormatException | JsonParseException | IllegalStateException e) {
            return null;
        }
    }

    public String uniqueName(String base) {
        base = sanitize(base);
        if (base.isEmpty()) base = "config";
        if (!exists(base)) return base;
        for (int i = 2; i < 1000; i++) {
            String n = sanitize(base.length() > 20 ? base.substring(0, 20) : base) + "-" + i;
            if (!exists(n)) return n;
        }
        return "config-" + System.currentTimeMillis();
    }

    // ------------------------------------------------------------------ JSON <-> modules

    private JsonObject toJson(boolean withBinds) {
        JsonObject root = new JsonObject();
        root.addProperty("version", FORMAT_VERSION);
        root.addProperty("name", current);
        JsonObject mods = new JsonObject();
        for (Module m : Shatter.modules().getModules()) {
            JsonObject mo = new JsonObject();
            if (m.isToggleable()) mo.addProperty("enabled", m.isEnabled());
            if (withBinds) mo.addProperty("bind", m.getBind());
            JsonObject so = new JsonObject();
            for (Setting<?> s : m.getSettings()) { JsonElement j = s.toJson(); if (j != null) so.add(s.name, j); }
            mo.add("settings", so);
            mods.add(m.name, mo);
        }
        root.add("modules", mods);
        return root;
    }

    private void applyJson(JsonObject root, boolean withBinds) {
        if (!root.has("modules") || !root.get("modules").isJsonObject()) return;
        JsonObject mods = root.getAsJsonObject("modules");
        boolean inGame = Shatter.mc() != null && Shatter.mc().player != null;
        for (Map.Entry<String, JsonElement> e : mods.entrySet()) {
            Module m = Shatter.modules().get(e.getKey());
            if (m == null || !e.getValue().isJsonObject()) continue; // unknown module -> ignore
            JsonObject mo = e.getValue().getAsJsonObject();
            if (mo.has("settings") && mo.get("settings").isJsonObject()) {
                for (Map.Entry<String, JsonElement> se : mo.getAsJsonObject("settings").entrySet()) {
                    Setting<?> s = m.getSetting(se.getKey());
                    if (s != null) s.fromJson(se.getValue()); // unknown setting -> ignore
                }
            }
            if (withBinds && mo.has("bind") && mo.get("bind").isJsonPrimitive() && mo.get("bind").getAsJsonPrimitive().isNumber()) {
                int key = mo.get("bind").getAsInt();
                if (key >= -1 && key <= 512) m.setBind(key);
            }
            if (m.isToggleable() && mo.has("enabled") && mo.get("enabled").isJsonPrimitive() && mo.get("enabled").getAsJsonPrimitive().isBoolean()) {
                boolean en = mo.get("enabled").getAsBoolean();
                if (inGame) m.setEnabled(en); else m.setEnabledSilently(en);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private Path file(String name) { return configDir.resolve(sanitize(name) + ".json"); }

    /** Only letters, numbers, - and _ ; max 24 chars. Prevents paths like ../../ */
    public static String sanitize(String name) {
        if (name == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : name.trim().toCharArray()) {
            if (Character.isLetterOrDigit(c) && c < 128 || c == '-' || c == '_') sb.append(c);
            else if (c == ' ') sb.append('_');
            if (sb.length() >= 24) break;
        }
        return sb.toString();
    }

    private static JsonObject readJson(Path p) {
        if (!Files.isRegularFile(p)) return null;
        try {
            JsonElement el = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8));
            return el.isJsonObject() ? el.getAsJsonObject() : null;
        } catch (IOException | JsonParseException e) {
            Shatter.LOGGER.warn("[SHATTER] Could not read " + p.getFileName() + ": " + e.getMessage());
            return null;
        }
    }

    private static boolean writeJson(Path p, JsonObject o) {
        try {
            Files.createDirectories(p.getParent());
            Path tmp = p.resolveSibling(p.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(o), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            Shatter.LOGGER.error("[SHATTER] Could not save " + p.getFileName(), e);
            return false;
        }
    }
}
