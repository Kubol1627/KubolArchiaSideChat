package kubolarchiasidechat.kubol1627.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.lwjgl.glfw.GLFW;

public class KubolArchiaSideChatClient implements ClientModInitializer {
    private static boolean rightShiftDown = false;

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

            boolean pressed = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (pressed && !rightShiftDown) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new AdminPanelScreen());
                }
            }
            rightShiftDown = pressed;
        });
    }
}
