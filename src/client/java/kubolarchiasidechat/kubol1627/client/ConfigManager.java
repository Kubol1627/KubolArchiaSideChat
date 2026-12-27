package kubolarchiasidechat.kubol1627.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("kubolarchiasidechat.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static JsonObject root = new JsonObject();

    private static final String DEFAULT_CONFIG = """
            {
              "global": {
                "enabled": true,
                "soundsEnabled": true,
                "kubolAutoFilters": true,
                "theme": "MEGAHACK",
                "opacity": 88,
                "maxCards": 7,
                "showProgressBar": true,
                "soundPitch": 125,
                "menuKey": 344,
                "hudWatermark": true,
                "hudFps": true,
                "hudCps": true,
                "hudCoords": true,
                "hudPing": true,
                "hudClock": false,
                "hudOnline": false,
                "hudBps": false,
                "hudItemDurability": true,
                "hudSessionTime": false,
                "hudKeystrokes": true,
                "hudBiome": false,
                "hudRam": false,
                "hudServerIp": false,
                "hudArmor": false,
                "utilStreamerMode": false,
                "utilChatMentions": true,
                "utilBorderFlash": true,
                "utilAutoGG": false,
                "activeProfile": "kubolarchia",
                "ytApiKey": "",
                "ytVideoId": ""
              },
              "keybinds": {},
              "profiles": {
                "kubolarchia": {
                  "hud": {
                    "position": "RIGHT",
                    "offsetX": 10,
                    "offsetY": 36,
                    "maxWidth": 240,
                    "gap": 5
                  }
                }
              },
              "filters": {
                "kubolarchia": [
                  { "type": "contains", "pattern": "[AutoSell]", "colorHex": "#00F5D4", "durationSec": 6, "priority": 10, "hideFromMainChat": true },
                  { "type": "contains", "pattern": "[Sklep]", "colorHex": "#00F5D4", "durationSec": 7, "priority": 15, "hideFromMainChat": false },
                  { "type": "contains", "pattern": "[Skrzynki]", "colorHex": "#FFD166", "durationSec": 8, "priority": 20, "hideFromMainChat": false },
                  { "type": "contains", "pattern": "w walce", "colorHex": "#FF4D6D", "durationSec": 8, "priority": 30, "hideFromMainChat": false }
                ]
              }
            }
            """;

    public static void load() {
        try {
            if (!Files.exists(CONFIG_PATH)) {
                Files.createDirectories(CONFIG_PATH.getParent());
                try (InputStream in = ConfigManager.class.getResourceAsStream(
                        "/assets/kubolarchiasidechat/kubolarchiasidechat.json")) {
                    if (in != null) {
                        Files.copy(in, CONFIG_PATH);
                    } else {
                        Files.writeString(CONFIG_PATH, DEFAULT_CONFIG, StandardCharsets.UTF_8);
                    }
                }
            }
            if (Files.exists(CONFIG_PATH)) {
                String json = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
                root = JsonParser.parseString(json).getAsJsonObject();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static JsonObject getRoot() { return root; }

    public static JsonObject getGlobal() {
        if (!root.has("global") || !root.get("global").isJsonObject()) {
            root.add("global", new JsonObject());
        }
        return root.getAsJsonObject("global");
    }

    public static JsonObject getKeybinds() {
        if (!root.has("keybinds") || !root.get("keybinds").isJsonObject()) {
            root.add("keybinds", new JsonObject());
        }
        return root.getAsJsonObject("keybinds");
    }

    public static int getKeybind(String actionId) {
        if (actionId == null) return -1;
        JsonObject kb = getKeybinds();
        return kb.has(actionId) ? kb.get(actionId).getAsInt() : -1;
    }

    public static void setKeybind(String actionId, int keyCode) {
        if (actionId == null) return;
        getKeybinds().addProperty(actionId, keyCode);
        save();
    }

    public static void removeKeybind(String actionId) {
        if (actionId == null) return;
        getKeybinds().remove(actionId);
        save();
    }

    public static boolean getBool(String key, boolean def) {
        JsonObject g = getGlobal();
        return g.has(key) ? g.get(key).getAsBoolean() : def;
    }

    public static void setBool(String key, boolean val) {
        getGlobal().addProperty(key, val);
        save();
    }

    public static int getInt(String key, int def) {
        JsonObject g = getGlobal();
        return g.has(key) ? g.get(key).getAsInt() : def;
    }

    public static void setInt(String key, int val) {
        getGlobal().addProperty(key, val);
        save();
    }

    public static float getWidgetScale(String id) {
        JsonObject g = getGlobal();
        String k = "w_" + id + "_s";
        return g.has(k) ? Math.max(0.5f, Math.min(2.0f, g.get(k).getAsFloat())) : 1.0f;
    }

    public static void changeWidgetScale(String id, float delta) {
        float cur = getWidgetScale(id);
        float next = Math.round(Math.max(0.5f, Math.min(2.0f, cur + delta)) * 10.0f) / 10.0f;
        getGlobal().addProperty("w_" + id + "_s", next);
        save();
    }

    public static void setWidgetPos(String id, int x, int y) {
        JsonObject g = getGlobal();
        g.addProperty("w_" + id + "_x", x);
        g.addProperty("w_" + id + "_y", y);
    }

    public static int getWidgetX(String id, int def) { return getInt("w_" + id + "_x", def); }
    public static int getWidgetY(String id, int def) { return getInt("w_" + id + "_y", def); }

    public static void resetWidgetPositions() {
        String[] ids = {"wm", "stats", "extra", "coords", "dur", "keys", "biome", "ram", "ip", "armor"};
        int y = 115;
        for (String id : ids) {
            setWidgetPos(id, 8, y);
            getGlobal().addProperty("w_" + id + "_s", 1.0f);
            y += id.equals("keys") ? 72 : 18;
        }
        save();
    }

    public static String getKeyName(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RSHIFT";
        if (keyCode == GLFW.GLFW_KEY_LEFT_SHIFT) return "LSHIFT";
        if (keyCode == GLFW.GLFW_KEY_RIGHT_CONTROL) return "RCTRL";
        if (keyCode == GLFW.GLFW_KEY_LEFT_CONTROL) return "LCTRL";
        if (keyCode == GLFW.GLFW_KEY_RIGHT_ALT) return "RALT";
        if (keyCode == GLFW.GLFW_KEY_LEFT_ALT) return "LALT";
        if (keyCode == GLFW.GLFW_KEY_TAB) return "TAB";
        if (keyCode == GLFW.GLFW_KEY_INSERT) return "INS";
        if (keyCode == GLFW.GLFW_KEY_HOME) return "HOME";
        if (keyCode == GLFW.GLFW_KEY_DELETE) return "DEL";
        if (keyCode >= GLFW.GLFW_KEY_F1 && keyCode <= GLFW.GLFW_KEY_F12) {
            return "F" + (keyCode - GLFW.GLFW_KEY_F1 + 1);
        }
        String name = GLFW.glfwGetKeyName(keyCode, 0);
        return name != null ? name.toUpperCase() : ("K" + keyCode);
    }

    public static boolean isEnabled() { return getBool("enabled", true); }
    public static boolean isSoundsEnabled() { return getBool("soundsEnabled", true); }
    public static boolean isKubolAutoFilters() { return getBool("kubolAutoFilters", true); }

    public static String getTheme() {
        JsonObject g = getGlobal();
        return g.has("theme") ? g.get("theme").getAsString() : "MEGAHACK";
    }

    public static void cycleTheme() {
        String[] themes = {"MEGAHACK", "CYAN", "CRIMSON", "MATRIX", "GOLD", "NEON_PINK", "OCEAN", "RGB"};
        String cur = getTheme();
        int idx = 0;
        for (int i = 0; i < themes.length; i++) {
            if (themes[i].equalsIgnoreCase(cur)) {
                idx = (i + 1) % themes.length;
                break;
            }
        }
        getGlobal().addProperty("theme", themes[idx]);
        save();
    }

    public static int getThemeAccentRgb() {
        String t = getTheme();
        if ("RGB".equalsIgnoreCase(t)) {
            float hue = (System.currentTimeMillis() % 3500L) / 3500.0f;
            return Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0x00FFFFFF;
        }
        if ("CYAN".equalsIgnoreCase(t)) return 0x00F5D4;
        if ("CRIMSON".equalsIgnoreCase(t)) return 0xFF4D6D;
        if ("MATRIX".equalsIgnoreCase(t)) return 0x06D6A0;
        if ("GOLD".equalsIgnoreCase(t)) return 0xFFD166;
        if ("NEON_PINK".equalsIgnoreCase(t)) return 0xFF2A85;
        if ("OCEAN".equalsIgnoreCase(t)) return 0x3A86FF;
        return 0xB84DFF;
    }

    public static int getOpacityPercent() { return getInt("opacity", 88); }

    public static void cycleOpacity() {
        int cur = getOpacityPercent();
        setInt("opacity", cur >= 95 ? 45 : cur + 10);
    }

    public static String getYtApiKey() {
        JsonObject g = getGlobal();
        return g.has("ytApiKey") ? g.get("ytApiKey").getAsString() : "";
    }

    public static String getYtVideoId() {
        JsonObject g = getGlobal();
        return g.has("ytVideoId") ? g.get("ytVideoId").getAsString() : "";
    }

    public static void setYtCredentials(String apiKey, String videoId) {
        JsonObject g = getGlobal();
        g.addProperty("ytApiKey", apiKey);
        g.addProperty("ytVideoId", videoId);
        save();
    }

    public static String getActiveProfileName() {
        JsonObject g = getGlobal();
        return g.has("activeProfile") ? g.get("activeProfile").getAsString() : "kubolarchia";
    }

    public static JsonObject getActiveProfile() {
        String active = getActiveProfileName();
        if (!root.has("profiles") || !root.get("profiles").isJsonObject()) {
            root.add("profiles", new JsonObject());
        }
        JsonObject profiles = root.getAsJsonObject("profiles");
        if (!profiles.has(active) || !profiles.get(active).isJsonObject()) {
            profiles.add(active, new JsonObject());
        }
        return profiles.getAsJsonObject(active);
    }

    public static JsonObject getHudConfig() {
        JsonObject profile = getActiveProfile();
        if (!profile.has("hud") || !profile.get("hud").isJsonObject()) {
            profile.add("hud", new JsonObject());
        }
        return profile.getAsJsonObject("hud");
    }

    public static JsonArray getFiltersArray() {
        String active = getActiveProfileName();
        if (!root.has("filters") || !root.get("filters").isJsonObject()) {
            root.add("filters", new JsonObject());
        }
        JsonObject filters = root.getAsJsonObject("filters");
        if (!filters.has(active) || !filters.get(active).isJsonArray()) {
            filters.add(active, new JsonArray());
        }
        return filters.getAsJsonArray(active);
    }

    public static void addFilter(String pattern, String colorHex, boolean hideFromMainChat) {
        JsonObject rule = new JsonObject();
        rule.addProperty("type", "contains");
        rule.addProperty("pattern", pattern);
        rule.addProperty("colorHex", colorHex);
        rule.addProperty("durationSec", 8);
        rule.addProperty("priority", 50);
        rule.addProperty("hideFromMainChat", hideFromMainChat);
        getFiltersArray().add(rule);
        save();
    }

    public static void removeFilter(int index) {
        JsonArray arr = getFiltersArray();
        if (index >= 0 && index < arr.size()) {
            arr.remove(index);
            save();
        }
    }

    public static int parseHexColor(String hex, int fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        try {
            String clean = hex.startsWith("#") ? hex.substring(1) : hex;
            if (clean.length() == 6) {
                return (int) (0xFF000000L | Long.parseLong(clean, 16));
            } else if (clean.length() == 8) {
                return (int) Long.parseLong(clean, 16);
            }
        } catch (Exception ignored) {}
        return fallback;
    }
}
