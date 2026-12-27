package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class KubolArchiaSideChatClient implements ClientModInitializer {
    private static boolean menuKeyDown = false;
    private static final Map<Integer, Boolean> macroKeyStates = new HashMap<>();

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            return SideChatHud.handleMessage(message);
        });

        HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> SideChatHud.render(guiGraphics));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = GLFW.glfwGetCurrentContext();
            if (window == 0L) return;

            int menuKey = ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT);
            boolean menuPressed = GLFW.glfwGetKey(window, menuKey) == GLFW.GLFW_PRESS;
            if (menuPressed && !menuKeyDown) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new AdminPanelScreen());
                }
            }
            menuKeyDown = menuPressed;

            // Obsługa makr / keybindów (z bezpiecznikiem na typy!)
            if (client.player != null && client.screen == null) {
                JsonObject kbs = ConfigManager.getKeybinds();
                for (Map.Entry<String, JsonElement> entry : kbs.entrySet()) {
                    JsonElement val = entry.getValue();
                    if (val == null || !val.isJsonPrimitive() || !val.getAsJsonPrimitive().isNumber()) {
                        continue;
                    }
                    int code = val.getAsInt();
                    if (code <= 0) continue;

                    boolean down = GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
                    boolean wasDown = macroKeyStates.getOrDefault(code, false);

                    if (down && !wasDown) {
                        String id = entry.getKey();
                        if (id.startsWith("cmd:")) {
                            client.player.connection.sendCommand(id.substring(4));
                        } else if (id.startsWith("toggle:")) {
                            String cfgKey = id.substring(7);
                            boolean next = !ConfigManager.getBool(cfgKey, false);
                            ConfigManager.setBool(cfgKey, next);
                            SideChatHud.addCard(
                                    Component.literal("§d[Macro] §f" + cfgKey + ": " + (next ? "§aON" : "§cOFF")),
                                    next ? 0xFF06D6A0 : 0xFFFF4D6D,
                                    3000L
                            );
                        }
                    }
                    macroKeyStates.put(code, down);
                }
            }
        });
    }
}
