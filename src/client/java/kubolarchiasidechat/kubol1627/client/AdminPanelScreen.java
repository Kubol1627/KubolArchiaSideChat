package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AdminPanelScreen extends Screen {
    public AdminPanelScreen() {
        super(Component.literal("KubolArchia SideChat — Panel"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 70;
        int w = 210;
        int h = 20;

        this.addRenderableWidget(Button.builder(
                Component.literal("SideChat HUD: " + (ConfigManager.isEnabled() ? "ON" : "OFF")),
                btn -> {
                    boolean next = !ConfigManager.isEnabled();
                    ConfigManager.setEnabled(next);
                    btn.setMessage(Component.literal("SideChat HUD: " + (next ? "ON" : "OFF")));
                }
        ).bounds(cx - w / 2, y, w, h).build());

        y += 26;
        String currentPos = getPos();
        this.addRenderableWidget(Button.builder(
                Component.literal("Strona ekranu: " + currentPos),
                btn -> {
                    String next = "LEFT".equalsIgnoreCase(getPos()) ? "RIGHT" : "LEFT";
                    ConfigManager.getHudConfig().addProperty("position", next);
                    ConfigManager.save();
                    btn.setMessage(Component.literal("Strona ekranu: " + next));
                }
        ).bounds(cx - w / 2, y, w, h).build());

        y += 26;
        this.addRenderableWidget(Button.builder(
                Component.literal("Dźwięki: " + (ConfigManager.isSoundsEnabled() ? "ON" : "OFF")),
                btn -> {
                    boolean next = !ConfigManager.isSoundsEnabled();
                    ConfigManager.setSoundsEnabled(next);
                    btn.setMessage(Component.literal("Dźwięki: " + (next ? "ON" : "OFF")));
                }
        ).bounds(cx - w / 2, y, w, h).build());

        y += 26;
        this.addRenderableWidget(Button.builder(
                Component.literal("Testowa Karta"),
                btn -> SideChatHud.addCard(
                        Component.literal("§b[KubolArchia] §fPanel działa elegancko!"),
                        0xFF00F5D4,
                        6000L
                )
        ).bounds(cx - w / 2, y, w, h).build());

        y += 26;
        this.addRenderableWidget(Button.builder(
                Component.literal("Reload Config (JSON)"),
                btn -> {
                    ConfigManager.load();
                    SideChatHud.addCard(
                            Component.literal("§aPrzeładowano kubolarchiasidechat.json!"),
                            0xFF06D6A0,
                            4000L
                    );
                }
        ).bounds(cx - w / 2, y, 102, h).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Wyczyść Karty"),
                btn -> SideChatHud.clearCards()
        ).bounds(cx + 3, y, 102, h).build());

        y += 30;
        this.addRenderableWidget(Button.builder(
                Component.literal("Zamknij"),
                btn -> this.onClose()
        ).bounds(cx - w / 2, y, w, h).build());
    }

    private String getPos() {
        JsonObject hud = ConfigManager.getHudConfig();
        return hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(this.width / 2 - 120, this.height / 2 - 95, this.width / 2 + 120, this.height / 2 + 95, 0xCC0B0F1E);
        ctx.fill(this.width / 2 - 120, this.height / 2 - 95, this.width / 2 + 120, this.height / 2 - 93, 0xFF00F5D4);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 86, 0xFF00F5D4);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
