package kubolarchiasidechat.kubol1627.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class KubolArchiaSideChatClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            return SideChatHud.handleMessage(message);
        });

        HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> SideChatHud.render(guiGraphics));
    }
}
