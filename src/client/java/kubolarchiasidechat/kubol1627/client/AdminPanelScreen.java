package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class AdminPanelScreen extends Screen {
    private static class ModTile {
        final String label;
        final String sub;
        final int accent;
        final Runnable action;

        ModTile(String label, String sub, int accent, Runnable action) {
            this.label = label;
            this.sub = sub;
            this.accent = accent;
            this.action = action;
        }
    }

    private int activeTab = 0; // 0 = ADMIN, 1 = GRACZE, 2 = SIDECHAT
    private long openTime;
    private long tabSwitchTime;
    private boolean mouseWasDown = false;
    private EditBox inputBox;

    private final List<ModTile> adminTiles = new ArrayList<>();
    private final List<ModTile> playerTiles = new ArrayList<>();
    private final List<ModTile> sideChatTiles = new ArrayList<>();

    public AdminPanelScreen() {
        super(Component.literal("KUBOLARCHIA ADMIN PANEL"));
    }

    @Override
    protected void init() {
        this.openTime = System.currentTimeMillis();
        this.tabSwitchTime = this.openTime;

        int panelW = 360;
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - 236) / 2;

        this.inputBox = new EditBox(this.font, panelX + 16, panelY + 56, panelW - 32, 18, Component.literal("Input"));
        this.inputBox.setMaxLength(120);
        this.inputBox.setHint(Component.literal("Wpisz nick gracza albo treść /alert..."));
        this.inputBox.visible = (activeTab == 1);
        this.addRenderableWidget(this.inputBox);

        rebuildTiles();
    }

    private void rebuildTiles() {
        adminTiles.clear();
        adminTiles.add(new ModTile("Panel Admina", "/adminmenu", 0xFFFF4D6D, () -> runCmd("adminmenu", true)));
        adminTiles.add(new ModTile("System Eventów", "/event", 0xFFC77DFF, () -> runCmd("event", true)));
        adminTiles.add(new ModTile("Kreator Itemów", "/itemcreator", 0xFFE0AAFF, () -> runCmd("itemcreator", true)));
        adminTiles.add(new ModTile("Menadżer Kluczy", "/klucze", 0xFFFFD166, () -> runCmd("klucze", true)));
        adminTiles.add(new ModTile("Custom Itemy", "/customitemy", 0xFF00F5D4, () -> runCmd("customitemy", true)));
        adminTiles.add(new ModTile("Troll Itemy", "/trollitemy", 0xFFFF595E, () -> runCmd("trollitemy", true)));
        adminTiles.add(new ModTile("Admin Rynek", "/rynekadmin", 0xFFFF9F1C, () -> runCmd("rynekadmin", true)));
        adminTiles.add(new ModTile("Awaria Serwera", "ON / OFF", 0xFFD90429, () -> runCmd("awariaserwera", false)));
        adminTiles.add(new ModTile("Postaw Skrzynkę", "/postawskrzynke", 0xFF9B5DE5, () -> runCmd("postawskrzynke", false)));
        adminTiles.add(new ModTile("Działka Bypass", "/dzialka admin", 0xFF06D6A0, () -> runCmd("dzialka admin", false)));
        adminTiles.add(new ModTile("Ustaw Spawn", "/setspawn", 0xFF4CC9F0, () -> runCmd("setspawn", false)));
        adminTiles.add(new ModTile("Topka na Discord", "/tophajsdc", 0xFF5865F2, () -> runCmd("tophajsdc", false)));

        playerTiles.clear();
        playerTiles.add(new ModTile("Wyślij Ogłoszenie", "/alert <tekst>", 0xFFFF4D6D, () -> runWithInput("alert ", false)));
        playerTiles.add(new ModTile("Daj +10K$", "/dajhajs <nick> 10000", 0xFF06D6A0, () -> runWithInputSuffix("dajhajs ", " 10000", false)));
        playerTiles.add(new ModTile("Troll Menu", "/troll <nick>", 0xFFFF595E, () -> runWithInput("troll ", true)));
        playerTiles.add(new ModTile("Sprawdzarka", "/sprawdzarka <nick> xray", 0xFFFFD166, () -> runWithInputSuffix("sprawdzarka ", " xray", false)));
        playerTiles.add(new ModTile("Gracz Czysty", "/czysty <nick>", 0xFF00F5D4, () -> runWithInput("czysty ", false)));
        playerTiles.add(new ModTile("Daj Klucz Legendarny", "/dajklucz <nick> Legendarny", 0xFFFFB703, () -> runWithInputSuffix("dajklucz ", " Legendarny", false)));
        playerTiles.add(new ModTile("Statystyki Gracza", "/staty <nick>", 0xFF4CC9F0, () -> runWithInput("staty ", true)));
        playerTiles.add(new ModTile("Reset Gracza", "/resetgracza <nick>", 0xFFD90429, () -> runWithInput("resetgracza ", false)));

        sideChatTiles.clear();
        sideChatTiles.add(new ModTile(
                "SideChat HUD: " + (ConfigManager.isEnabled() ? "ON" : "OFF"),
                "Włącz/wyłącz karty",
                ConfigManager.isEnabled() ? 0xFF06D6A0 : 0xFFFF4D6D,
                () -> {
                    ConfigManager.setEnabled(!ConfigManager.isEnabled());
                    rebuildTiles();
                }
        ));
        sideChatTiles.add(new ModTile(
                "Strona: " + getPos(),
                "LEFT / RIGHT",
                0xFF00F5D4,
                () -> {
                    String next = "LEFT".equalsIgnoreCase(getPos()) ? "RIGHT" : "LEFT";
                    ConfigManager.getHudConfig().addProperty("position", next);
                    ConfigManager.save();
                    rebuildTiles();
                }
        ));
        sideChatTiles.add(new ModTile(
                "Dźwięki: " + (ConfigManager.isSoundsEnabled() ? "ON" : "OFF"),
                "Ping przy karcie",
                ConfigManager.isSoundsEnabled() ? 0xFF06D6A0 : 0xFFFF4D6D,
                () -> {
                    ConfigManager.setSoundsEnabled(!ConfigManager.isSoundsEnabled());
                    rebuildTiles();
                }
        ));
        sideChatTiles.add(new ModTile(
                "Testowa Karta",
                "Podgląd animacji",
                0xFFC77DFF,
                () -> SideChatHud.addCard(Component.literal("§d[KubolArchia] §fMod śmiga elegancko!"), 0xFFC77DFF, 6000L)
        ));
        sideChatTiles.add(new ModTile(
                "Reload JSON",
                "Odśwież filtry",
                0xFFFFD166,
                () -> {
                    ConfigManager.load();
                    SideChatHud.addCard(Component.literal("§aPrzeładowano kubolarchiasidechat.json!"), 0xFF06D6A0, 4000L);
                }
        ));
        sideChatTiles.add(new ModTile(
                "Wyczyść Karty",
                "Usuń wszystkie z HUD",
                0xFFFF595E,
                SideChatHud::clearCards
        ));
    }

    private void runCmd(String cmd, boolean closeAfter) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.connection.sendCommand(cmd);
        }
        if (closeAfter) {
            this.onClose();
        }
    }

    private void runWithInput(String prefix, boolean closeAfter) {
        String val = this.inputBox != null ? this.inputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cNajpierw wpisz nick lub tekst w polu u góry!"), 0xFFFF4D6D, 4000L);
            return;
        }
        runCmd(prefix + val, closeAfter);
    }

    private void runWithInputSuffix(String prefix, String suffix, boolean closeAfter) {
        String val = this.inputBox != null ? this.inputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cNajpierw wpisz nick gracza w polu u góry!"), 0xFFFF4D6D, 4000L);
            return;
        }
        runCmd(prefix + val + suffix, closeAfter);
    }

    private String getPos() {
        JsonObject hud = ConfigManager.getHudConfig();
        return hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.7F, 0.25F)
        );
    }

    private int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float openT = Math.min(1.0f, (now - openTime) / 260.0f);
        float ease = 1.0f - (float) Math.pow(1.0f - openT, 3);
        float tabT = Math.min(1.0f, (now - tabSwitchTime) / 180.0f);
        float tabEase = 1.0f - (float) Math.pow(1.0f - tabT, 3);

        // Ciemne tło za panelem (płynny fade)
        ctx.fill(0, 0, this.width, this.height, withAlpha(0x05070E, 0.62f * ease));

        int panelW = 360;
        int panelH = 236;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + (int) ((1.0f - ease) * 28);

        // Główna ramka panelu (glassmorphism)
        ctx.fill(px - 1, py - 1, px + panelW + 1, py + panelH + 1, withAlpha(0x2B3354, 0.9f * ease));
        ctx.fill(px, py, px + panelW, py + panelH, withAlpha(0x0B0F1E, 0.92f * ease));

        // Animowany neonowy pasek u góry
        double pulse = (Math.sin(now / 320.0) + 1.0) * 0.5;
        int topColor = pulse > 0.5 ? 0x00F5D4 : 0xC77DFF;
        ctx.fill(px, py, px + panelW, py + 2, withAlpha(topColor, ease));

        // Nagłówek
        ctx.drawString(this.font, "§d§lKUBOLARCHIA §8| §fADMIN MOD", px + 14, py + 11, withAlpha(0xFFFFFF, ease), true);

        // Obsługa kliknięć myszy (100% niezależna od wersji Screen.mouseClicked)
        long window = GLFW.glfwGetCurrentContext();
        boolean mouseDown = window != 0L && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean clicked = mouseDown && !mouseWasDown;
        mouseWasDown = mouseDown;

        // Przycisk X w prawym górnym rogu
        int closeX = px + panelW - 22;
        int closeY = py + 8;
        boolean hoverClose = mouseX >= closeX && mouseX <= closeX + 14 && mouseY >= closeY && mouseY <= closeY + 14;
        ctx.fill(closeX, closeY, closeX + 14, closeY + 14, withAlpha(hoverClose ? 0xFF4D6D : 0x1A2038, 0.9f * ease));
        ctx.drawCenteredString(this.font, "×", closeX + 7, closeY + 3, withAlpha(0xFFFFFF, ease));
        if (clicked && hoverClose) {
            playClick();
            this.onClose();
            return;
        }

        // Zakładki
        String[] tabs = {"ADMIN", "GRACZE & ALERT", "SIDECHAT"};
        int tabW = (panelW - 32 - 8) / 3;
        int tabY = py + 28;
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 16 + i * (tabW + 4);
            boolean active = (activeTab == i);
            boolean hover = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + 20;

            int bg = active ? 0x1F294A : (hover ? 0x171E36 : 0x111629);
            ctx.fill(tx, tabY, tx + tabW, tabY + 20, withAlpha(bg, 0.95f * ease));
            if (active) {
                ctx.fill(tx, tabY + 18, tx + tabW, tabY + 20, withAlpha(0x00F5D4, ease));
            }
            ctx.drawCenteredString(this.font, tabs[i], tx + tabW / 2, tabY + 6, withAlpha(active ? 0x00F5D4 : 0xB8C2E0, ease));

            if (clicked && hover && !active) {
                activeTab = i;
                tabSwitchTime = now;
                if (this.inputBox != null) {
                    this.inputBox.visible = (activeTab == 1);
                }
                playClick();
            }
        }

        // Pole tekstowe tylko w zakładce GRACZE & ALERT
        if (this.inputBox != null) {
            this.inputBox.setY(py + 56);
            this.inputBox.visible = (activeTab == 1);
        }

        // Rysowanie kafelków
        List<ModTile> list = activeTab == 0 ? adminTiles : (activeTab == 1 ? playerTiles : sideChatTiles);
        int cols = activeTab == 0 ? 3 : 2;
        int startY = (activeTab == 1 ? py + 82 : py + 58) + (int) ((1.0f - tabEase) * 14);
        int gap = 6;
        int tileW = (panelW - 32 - (cols - 1) * gap) / cols;
        int tileH = activeTab == 0 ? 36 : 32;

        for (int i = 0; i < list.size(); i++) {
            ModTile tile = list.get(i);
            int col = i % cols;
            int row = i / cols;
            int tx = px + 16 + col * (tileW + gap);
            int ty = startY + row * (tileH + gap);

            boolean hover = mouseX >= tx && mouseX <= tx + tileW && mouseY >= ty && mouseY <= ty + tileH;
            int bg = hover ? 0x1D2542 : 0x12172B;

            ctx.fill(tx, ty, tx + tileW, ty + tileH, withAlpha(bg, 0.95f * ease * tabEase));
            ctx.fill(tx, ty, tx + (hover ? 4 : 2), ty + tileH, withAlpha(tile.accent, ease * tabEase));

            ctx.drawString(this.font, tile.label, tx + 8, ty + 7, withAlpha(0xF5F7FF, ease * tabEase), true);
            ctx.drawString(this.font, tile.sub, tx + 8, ty + 19, withAlpha(0x8E9BBF, ease * tabEase), false);

            if (clicked && hover) {
                playClick();
                tile.action.run();
            }
        }

        // Stopka
        ctx.drawString(this.font, "§8ESC / × aby zamknąć", px + 16, py + panelH - 13, withAlpha(0x707B9C, ease), false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
