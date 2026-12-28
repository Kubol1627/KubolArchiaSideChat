package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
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

        // Custom Main Menu + przycisk Kubol Panel w Opcjach + Streamer Mode
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                client.setScreen(new KubolMainMenuScreen());
                return;
            }

            if (screen instanceof OptionsScreen) {
                Screens.getButtons(screen).add(Button.builder(
                        Component.literal("§d§lKubol Panel"),
                        btn -> client.setScreen(new AdminPanelScreen(screen))
                ).bounds(8, 6, 98, 20).build());
            }

            if (screen instanceof ChatScreen) {
                ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, tickDelta) -> {
                    if (!ConfigManager.getBool("utilStreamerMode", false)) return;
                    for (GuiEventListener child : s.children()) {
                        if (child instanceof EditBox box) {
                            String masked = maskAuthCommand(box.getValue());
                            if (masked != null) {
                                int x = box.getX() - 2;
                                int y = box.getY() - 2;
                                int w = box.getWidth() + 4;
                                int h = box.getHeight() + 2;
                                ctx.fill(x, y, x + w, y + h, 0xFF0B0F1E);
                                ctx.drawString(client.font, masked, box.getX(), box.getY(), 0xFFFFFFFF, true);
                                String tag = "§d[STREAMER MODE]";
                                int tw = client.font.width(tag);
                                ctx.drawString(client.font, tag, x + w - tw - 4, box.getY(), 0xFFFFFFFF, true);
                            }
                            break;
                        }
                    }
                });
            }
        });

        // Remastered UI: animacje pauzy, opcji + nowy uklad Multiplayer
        KubolRemasteredUI.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = GLFW.glfwGetCurrentContext();
            if (window == 0L) return;

            int menuKey = ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT);
            boolean menuPressed = GLFW.glfwGetKey(window, menuKey) == GLFW.GLFW_PRESS;
            if (menuPressed && !menuKeyDown) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new AdminPanelScreen(null));
                } else if (client.screen instanceof KubolMainMenuScreen || client.screen instanceof OptionsScreen) {
                    client.setScreen(new AdminPanelScreen(client.screen));
                }
            }
            menuKeyDown = menuPressed;

            // Obsluga makr / keybindow (tylko w grze)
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

    private static String maskAuthCommand(String val) {
        if (val == null || val.isEmpty()) return null;
        String low = val.toLowerCase();
        String[] prefixes = {"/login ", "/l ", "/zaloguj ", "/register ", "/reg ", "/zarejestruj "};
        for (String p : prefixes) {
            if (low.startsWith(p)) {
                String cmdPart = val.substring(0, p.length());
                String secret = val.substring(p.length());
                StringBuilder sb = new StringBuilder(cmdPart);
                for (int i = 0; i < secret.length(); i++) {
                    char c = secret.charAt(i);
                    sb.append(c == ' ' ? ' ' : '*');
                }
                return sb.toString();
            }
        }
        return null;
    }
}
