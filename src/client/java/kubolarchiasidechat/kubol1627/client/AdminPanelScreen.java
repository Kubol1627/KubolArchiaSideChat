package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonArray;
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
        final Boolean toggleState;
        final Runnable action;

        ModuleTile(String label, String sub, Boolean toggleState, Runnable action) {
            this.label = label;
            this.sub = sub;
            this.toggleState = toggleState;
            this.action = action;
        }
    }

    // 0=HUD MODS, 1=KUBOL SMP, 2=FILTRY, 3=WYGLĄD, 4=UTILITY, 5=ADMIN, 6=GRACZE, 7=YOUTUBE
    private int activeTab = 0;
    private int page = 0;
    private long openTime;
    private long tabSwitchTime;
    private boolean mouseWasDown = false;
    private boolean waitingForKey = false;
    private long waitKeyStart = 0L;

    private EditBox playerInputBox;
    private EditBox filterPatternBox;
    private EditBox ytKeyBox;
    private EditBox ytVideoBox;

    private int filterColorIdx = 0;
    private boolean filterHideChat = false;
    private static final String[] FILTER_COLORS = {"#00F5D4", "#FFD166", "#FF4D6D", "#C77DFF", "#06D6A0", "#4CC9F0", "#FF2A85"};

    private final List<ModuleTile> hudTiles = new ArrayList<>();
    private final List<ModuleTile> smpTiles = new ArrayList<>();
    private final List<ModuleTile> customTiles = new ArrayList<>();
    private final List<ModuleTile> utilityTiles = new ArrayList<>();
    private final List<ModuleTile> adminTiles = new ArrayList<>();
    private final List<ModuleTile> playerTiles = new ArrayList<>();

    public AdminPanelScreen() {
        super(Component.literal("KUBOLARCHIA CLIENT"));
    }

    @Override
    protected void init() {
        this.openTime = System.currentTimeMillis();
        this.tabSwitchTime = this.openTime;

        int panelW = 470;
        int panelH = 278;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;
        int contentX = px + 114;
        int contentW = panelW - 126;

        this.playerInputBox = new EditBox(this.font, contentX, py + 34, contentW, 18, Component.literal("Player"));
        this.playerInputBox.setMaxLength(120);
        this.playerInputBox.setHint(Component.literal("Wpisz nick gracza albo treść /alert..."));
        this.addRenderableWidget(this.playerInputBox);

        this.filterPatternBox = new EditBox(this.font, contentX, py + 34, contentW - 106, 18, Component.literal("Filter"));
        this.filterPatternBox.setMaxLength(80);
        this.filterPatternBox.setHint(Component.literal("Słowo kluczowe np. [Sklep] lub Gracz..."));
        this.addRenderableWidget(this.filterPatternBox);

        this.ytKeyBox = new EditBox(this.font, contentX, py + 52, contentW, 18, Component.literal("YT Key"));
        this.ytKeyBox.setMaxLength(120);
        this.ytKeyBox.setValue(ConfigManager.getYtApiKey());
        this.ytKeyBox.setHint(Component.literal("YouTube Data API v3 Key..."));
        this.addRenderableWidget(this.ytKeyBox);

        this.ytVideoBox = new EditBox(this.font, contentX, py + 92, contentW, 18, Component.literal("YT Video"));
        this.ytVideoBox.setMaxLength(120);
        this.ytVideoBox.setValue(ConfigManager.getYtVideoId());
        this.ytVideoBox.setHint(Component.literal("Link lub ID transmisji live..."));
        this.addRenderableWidget(this.ytVideoBox);

        updateInputVisibility();
        rebuildTiles();
    }

    private void updateInputVisibility() {
        if (filterPatternBox != null) filterPatternBox.visible = (activeTab == 2);
        if (playerInputBox != null) playerInputBox.visible = (activeTab == 6);
        if (ytKeyBox != null) ytKeyBox.visible = (activeTab == 7);
        if (ytVideoBox != null) ytVideoBox.visible = (activeTab == 7);
    }

    private void rebuildTiles() {
        // 0. HUD MODS
        hudTiles.clear();
        hudTiles.add(new ModuleTile("Przesuń HUD (Myszką)", "Złap i przesuń staty po ekranie", null, () ->
                Minecraft.getInstance().setScreen(new HudEditorScreen())));
        hudTiles.add(toggleTile("SideChat HUD", "Karty wiadomości po boku", "enabled", true));
        hudTiles.add(toggleTile("Auto-Filtry SMP", "[Sklep], [Skrzynki], [Kasyno]", "kubolAutoFilters", true));
        hudTiles.add(toggleTile("Watermark", "Logo KubolArchia Client", "hudWatermark", true));
        hudTiles.add(toggleTile("FPS Counter", "Licznik klatek na sekundę", "hudFps", true));
        hudTiles.add(toggleTile("CPS Counter", "Kliknięcia LMB | RMB / sek", "hudCps", true));
        hudTiles.add(toggleTile("Kordy XYZ + N/S/E/W", "Pozycja i kierunek świata", "hudCoords", true));
        hudTiles.add(toggleTile("Ping Display", "Opóźnienie do serwera", "hudPing", true));
        hudTiles.add(toggleTile("Item Durability %", "Wytrzymałość itemu w ręce", "hudItemDurability", true));
        hudTiles.add(toggleTile("Speedometer (BPS)", "Prędkość w blokach/sek", "hudBps", false));
        hudTiles.add(toggleTile("Zegarek", "Aktualna godzina (HH:mm:ss)", "hudClock", false));
        hudTiles.add(toggleTile("Timer Sesji", "Ile już grasz od odpalenia", "hudSessionTime", false));
        hudTiles.add(toggleTile("Gracze Online", "Liczba graczy na serwerze", "hudOnline", false));
        hudTiles.add(toggleTile("Keystrokes", "WASD + Space + LMB/RMB", "hudKeystrokes", false));
        hudTiles.add(toggleTile("Dźwięki Kart", "Ping przy nowej karcie", "soundsEnabled", true));
        hudTiles.add(toggleTile("Pasek Czasu", "Odliczanie na dole karty", "showProgressBar", true));

        // 1. KUBOL SMP
        smpTiles.clear();
        smpTiles.add(cmdTile("Menu Główne", "/menu", "menu", true));
        smpTiles.add(cmdTile("Sklep", "/sklep", "sklep", true));
        smpTiles.add(cmdTile("Skup (/sell)", "/sell", "sell", true));
        smpTiles.add(cmdTile("Item Shop", "/itemshop", "itemshop", true));
        smpTiles.add(cmdTile("Rynek Graczy", "/rynek", "rynek", true));
        smpTiles.add(cmdTile("Pety", "/pety", "pety", true));
        smpTiles.add(cmdTile("Bank", "/bank", "bank", true));
        smpTiles.add(cmdTile("Kasyno", "/kasyno", "kasyno", true));
        smpTiles.add(cmdTile("Rangi za Hajs", "/rangi", "rangi", true));
        smpTiles.add(cmdTile("Zadania (Questy)", "/questy", "questy", true));
        smpTiles.add(cmdTile("Dzienna Nagroda", "/dzienna", "dzienna", false));
        smpTiles.add(cmdTile("AutoSell", "/autosell", "autosell", true));
        smpTiles.add(cmdTile("Plecak", "/plecak", "plecak", true));
        smpTiles.add(cmdTile("Ender Chest", "/ec", "ec", true));
        smpTiles.add(cmdTile("Profile EQ", "/profile", "profile", true));
        smpTiles.add(cmdTile("Spawn", "/spawn", "spawn", true));
        smpTiles.add(cmdTile("Losowy TP", "/rtp", "rtp", true));
        smpTiles.add(cmdTile("Dom (/home)", "/home", "home", true));
        smpTiles.add(cmdTile("Napraw Wszystko", "/napraw wszystko", "napraw wszystko", false));
        smpTiles.add(cmdTile("Nakarm", "/nakarm", "nakarm", false));
        smpTiles.add(cmdTile("Ulecz", "/ulecz", "ulecz", false));
        smpTiles.add(cmdTile("Top Bogacze", "/tophajs", "tophajs", true));

        // 3. WYGLĄD
        JsonObject hud = ConfigManager.getHudConfig();
        String pos = hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
        int widthVal = hud.has("maxWidth") ? hud.get("maxWidth").getAsInt() : 240;
        int offsetY = hud.has("offsetY") ? hud.get("offsetY").getAsInt() : 36;
        int gapVal = hud.has("gap") ? hud.get("gap").getAsInt() : 5;
        int maxCards = ConfigManager.getInt("maxCards", 7);
        int pitch = ConfigManager.getInt("soundPitch", 125);
        String keyLabel = waitingForKey ? "NACIŚNIJ KLAWISZ..." : ConfigManager.getKeyName(ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT));

        customTiles.clear();
        customTiles.add(new ModuleTile("Klawisz Panelu: " + keyLabel, "Kliknij i wciśnij nowy klawisz", null, () -> {
            waitingForKey = true;
            waitKeyStart = System.currentTimeMillis();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Przesuń HUD (Myszką)", "Ustaw położenie FPS/Kordów", null, () ->
                Minecraft.getInstance().setScreen(new HudEditorScreen())));
        customTiles.add(new ModuleTile("Motyw: " + ConfigManager.getTheme(), "8 stylów + RGB Rainbow", null, () -> {
            ConfigManager.cycleTheme();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Strona Kart: " + pos, "LEFT / RIGHT", null, () -> {
            ConfigManager.getHudConfig().addProperty("position", "LEFT".equalsIgnoreCase(pos) ? "RIGHT" : "LEFT");
            ConfigManager.save();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Przezroczystość: " + ConfigManager.getOpacityPercent() + "%", "Tło kart i widgetów", null, () -> {
            ConfigManager.cycleOpacity();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Szerokość: " + widthVal + "px", "200 / 240 / 280 / 320", null, () -> {
            ConfigManager.getHudConfig().addProperty("maxWidth", widthVal >= 320 ? 200 : widthVal + 40);
            ConfigManager.save();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Max Kart: " + maxCards, "3 / 5 / 7 / 10 / 12", null, () -> {
            int next = maxCards >= 12 ? 3 : (maxCards == 3 ? 5 : (maxCards == 5 ? 7 : (maxCards == 7 ? 10 : 12)));
            ConfigManager.setInt("maxCards", next);
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Pozycja Y Kart: " + offsetY + "px", "Przesunięcie kart w dół", null, () -> {
            ConfigManager.getHudConfig().addProperty("offsetY", offsetY >= 120 ? 12 : offsetY + 18);
            ConfigManager.save();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Odstęp Kart: " + gapVal + "px", "Przerwa między kartami", null, () -> {
            ConfigManager.getHudConfig().addProperty("gap", gapVal >= 12 ? 2 : gapVal + 2);
            ConfigManager.save();
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Ton Dźwięku: " + pitch + "%", "Niski / Normal / Wysoki", null, () -> {
            ConfigManager.setInt("soundPitch", pitch >= 180 ? 80 : pitch + 25);
            rebuildTiles();
        }));
        customTiles.add(new ModuleTile("Testowa Karta", "Podgląd aktualnego stylu", null, () ->
                SideChatHud.addCard(Component.literal("§d[KubolArchia] §fClient v4.1 śmiga!"), 0xFF000000 | ConfigManager.getThemeAccentRgb(), 6000L)));
        customTiles.add(new ModuleTile("Reload JSON", "Przeładuj config z dysku", null, () -> {
            ConfigManager.load();
            rebuildTiles();
            SideChatHud.addCard(Component.literal("§aPrzeładowano kubolarchiasidechat.json!"), 0xFF06D6A0, 4000L);
        }));

        // 4. UTILITY
        utilityTiles.clear();
        utilityTiles.add(toggleTile("Streamer Mode", "Ukrywa kordy XYZ na HUDzie", "utilStreamerMode", false));
        utilityTiles.add(toggleTile("Chat Mentions", "Ping gdy ktoś napisze Twój nick", "utilChatMentions", true));
        utilityTiles.add(toggleTile("Border Flash", "Błysk ramki przy walce/dropie", "utilBorderFlash", true));
        utilityTiles.add(toggleTile("AutoGG", "Pisze 'gg' po wygranym duelu", "utilAutoGG", false));
        utilityTiles.add(new ModuleTile("Wyślij Kordy na Czat", "Wysyła Twoje XYZ na czat", null, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                String msg = String.format("Moje kordy: X: %d, Y: %d, Z: %d",
                        (int) Math.floor(mc.player.getX()),
                        (int) Math.floor(mc.player.getY()),
                        (int) Math.floor(mc.player.getZ()));
                mc.player.connection.sendChat(msg);
                this.onClose();
            }
        }));
        utilityTiles.add(new ModuleTile("Test Border Flash", "Sprawdź neonowy błysk ekranu", null, () ->
                SideChatHud.triggerFlash(ConfigManager.getThemeAccentRgb(), 900L)));
        utilityTiles.add(new ModuleTile("Wyślij 'Pozdro!'", "Szybka wiadomość na czat", null, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.connection.sendChat("Pozdro z KubolArchia Clienta!");
            this.onClose();
        }));
        utilityTiles.add(new ModuleTile("MEME ALERT XD", "Tajny testowy powiadamiacz", null, () -> {
            SideChatHud.addCard(Component.literal("§c§l[SYSTEM] §fWykryto 9999 IQ u Kubol1627!"), 0xFFFF2A85, 7000L);
            SideChatHud.triggerFlash(0xFF2A85, 900L);
        }));

        // 5. ADMIN
        adminTiles.clear();
        adminTiles.add(cmdTile("Panel Admina", "/adminmenu", "adminmenu", true));
        adminTiles.add(cmdTile("System Eventów", "/event", "event", true));
        adminTiles.add(cmdTile("Kreator Itemów", "/itemcreator", "itemcreator", true));
        adminTiles.add(cmdTile("Menadżer Kluczy", "/klucze", "klucze", true));
        adminTiles.add(cmdTile("Custom Itemy", "/customitemy", "customitemy", true));
        adminTiles.add(cmdTile("Troll Itemy", "/trollitemy", "trollitemy", true));
        adminTiles.add(cmdTile("Admin Rynek", "/rynekadmin", "rynekadmin", true));
        adminTiles.add(cmdTile("Awaria Serwera", "ON / OFF", "awariaserwera", false));
        adminTiles.add(cmdTile("Postaw Skrzynkę", "/postawskrzynke", "postawskrzynke", false));
        adminTiles.add(cmdTile("Działka Bypass", "/dzialka admin", "dzialka admin", false));
        adminTiles.add(cmdTile("Ustaw Spawn", "/setspawn", "setspawn", false));
        adminTiles.add(cmdTile("Ustaw Sprawdzarkę", "/ustawsprawdzarke", "ustawsprawdzarke", false));
        adminTiles.add(cmdTile("Ustaw Poczekalnię", "/postawpoczekalnie", "postawpoczekalnie", false));
        adminTiles.add(cmdTile("Topka na Discord", "/tophajsdc", "tophajsdc", false));
        adminTiles.add(cmdTile("Lista Stref", "/strefa lista", "strefa lista", false));
        adminTiles.add(cmdTile("Arena Duel #1", "/setduel1", "setduel1", false));
        adminTiles.add(cmdTile("Arena Duel #2", "/setduel2", "setduel2", false));
        adminTiles.add(cmdTile("Pet Spider-Man", "/dajpetaspiderman", "dajpetaspiderman", false));

        // 6. GRACZE
        playerTiles.clear();
        playerTiles.add(new ModuleTile("Wyślij Ogłoszenie", "/alert <tekst>", null, () -> runWithInput("alert ", "", false)));
        playerTiles.add(new ModuleTile("Daj +10K$", "/dajhajs <nick> 10000", null, () -> runWithInput("dajhajs ", " 10000", false)));
        playerTiles.add(new ModuleTile("Daj +100K$", "/dajhajs <nick> 100000", null, () -> runWithInput("dajhajs ", " 100000", false)));
        playerTiles.add(new ModuleTile("Troll Menu", "/troll <nick>", null, () -> runWithInput("troll ", "", true)));
        playerTiles.add(new ModuleTile("Sprawdzarka", "/sprawdzarka <nick> xray", null, () -> runWithInput("sprawdzarka ", " xray", false)));
        playerTiles.add(new ModuleTile("Gracz Czysty", "/czysty <nick>", null, () -> runWithInput("czysty ", "", false)));
        playerTiles.add(new ModuleTile("Klucz Legendarny", "/dajklucz <nick> Legendarny", null, () -> runWithInput("dajklucz ", " Legendarny", false)));
        playerTiles.add(new ModuleTile("Klucz Mityczny", "/dajklucz <nick> Mityczny", null, () -> runWithInput("dajklucz ", " Mityczny", false)));
        playerTiles.add(new ModuleTile("Statystyki", "/staty <nick>", null, () -> runWithInput("staty ", "", true)));
        playerTiles.add(new ModuleTile("Czas Gry", "/czas <nick>", null, () -> runWithInput("czas ", "", false)));
        playerTiles.add(new ModuleTile("Reset Hasła", "/resetujhaslo <nick>", null, () -> runWithInput("resetujhaslo ", "", false)));
        playerTiles.add(new ModuleTile("Reset Gracza", "/resetgracza <nick>", null, () -> runWithInput("resetgracza ", "", false)));
    }

    private ModuleTile toggleTile(String label, String sub, String key, boolean def) {
        boolean cur = ConfigManager.getBool(key, def);
        return new ModuleTile(label, sub, cur, () -> {
            ConfigManager.setBool(key, !cur);
            rebuildTiles();
        });
    }

    private ModuleTile cmdTile(String label, String sub, String cmd, boolean closeAfter) {
        return new ModuleTile(label, sub, null, () -> runCmd(cmd, closeAfter));
    }

    private void runCmd(String cmd, boolean closeAfter) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(cmd);
        if (closeAfter) this.onClose();
    }

    private void runWithInput(String prefix, String suffix, boolean closeAfter) {
        String val = playerInputBox != null ? playerInputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cWpisz najpierw nick lub tekst!"), 0xFFFF4D6D, 4000L);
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

    private void pollNewKeybind(long window, long now) {
        if (!waitingForKey || window == 0L || now - waitKeyStart < 250L) return;
        for (int k = 32; k <= 348; k++) {
            if (k == GLFW.GLFW_KEY_ESCAPE) continue;
            if (GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS) {
                ConfigManager.setInt("menuKey", k);
                waitingForKey = false;
                playClick();
                rebuildTiles();
                SideChatHud.addCard(Component.literal("§aNowy klawisz panelu: §e" + ConfigManager.getKeyName(k)), 0xFF06D6A0, 4000L);
                return;
            }
        }
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        long window = GLFW.glfwGetCurrentContext();
        pollNewKeybind(window, now);

        float openT = Math.min(1.0f, (now - openTime) / 240.0f);
        float ease = 1.0f - (float) Math.pow(1.0f - openT, 3);
        float tabT = Math.min(1.0f, (now - tabSwitchTime) / 150.0f);
        float tabEase = 1.0f - (float) Math.pow(1.0f - tabT, 3);

        int accent = ConfigManager.getThemeAccentRgb();
        ctx.fill(0, 0, this.width, this.height, withAlpha(0x04060C, 0.65f * ease));

        int panelW = 470;
        int panelH = 278;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + (int) ((1.0f - ease) * 24);

        ctx.fill(px - 1, py - 1, px + panelW + 1, py + panelH + 1, withAlpha(accent, 0.8f * ease));
        ctx.fill(px, py, px + panelW, py + panelH, withAlpha(0x090C18, 0.96f * ease));

        int sideW = 102;
        ctx.fill(px, py, px + sideW, py + panelH, withAlpha(0x0D1224, 0.98f * ease));
        ctx.fill(px + sideW, py, px + sideW + 1, py + panelH, withAlpha(0x1E2642, ease));

        ctx.drawString(this.font, "§lKUBOLARCHIA", px + 10, py + 10, withAlpha(accent, ease), true);
        ctx.drawString(this.font, "§8ULTRA v4.1", px + 10, py + 21, withAlpha(0x7A86A8, ease), false);

        boolean mouseDown = window != 0L && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean clicked = mouseDown && !mouseWasDown;
        mouseWasDown = mouseDown;

        String[] cats = {"HUD MODS", "KUBOL SMP", "FILTRY", "WYGLĄD", "UTILITY", "ADMIN", "GRACZE", "YOUTUBE"};
        for (int i = 0; i < cats.length; i++) {
            int cy = py + 36 + i * 24;
            boolean active = (activeTab == i);
            boolean hover = mouseX >= px + 6 && mouseX <= px + sideW - 6 && mouseY >= cy && mouseY <= cy + 20;

            if (active) {
                ctx.fill(px + 6, cy, px + sideW - 6, cy + 20, withAlpha(0x18213D, ease));
                ctx.fill(px + 6, cy, px + 9, cy + 20, withAlpha(accent, ease));
            } else if (hover) {
                ctx.fill(px + 6, cy, px + sideW - 6, cy + 20, withAlpha(0x121930, ease));
            }

            ctx.drawString(this.font, cats[i], px + 14, cy + 6, withAlpha(active ? accent : (hover ? 0xFFFFFF : 0x9AA6C7), ease), active);

            if (clicked && hover && !active) {
                activeTab = i;
                page = 0;
                waitingForKey = false;
                tabSwitchTime = now;
                updateInputVisibility();
                playClick();
            }
        }

        ctx.drawString(this.font, "YT: " + (YouTubeChatManager.isRunning() ? "§aLIVE" : "§cOFF"), px + 10, py + panelH - 15, withAlpha(0xB8C2E0, ease), false);

        int contentX = px + sideW + 12;
        int contentW = panelW - sideW - 24;
        ctx.drawString(this.font, "§l" + cats[activeTab], contentX, py + 11, withAlpha(0xFFFFFF, ease), true);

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

        if (filterPatternBox != null) filterPatternBox.setY(py + 34);
        if (playerInputBox != null) playerInputBox.setY(py + 34);
        if (ytKeyBox != null) ytKeyBox.setY(py + 52);
        if (ytVideoBox != null) ytVideoBox.setY(py + 92);

        if (activeTab == 2) {
            renderFiltersTab(ctx, mouseX, mouseY, clicked, contentX, py, contentW, ease * tabEase, accent);
        } else if (activeTab == 7) {
            renderYouTubeTab(ctx, mouseX, mouseY, clicked, contentX, py, contentW, ease * tabEase);
        } else {
            List<ModuleTile> list = switch (activeTab) {
                case 0 -> hudTiles;
                case 1 -> smpTiles;
                case 3 -> customTiles;
                case 4 -> utilityTiles;
                case 5 -> adminTiles;
                default -> playerTiles;
            };
            int perPage = activeTab == 6 ? 8 : 10;
            int totalPages = Math.max(1, (int) Math.ceil(list.size() / (double) perPage));
            if (page >= totalPages) page = totalPages - 1;

            int start = page * perPage;
            int end = Math.min(list.size(), start + perPage);
            int cols = 2;
            int gap = 6;
            int tileW = (contentW - gap) / cols;
            int tileH = 35;
            int startY = (activeTab == 6 ? py + 60 : py + 34) + (int) ((1.0f - tabEase) * 12);

            for (int i = start; i < end; i++) {
                int local = i - start;
                ModuleTile t = list.get(i);
                int tx = contentX + (local % cols) * (tileW + gap);
                int ty = startY + (local / cols) * (tileH + gap);

                boolean hover = mouseX >= tx && mouseX <= tx + tileW && mouseY >= ty && mouseY <= ty + tileH;
                boolean isOn = Boolean.TRUE.equals(t.toggleState);

                int bg = hover ? 0x1A2340 : (isOn ? 0x131C36 : 0x101526);
                ctx.fill(tx, ty, tx + tileW, ty + tileH, withAlpha(bg, 0.96f * ease * tabEase));
                ctx.fill(tx, ty, tx + (hover || isOn ? 3 : 2), ty + tileH, withAlpha(isOn ? 0x06D6A0 : accent, ease * tabEase));

                ctx.drawString(this.font, t.label, tx + 8, ty + 7, withAlpha(0xF5F7FF, ease * tabEase), true);
                ctx.drawString(this.font, t.sub, tx + 8, ty + 20, withAlpha(0x8A96B8, ease * tabEase), false);

                if (t.toggleState != null) {
                    ctx.drawString(this.font, isOn ? "ON" : "OFF", tx + tileW - 22, ty + 7, withAlpha(isOn ? 0x06D6A0 : 0xFF4D6D, ease * tabEase), true);
                }

                if (clicked && hover) {
                    playClick();
                    t.action.run();
                }
            }

            if (totalPages > 1) {
                renderPager(ctx, mouseX, mouseY, clicked, contentX, py + panelH - 22, contentW, totalPages, ease);
            }
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderFiltersTab(GuiGraphics ctx, int mouseX, int mouseY, boolean clicked,
                                  int x, int py, int w, float alpha, int accent) {
        int colBtnX = x + w - 102;
        int colBtnY = py + 34;
        int colRgb = ConfigManager.parseHexColor(FILTER_COLORS[filterColorIdx], 0xFF00F5D4) & 0x00FFFFFF;
        boolean hCol = mouseX >= colBtnX && mouseX <= colBtnX + 20 && mouseY >= colBtnY && mouseY <= colBtnY + 18;
        ctx.fill(colBtnX, colBtnY, colBtnX + 20, colBtnY + 18, withAlpha(colRgb, alpha));
        if (clicked && hCol) {
            filterColorIdx = (filterColorIdx + 1) % FILTER_COLORS.length;
            playClick();
        }

        int hideBtnX = colBtnX + 24;
        boolean hHide = mouseX >= hideBtnX && mouseX <= hideBtnX + 34 && mouseY >= colBtnY && mouseY <= colBtnY + 18;
        ctx.fill(hideBtnX, colBtnY, hideBtnX + 34, colBtnY + 18, withAlpha(filterHideChat ? 0xFF4D6D : 0x1A2340, alpha));
        ctx.drawCenteredString(this.font, filterHideChat ? "UKRYJ" : "CZAT", hideBtnX + 17, colBtnY + 5, withAlpha(0xFFFFFF, alpha));
        if (clicked && hHide) {
            filterHideChat = !filterHideChat;
            playClick();
        }

        int addBtnX = hideBtnX + 38;
        boolean hAdd = mouseX >= addBtnX && mouseX <= addBtnX + 40 && mouseY >= colBtnY && mouseY <= colBtnY + 18;
        ctx.fill(addBtnX, colBtnY, addBtnX + 40, colBtnY + 18, withAlpha(hAdd ? 0x06D6A0 : accent, alpha));
        ctx.drawCenteredString(this.font, "+ DODAJ", addBtnX + 20, colBtnY + 5, withAlpha(0x090C18, alpha));
        if (clicked && hAdd && filterPatternBox != null) {
            String pat = filterPatternBox.getValue().trim();
            if (!pat.isEmpty()) {
                ConfigManager.addFilter(pat, FILTER_COLORS[filterColorIdx], filterHideChat);
                filterPatternBox.setValue("");
                playClick();
                SideChatHud.addCard(Component.literal("§aDodano filtr: §f" + pat), 0xFF000000 | colRgb, 4000L);
            }
        }

        JsonArray arr = ConfigManager.getFiltersArray();
        int perPage = 6;
        int totalPages = Math.max(1, (int) Math.ceil(arr.size() / (double) perPage));
        if (page >= totalPages) page = totalPages - 1;

        int start = page * perPage;
        int end = Math.min(arr.size(), start + perPage);
        int rowY = py + 62;

        for (int i = start; i < end; i++) {
            JsonObject rule = arr.get(i).getAsJsonObject();
            String pat = rule.has("pattern") ? rule.get("pattern").getAsString() : "?";
            String hex = rule.has("colorHex") ? rule.get("colorHex").getAsString() : "#00F5D4";
            boolean hide = rule.has("hideFromMainChat") && rule.get("hideFromMainChat").getAsBoolean();
            int rCol = ConfigManager.parseHexColor(hex, 0xFF00F5D4) & 0x00FFFFFF;

            ctx.fill(x, rowY, x + w, rowY + 24, withAlpha(0x11172B, alpha));
            ctx.fill(x, rowY, x + 3, rowY + 24, withAlpha(rCol, alpha));
            ctx.drawString(this.font, pat, x + 9, rowY + 8, withAlpha(0xF5F7FF, alpha), true);
            ctx.drawString(this.font, hide ? "§c[UKRYWA]" : "§7[POKAZUJE]", x + w - 102, rowY + 8, withAlpha(0xFFFFFF, alpha), false);

            int delX = x + w - 42;
            boolean hDel = mouseX >= delX && mouseX <= delX + 38 && mouseY >= rowY + 4 && mouseY <= rowY + 20;
            ctx.fill(delX, rowY + 4, delX + 38, rowY + 20, withAlpha(hDel ? 0xFF4D6D : 0x261729, alpha));
            ctx.drawCenteredString(this.font, "USUŃ", delX + 19, rowY + 8, withAlpha(0xFFFFFF, alpha));
            if (clicked && hDel) {
                ConfigManager.removeFilter(i);
                playClick();
                return;
            }
            rowY += 28;
        }

        if (totalPages > 1) {
            renderPager(ctx, mouseX, mouseY, clicked, x, py + 256, w, totalPages, alpha);
        }
    }

    private void renderYouTubeTab(GuiGraphics ctx, int mouseX, int mouseY, boolean clicked,
                                  int contentX, int py, int contentW, float alpha) {
        ctx.drawString(this.font, "§7YouTube Data API v3 Key:", contentX, py + 40, withAlpha(0xB8C2E0, alpha), false);
        ctx.drawString(this.font, "§7Link lub ID transmisji na żywo:", contentX, py + 80, withAlpha(0xB8C2E0, alpha), false);

        int btnY = py + 124;
        int btnW = (contentW - 8) / 2;
        boolean hConn = mouseX >= contentX && mouseX <= contentX + btnW && mouseY >= btnY && mouseY <= btnY + 26;
        boolean hDisc = mouseX >= contentX + btnW + 8 && mouseX <= contentX + contentW && mouseY >= btnY && mouseY <= btnY + 26;

        ctx.fill(contentX, btnY, contentX + btnW, btnY + 26, withAlpha(hConn ? 0xFF1F4B : 0xCC002B, alpha));
        ctx.drawCenteredString(this.font, "§lPOŁĄCZ Z YT", contentX + btnW / 2, btnY + 9, withAlpha(0xFFFFFF, alpha));

        ctx.fill(contentX + btnW + 8, btnY, contentX + contentW, btnY + 26, withAlpha(hDisc ? 0x263052 : 0x161D33, alpha));
        ctx.drawCenteredString(this.font, "ROZŁĄCZ", contentX + btnW + 8 + btnW / 2, btnY + 9, withAlpha(0xE0E6F8, alpha));

        if (clicked && hConn) {
            playClick();
            YouTubeChatManager.connect(ytKeyBox.getValue(), ytVideoBox.getValue());
        } else if (clicked && hDisc) {
            playClick();
            YouTubeChatManager.disconnect();
        }

        ctx.drawString(this.font, "§7Status: §f" + YouTubeChatManager.getStatus(), contentX, py + 164, withAlpha(0xFFFFFF, alpha), true);
        ctx.drawString(this.font, "§8Czat ze streama wleci jako czerwone karty [YT].", contentX, py + 182, withAlpha(0x8E9BBF, alpha), false);
    }

    private void renderPager(GuiGraphics ctx, int mouseX, int mouseY, boolean clicked,
                             int x, int y, int w, int totalPages, float alpha) {
        boolean hPrev = mouseX >= x && mouseX <= x + 48 && mouseY >= y && mouseY <= y + 14;
        boolean hNext = mouseX >= x + w - 48 && mouseX <= x + w && mouseY >= y && mouseY <= y + 14;

        ctx.fill(x, y, x + 48, y + 14, withAlpha(hPrev ? 0x222D4F : 0x141A2E, alpha));
        ctx.drawCenteredString(this.font, "< POPRZ", x + 24, y + 3, withAlpha(0xE0E6F8, alpha));

        ctx.drawCenteredString(this.font, "Strona " + (page + 1) + "/" + totalPages, x + w / 2, y + 3, withAlpha(0x8E9BBF, alpha));

        ctx.fill(x + w - 48, y, x + w, y + 14, withAlpha(hNext ? 0x222D4F : 0x141A2E, alpha));
        ctx.drawCenteredString(this.font, "NAST >", x + w - 24, y + 3, withAlpha(0xE0E6F8, alpha));

        if (clicked && hPrev && page > 0) {
            page--;
            playClick();
        } else if (clicked && hNext && page < totalPages - 1) {
            page++;
            playClick();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
