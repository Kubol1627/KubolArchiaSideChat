package kubolarchiasidechat.kubol1627.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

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
                "theme": "CYAN",
                "opacity": 85,
                "activeProfile": "kubolarchia",
                "ytApiKey": "",
                "ytVideoId": ""
              },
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
                  { "type": "contains", "pattern": "[Kasyno]", "colorHex": "#FF9F1C", "durationSec": 8, "priority": 20, "hideFromMainChat": false },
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

    public static JsonObject getRoot() {
        return root;
    }

    public static JsonObject getGlobal() {
        if (!root.has("global") || !root.get("global").isJsonObject()) {
            root.add("global", new JsonObject());
        }
        return root.getAsJsonObject("global");
    }

    public static boolean isEnabled() {
        JsonObject g = getGlobal();
        return !g.has("enabled") || g.get("enabled").getAsBoolean();
    }

    public static void setEnabled(boolean val) {
        getGlobal().addProperty("enabled", val);
        save();
    }

    public static boolean isSoundsEnabled() {
        JsonObject g = getGlobal();
        return !g.has("soundsEnabled") || g.get("soundsEnabled").getAsBoolean();
    }

    public static void setSoundsEnabled(boolean val) {
        getGlobal().addProperty("soundsEnabled", val);
        save();
    }

    public static boolean isKubolAutoFilters() {
        JsonObject g = getGlobal();
        return !g.has("kubolAutoFilters") || g.get("kubolAutoFilters").getAsBoolean();
    }

    public static void setKubolAutoFilters(boolean val) {
        getGlobal().addProperty("kubolAutoFilters", val);
        save();
    }

    public static String getTheme() {
        JsonObject g = getGlobal();
        return g.has("theme") ? g.get("theme").getAsString() : "CYAN";
    }

    public static void cycleTheme() {
        String[] themes = {"CYAN", "PURPLE", "CRIMSON", "MATRIX", "RGB"};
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
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0x00FFFFFF;
        }
        if ("PURPLE".equalsIgnoreCase(t)) return 0xC77DFF;
        if ("CRIMSON".equalsIgnoreCase(t)) return 0xFF4D6D;
        if ("MATRIX".equalsIgnoreCase(t)) return 0x06D6A0;
        return 0x00F5D4;
    }

    public static int getOpacityPercent() {
        JsonObject g = getGlobal();
        return g.has("opacity") ? g.get("opacity").getAsInt() : 85;
    }

    public static void cycleOpacity() {
        int cur = getOpacityPercent();
        int next = cur >= 95 ? 55 : cur + 10;
        getGlobal().addProperty("opacity", next);
        save();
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

    public static JsonObject getActiveProfile() {
        String active = "kubolarchia";
        JsonObject g = getGlobal();
        if (g.has("activeProfile")) {
            active = g.get("activeProfile").getAsString();
        }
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
