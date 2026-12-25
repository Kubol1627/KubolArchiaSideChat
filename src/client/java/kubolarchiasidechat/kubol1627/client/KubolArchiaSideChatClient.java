package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("kubolarchiasidechat.json");
    private static JsonObject root = new JsonObject();

    public static void load() {
        try {
            if (!Files.exists(CONFIG_PATH)) {
                try (InputStream in = ConfigManager.class.getResourceAsStream(
                        "/assets/kubolarchiasidechat/kubolarchiasidechat.json")) {
                    if (in != null) {
                        Files.createDirectories(CONFIG_PATH.getParent());
                        Files.copy(in, CONFIG_PATH);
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

    public static JsonObject getRoot() {
        return root;
    }

    public static JsonObject getActiveProfile() {
        String active = "kubolarchia";
        if (root.has("global") && root.getAsJsonObject("global").has("activeProfile")) {
            active = root.getAsJsonObject("global").get("activeProfile").getAsString();
        }
        if (root.has("profiles") && root.getAsJsonObject("profiles").has(active)) {
            return root.getAsJsonObject("profiles").getAsJsonObject(active);
        }
        return new JsonObject();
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
