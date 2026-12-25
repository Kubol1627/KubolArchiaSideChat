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
    private static class ModuleTile {
        final String label;
        final String sub;
        final Boolean toggleState; // null = akcja, true/false = przełącznik ON/OFF
        final Runnable action;

        ModuleTile(String label, String sub, Boolean toggleState, Runnable action) {
            this.label = label;
            this.sub = sub;
            this.toggleState = toggleState;
            this.action = action;
        }
    }

    private int activeTab = 0; // 0 = ADMIN, 1 = GRACZE, 2 = CUSTOM, 3 = YOUTUBE
    private long openTime;
    private long tabSwitchTime;
    private boolean mouseWasDown = false;

    private EditBox inputBox;
    private EditBox ytKeyBox;
    private EditBox ytVideoBox;

    private final List<ModuleTile> adminTiles = new ArrayList<>();
    private final List<ModuleTile> playerTiles = new ArrayList<>();
    private final List<ModuleTile> customTiles = new ArrayList<>();

    public AdminPanelScreen() {
        super(Component.literal("KUBOLARCHIA CLIENT"));
    }

    @Override
    protected void init() {
        this.openTime = System.currentTimeMillis();
        this.tabSwitchTime = this.openTime;

        int panelW = 420;
        int panelH = 250;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;
        int contentX = px + 114;
        int contentW = panelW - 126;

        this.inputBox = new EditBox(this.font, contentX, py + 38, contentW, 18, Component.literal("Input"));
        this.inputBox.setMaxLength(120);
        this.inputBox.setHint(Component.literal("Wpisz nick gracza lub tekst /alert..."));
        this.addRenderableWidget(this.inputBox);

        this.ytKeyBox = new EditBox(this.font, contentX, py + 54, contentW, 18, Component.literal("YT Key"));
        this.ytKeyBox.setMaxLength(120);
        this.ytKeyBox.setValue(ConfigManager.getYtApiKey());
        this.ytKeyBox.setHint(Component.literal("YouTube Data API v3 Key..."));
        this.addRenderableWidget(this.ytKeyBox);

        this.ytVideoBox = new EditBox(this.font, contentX, py + 94, contentW, 18, Component.literal("YT Video"));
        this.ytVideoBox.setMaxLength(120);
        this.ytVideoBox.setValue(ConfigManager.getYtVideoId());
        this.ytVideoBox.setHint(Component.literal("ID transmisji lub link youtube.com/watch?v=..."));
        this.addRenderableWidget(this.ytVideoBox);

        updateInputVisibility();
        rebuildTiles();
    }

    private void updateInputVisibility() {
        if (inputBox != null) inputBox.visible = (activeTab == 1);
        if (ytKeyBox != null) ytKeyBox.visible = (activeTab == 3);
        if (ytVideoBox != null) ytVideoBox.visible = (activeTab == 3);
    }

    private void rebuildTiles() {
        adminTiles.clear();
        adminTiles.add(new ModuleTile("Panel Admina", "/adminmenu", null, () -> runCmd("adminmenu", true)));
        adminTiles.add(new ModuleTile("System Eventów", "/event", null, () -> runCmd("event", true)));
        adminTiles.add(new ModuleTile("Kreator Itemów", "/itemcreator", null, () -> runCmd("itemcreator", true)));
        adminTiles.add(new ModuleTile("Menadżer Kluczy", "/klucze", null, () -> runCmd("klucze", true)));
        adminTiles.add(new ModuleTile("Custom Itemy", "/customitemy", null, () -> runCmd("customitemy", true)));
        adminTiles.add(new ModuleTile("Troll Itemy", "/trollitemy", null, () -> runCmd("trollitemy", true)));
        adminTiles.add(new ModuleTile("Admin Rynek", "/rynekadmin", null, () -> runCmd("rynekadmin", true)));
        adminTiles.add(new ModuleTile("Awaria Serwera", "ON / OFF", null, () -> runCmd("awariaserwera", false)));
        adminTiles.add(new ModuleTile("Postaw Skrzynkę", "/postawskrzynke", null, () -> runCmd("postawskrzynke", false)));
        adminTiles.add(new ModuleTile("Działka Bypass", "/dzialka admin", null, () -> runCmd("dzialka admin", false)));

        playerTiles.clear();
        playerTiles.add(new ModuleTile("Wyślij Ogłoszenie", "/alert <tekst>", null, () -> runWithInput("alert ", false)));
        playerTiles.add(new ModuleTile("Daj +10K$", "/dajhajs <nick> 10000", null, () -> runWithInputSuffix("dajhajs ", " 10000", false)));
        playerTiles.add(new ModuleTile("Troll Menu", "/troll <nick>", null, () -> runWithInput("troll ", true)));
        playerTiles.add(new ModuleTile("Sprawdzarka", "/sprawdzarka <nick> xray", null, () -> runWithInputSuffix("sprawdzarka ", " xray", false)));
        playerTiles.add(new ModuleTile("Gracz Czysty", "/czysty <nick>", null, () -> runWithInput("czysty ", false)));
        playerTiles.add(new ModuleTile("Klucz Legendarny", "/dajklucz <nick> Legendarny", null, () -> runWithInputSuffix("dajklucz ", " Legendarny", false)));
        playerTiles.add(new ModuleTile("Statystyki", "/staty <nick>", null, () -> runWithInput("staty ", true)));
        playerTiles.add(new ModuleTile("Reset Gracza", "/resetgracza <nick>", null, () -> runWithInput("resetgracza ", false)));

        JsonObject hud = ConfigManager.getHudConfig();
        String pos = hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
        int widthVal = hud.has("maxWidth") ? hud.get("maxWidth").getAsInt() : 240;

        customTiles.clear();
        customTiles.add(new ModuleTile("SideChat HUD", "Główny moduł kart", ConfigManager.isEnabled(), () -> {
            ConfigManager.setEnabled(!ConfigManager.isEnabled());
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Auto-Filtry SMP", "[Sklep], [Skrzynki]...", ConfigManager.isKubolAutoFilters(), () -> {
            ConfigManager.setKubolAutoFilters(!ConfigManager.isKubolAutoFilters());
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Dźwięki Kart", "Ping przy wiadomości", ConfigManager.isSoundsEnabled(), () -> {
            ConfigManager.setSoundsEnabled(!ConfigManager.isSoundsEnabled());
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Motyw: " + ConfigManager.getTheme(), "Kliknij aby zmienić (RGB!)", null, () -> {
            ConfigManager.cycleTheme();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Strona: " + pos, "LEFT / RIGHT", null, () -> {
            String next = "LEFT".equalsIgnoreCase(pos) ? "RIGHT" : "LEFT";
            ConfigManager.getHudConfig().addProperty("position", next);
            ConfigManager.save();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Przezroczystość: " + ConfigManager.getOpacityPercent() + "%", "Tło kart HUD", null, () -> {
            ConfigManager.cycleOpacity();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Szerokość: " + widthVal + "px", "200 / 240 / 280 / 320", null, () -> {
            int next = widthVal >= 320 ? 200 : widthVal + 40;
            ConfigManager.getHudConfig().addProperty("maxWidth", next);
            ConfigManager.save();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Test + Reload", "Podgląd & JSON reload", null, () -> {
            ConfigManager.load();
            SideChatHud.addCard(Component.literal("§d[KubolArchia] §fClickGUI & Customing śmiga!"), 0xFF000000 | ConfigManager.getThemeAccentRgb(), 6000L);
        }));
    }

    private void runCmd(String cmd, boolean closeAfter) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(cmd);
        if (closeAfter) this.onClose();
    }

    private void runWithInput(String prefix, boolean closeAfter) {
        String val = inputBox != null ? inputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cWpisz najpierw nick lub tekst!"), 0xFFFF4D6D, 4000L);
            return;
        }
        runCmd(prefix + val, closeAfter);
    }

    private void runWithInputSuffix(String prefix, String suffix, boolean closeAfter) {
        String val = inputBox != null ? inputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cWpisz najpierw nick gracza!"), 0xFFFF4D6D, 4000L);
            return;
        }
        runCmd(prefix + val + suffix, closeAfter);
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.8F, 0.22F)
        );
    }

    private int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float openT = Math.min(1.0f, (now - openTime) / 240.0f);
        float ease = 1.0f - (float) Math.pow(1.0f - openT, 3);
        float tabT = Math.min(1.0f, (now - tabSwitchTime) / 160.0f);
        float tabEase = 1.0f - (float) Math.pow(1.0f - tabT, 3);

        int accent = ConfigManager.getThemeAccentRgb();

        // Tło za panelem
        ctx.fill(0, 0, this.width, this.height, withAlpha(0x04060C, 0.65f * ease));

        int panelW = 420;
        int panelH = 250;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + (int) ((1.0f - ease) * 24);

        // Zewnętrzna neonowa obwódka ClickGUI
        ctx.fill(px - 1, py - 1, px + panelW + 1, py + panelH + 1, withAlpha(accent, 0.75f * ease));
        ctx.fill(px, py, px + panelW, py + panelH, withAlpha(0x090C18, 0.95f * ease));

        // Lewy sidebar (styl ClickGUI)
        int sideW = 102;
        ctx.fill(px, py, px + sideW, py + panelH, withAlpha(0x0D1224, 0.98f * ease));
        ctx.fill(px + sideW, py, px + sideW + 1, py + panelH, withAlpha(0x1E2642, ease));

        // Logo w sidebarze
        ctx.drawString(this.font, "§lKUBOLARCHIA", px + 10, py + 12, withAlpha(accent, ease), true);
        ctx.drawString(this.font, "§8MOD v2.0", px + 10, py + 23, withAlpha(0x7A86A8, ease), false);

        // Obsługa kliknięć myszy
        long window = GLFW.glfwGetCurrentContext();
        boolean mouseDown = window != 0L && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean clicked = mouseDown && !mouseWasDown;
        mouseWasDown = mouseDown;

        // Kategorie w lewym sidebarze
        String[] cats = {"ADMIN", "GRACZE", "CUSTOM", "YOUTUBE"};
        for (int i = 0; i < cats.length; i++) {
            int cy = py + 44 + i * 28;
            boolean active = (activeTab == i);
            boolean hover = mouseX >= px + 6 && mouseX <= px + sideW - 6 && mouseY >= cy && mouseY <= cy + 22;

            if (active) {
                ctx.fill(px + 6, cy, px + sideW - 6, cy + 22, withAlpha(0x18213D, ease));
                ctx.fill(px + 6, cy, px + 9, cy + 22, withAlpha(accent, ease));
            } else if (hover) {
                ctx.fill(px + 6, cy, px + sideW - 6, cy + 22, withAlpha(0x121930, ease));
            }

            int txtCol = active ? accent : (hover ? 0xFFFFFF : 0x9AA6C7);
            ctx.drawString(this.font, cats[i], px + 16, cy + 7, withAlpha(txtCol, ease), active);

            if (clicked && hover && !active) {
                activeTab = i;
                tabSwitchTime = now;
                updateInputVisibility();
                playClick();
            }
        }

        // Status YouTube na dole sidebara
        boolean ytOn = YouTubeChatManager.isRunning();
        ctx.drawString(this.font, "YT: " + (ytOn ? "§aLIVE" : "§cOFF"), px + 10, py + panelH - 16, withAlpha(0xB8C2E0, ease), false);

        // Nagłówek prawej strony + X
        int contentX = px + sideW + 12;
        int contentW = panelW - sideW - 24;
        ctx.drawString(this.font, "§l" + cats[activeTab], contentX, py + 12, withAlpha(0xFFFFFF, ease), true);

        int closeX = px + panelW - 22;
        int closeY = py + 9;
        boolean hoverClose = mouseX >= closeX && mouseX <= closeX + 14 && mouseY >= closeY && mouseY <= closeY + 14;
        ctx.fill(closeX, closeY, closeX + 14, closeY + 14, withAlpha(hoverClose ? 0xFF4D6D : 0x182038, ease));
        ctx.drawCenteredString(this.font, "×", closeX + 7, closeY + 3, withAlpha(0xFFFFFF, ease));
        if (clicked && hoverClose) {
            playClick();
            this.onClose();
            return;
        }

        // Aktualizacja pozycji pól tekstowych przy animacji
        if (inputBox != null) inputBox.setY(py + 34);
        if (ytKeyBox != null) ytKeyBox.setY(py + 52);
        if (ytVideoBox != null) ytVideoBox.setY(py + 92);

        // Zawartość zakładki YOUTUBE
        if (activeTab == 3) {
            ctx.drawString(this.font, "§7YouTube Data API v3 Key:", contentX, py + 40, withAlpha(0xB8C2E0, ease * tabEase), false);
            ctx.drawString(this.font, "§7Link lub ID transmisji na żywo:", contentX, py + 80, withAlpha(0xB8C2E0, ease * tabEase), false);

            int btnY = py + 124;
            int btnW = (contentW - 8) / 2;
            boolean hConn = mouseX >= contentX && mouseX <= contentX + btnW && mouseY >= btnY && mouseY <= btnY + 26;
            boolean hDisc = mouseX >= contentX + btnW + 8 && mouseX <= contentX + contentW && mouseY >= btnY && mouseY <= btnY + 26;

            ctx.fill(contentX, btnY, contentX + btnW, btnY + 26, withAlpha(hConn ? 0xFF1F4B : 0xCC002B, ease * tabEase));
            ctx.drawCenteredString(this.font, "§lPOŁĄCZ Z YT", contentX + btnW / 2, btnY + 9, withAlpha(0xFFFFFF, ease * tabEase));

            ctx.fill(contentX + btnW + 8, btnY, contentX + contentW, btnY + 26, withAlpha(hDisc ? 0x263052 : 0x161D33, ease * tabEase));
            ctx.drawCenteredString(this.font, "ROZŁĄCZ", contentX + btnW + 8 + btnW / 2, btnY + 9, withAlpha(0xE0E6F8, ease * tabEase));

            if (clicked && hConn) {
                playClick();
                YouTubeChatManager.connect(ytKeyBox.getValue(), ytVideoBox.getValue());
            } else if (clicked && hDisc) {
                playClick();
                YouTubeChatManager.disconnect();
            }

            ctx.drawString(this.font, "§7Status: §f" + YouTubeChatManager.getStatus(), contentX, py + 164, withAlpha(0xFFFFFF, ease * tabEase), true);
            ctx.drawString(this.font, "§8Wiadomości ze streama pojawią się jako", contentX, py + 182, withAlpha(0x8E9BBF, ease * tabEase), false);
            ctx.drawString(this.font, "§8czerwone karty [YT] po boku ekranu.", contentX, py + 194, withAlpha(0x8E9BBF, ease * tabEase), false);
        } else {
            // Siatka modułów ClickGUI (2 kolumny)
            List<ModuleTile> list = activeTab == 0 ? adminTiles : (activeTab == 1 ? playerTiles : customTiles);
            int cols = 2;
            int gap = 6;
            int tileW = (contentW - gap) / cols;
            int tileH = 34;
            int startY = (activeTab == 1 ? py + 60 : py + 34) + (int) ((1.0f - tabEase) * 12);

            for (int i = 0; i < list.size(); i++) {
                ModuleTile t = list.get(i);
                int tx = contentX + (i % cols) * (tileW + gap);
                int ty = startY + (i / cols) * (tileH + gap);

                boolean hover = mouseX >= tx && mouseX <= tx + tileW && mouseY >= ty && mouseY <= ty + tileH;
                boolean isOn = Boolean.TRUE.equals(t.toggleState);

                int bg = hover ? 0x1A2340 : (isOn ? 0x131C36 : 0x101526);
                ctx.fill(tx, ty, tx + tileW, ty + tileH, withAlpha(bg, 0.96f * ease * tabEase));
                ctx.fill(tx, ty, tx + (hover || isOn ? 3 : 2), ty + tileH, withAlpha(isOn ? 0x06D6A0 : accent, ease * tabEase));

                ctx.drawString(this.font, t.label, tx + 8, ty + 7, withAlpha(0xF5F7FF, ease * tabEase), true);
                ctx.drawString(this.font, t.sub, tx + 8, ty + 19, withAlpha(0x8A96B8, ease * tabEase), false);

                if (t.toggleState != null) {
                    String badge = isOn ? "ON" : "OFF";
                    int badgeCol = isOn ? 0x06D6A0 : 0xFF4D6D;
                    ctx.drawString(this.font, badge, tx + tileW - 22, ty + 7, withAlpha(badgeCol, ease * tabEase), true);
                }

                if (clicked && hover) {
                    playClick();
                    t.action.run();
                }
            }
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
