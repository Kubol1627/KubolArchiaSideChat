package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AdminPanelScreen extends Screen {
    private static final int[] SCALE_STEPS = {100, 85, 75, 65, 55};

    private static class MhItem {
        final String label;
        final String bindId;
        final Boolean state;
        final Runnable action;

        MhItem(String label, String bindId, Boolean state, Runnable action) {
            this.label = label;
            this.bindId = bindId;
            this.state = state;
            this.action = action;
        }
    }

    private static class MhWindow {
        final String title;
        int x, y, w;
        boolean collapsed = false;
        final List<MhItem> items = new ArrayList<>();

        MhWindow(String title, int x, int y, int w) {
            this.title = title;
            this.x = x;
            this.y = y;
            this.w = w;
        }
    }

    private final Screen parent;
    private final List<MhWindow> windows = new ArrayList<>();
    private MhWindow draggingWin = null;
    private int dragOffX = 0, dragOffY = 0;

    private long openTime;
    private boolean lmbWasDown = true;
    private boolean rmbWasDown = false;

    private boolean waitingForMenuKey = false;
    private String waitingForBindId = null;
    private long waitKeyStart = 0L;

    private String ctxBindId = null;
    private String ctxLabel = null;
    private int ctxX = 0, ctxY = 0;

    private EditBox inputBox;
    private int scaleBtnX, scaleBtnY, scaleBtnW, scaleBtnH;

    public AdminPanelScreen() {
        this(null);
    }

    public AdminPanelScreen(Screen parent) {
        super(Component.literal("KUBOLARCHIA MEGAHACK"));
        this.parent = parent;
    }

    private int getPanelScalePercent() {
        int val = ConfigManager.getInt("panelScale", 75);
        return Math.max(50, Math.min(120, val));
    }

    private float getPanelScale() {
        return getPanelScalePercent() / 100.0f;
    }

    private void cyclePanelScale(boolean reverse) {
        int cur = getPanelScalePercent();
        int idx = 0;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < SCALE_STEPS.length; i++) {
            int diff = Math.abs(SCALE_STEPS[i] - cur);
            if (diff < bestDiff) {
                bestDiff = diff;
                idx = i;
            }
        }
        int nextIdx = reverse
                ? (idx - 1 + SCALE_STEPS.length) % SCALE_STEPS.length
                : (idx + 1) % SCALE_STEPS.length;
        ConfigManager.setInt("panelScale", SCALE_STEPS[nextIdx]);
        buildWindows(true);
    }

    private boolean isInWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null;
    }

    private boolean hasAdminAccess() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    @Override
    protected void init() {
        this.openTime = System.currentTimeMillis();
        this.lmbWasDown = true;
        boolean inWorld = isInWorld();
        boolean isAdmin = hasAdminAccess();

        this.scaleBtnW = 68;
        this.scaleBtnH = 16;
        int totalW = Math.min(460, this.width - 16);
        int barW = Math.max(120, totalW - this.scaleBtnW - 6);
        int startBarX = (this.width - totalW) / 2;
        int barY = this.height - 22;

        this.inputBox = new EditBox(this.font, startBarX, barY, barW, 16, Component.literal("Input"));
        this.inputBox.setMaxLength(160);
        this.inputBox.setHint(Component.literal(
                !inWorld
                        ? "Tryb Menu: zmieniaj ustawienia clienta  |  PPM = Keybind  |  ESC = Powrót"
                        : (isAdmin
                        ? "Input: nick / tekst /alert / filtr / API_KEY;VIDEO_ID  |  PPM = Keybind!"
                        : "Input: filtr / API_KEY;VIDEO_ID  |  PPM na opcji = Add Keybind!")
        ));
        this.addRenderableWidget(this.inputBox);

        this.scaleBtnX = startBarX + barW + 6;
        this.scaleBtnY = barY;

        buildWindows(true);
    }

    private void buildWindows(boolean resetPos) {
        List<int[]> oldPos = new ArrayList<>();
        List<Boolean> oldCol = new ArrayList<>();
        if (!resetPos && !windows.isEmpty()) {
            for (MhWindow w : windows) {
                oldPos.add(new int[]{w.x, w.y});
                oldCol.add(w.collapsed);
            }
        }
        windows.clear();

        Minecraft mc = Minecraft.getInstance();
        boolean inWorld = isInWorld();
        float scale = getPanelScale();
        int vWidth = Math.max(120, (int) (this.width / scale));

        int winW = 110;
        int gap = 5;
        int cols = Math.max(1, (vWidth - 12) / (winW + gap));
        int startX = 8;

        // 1. HUD MODS
        MhWindow wHud = new MhWindow("HUD Mods", 0, 0, winW);
        if (inWorld) {
            wHud.items.add(new MhItem("Edit HUD (Drag)", null, null, () -> mc.setScreen(new HudEditorScreen())));
        }
        wHud.items.add(tItem("SideChat HUD", "enabled", true));
        wHud.items.add(tItem("Auto-Filtry SMP", "kubolAutoFilters", true));
        wHud.items.add(tItem("Watermark", "hudWatermark", true));
        wHud.items.add(tItem("FPS Counter", "hudFps", true));
        wHud.items.add(tItem("CPS Counter", "hudCps", true));
        wHud.items.add(tItem("Ping Display", "hudPing", true));
        wHud.items.add(tItem("Kordy XYZ", "hudCoords", true));
        wHud.items.add(tItem("Item Durability", "hudItemDurability", true));
        wHud.items.add(tItem("Keystrokes", "hudKeystrokes", true));
        wHud.items.add(tItem("Biome Display", "hudBiome", false));
        wHud.items.add(tItem("RAM Usage %", "hudRam", false));
        wHud.items.add(tItem("Server IP", "hudServerIp", false));
        wHud.items.add(tItem("Armor %", "hudArmor", false));
        wHud.items.add(tItem("Speedometer BPS", "hudBps", false));
        wHud.items.add(tItem("Clock", "hudClock", false));
        wHud.items.add(tItem("Session Time", "hudSessionTime", false));
        wHud.items.add(tItem("Online Players", "hudOnline", false));
        wHud.items.add(tItem("Progress Bar", "showProgressBar", true));
        wHud.items.add(tItem("Card Sounds", "soundsEnabled", true));
        windows.add(wHud);

        // 2. KUBOL SMP (tylko w swiecie/na serwerze)
        if (inWorld) {
            MhWindow wSmp = new MhWindow("Kubol SMP", 0, 0, winW);
            wSmp.items.add(cmdItem("/menu", "menu", true));
            wSmp.items.add(cmdItem("/sklep", "sklep", true));
            wSmp.items.add(cmdItem("/sell", "sell", true));
            wSmp.items.add(cmdItem("/itemshop", "itemshop", true));
            wSmp.items.add(cmdItem("/rynek", "rynek", true));
            wSmp.items.add(cmdItem("/pety", "pety", true));
            wSmp.items.add(cmdItem("/bank", "bank", true));
            wSmp.items.add(cmdItem("/kasyno", "kasyno", true));
            wSmp.items.add(cmdItem("/rangi", "rangi", true));
            wSmp.items.add(cmdItem("/questy", "questy", true));
            wSmp.items.add(cmdItem("/autosell", "autosell", true));
            wSmp.items.add(cmdItem("/plecak", "plecak", true));
            wSmp.items.add(cmdItem("/ec", "ec", true));
            wSmp.items.add(cmdItem("/profile", "profile", true));
            wSmp.items.add(cmdItem("/spawn", "spawn", true));
            wSmp.items.add(cmdItem("/rtp", "rtp", true));
            wSmp.items.add(cmdItem("/home", "home", true));
            wSmp.items.add(cmdItem("/napraw wszystko", "napraw wszystko", false));
            windows.add(wSmp);
        }

        // 3. ADMIN, 4. WORLD & GM, 5. PLAYERS — widoczne tylko dla OP (poziom 2+)
        if (inWorld && hasAdminAccess()) {
            MhWindow wAdm = new MhWindow("Admin", 0, 0, winW);
            wAdm.items.add(cmdItem("Panel Admina", "adminmenu", true));
            wAdm.items.add(cmdItem("System Eventów", "event", true));
            wAdm.items.add(cmdItem("Kreator Itemów", "itemcreator", true));
            wAdm.items.add(cmdItem("Menadżer Kluczy", "klucze", true));
            wAdm.items.add(cmdItem("Custom Itemy", "customitemy", true));
            wAdm.items.add(cmdItem("Troll Itemy", "trollitemy", true));
            wAdm.items.add(cmdItem("Admin Rynek", "rynekadmin", true));
            wAdm.items.add(cmdItem("Awaria ON/OFF", "awariaserwera", false));
            wAdm.items.add(cmdItem("Postaw Skrzynkę", "postawskrzynke", false));
            wAdm.items.add(cmdItem("Działka Bypass", "dzialka admin", false));
            wAdm.items.add(cmdItem("Set Spawn", "setspawn", false));
            wAdm.items.add(cmdItem("Set Sprawdzarka", "ustawsprawdzarke", false));
            wAdm.items.add(cmdItem("Topka Discord", "tophajsdc", false));
            wAdm.items.add(cmdItem("Pet Spider-Man", "dajpetaspiderman", false));
            windows.add(wAdm);

            MhWindow wWorld = new MhWindow("World & GM", 0, 0, winW);
            wWorld.items.add(cmdItem("GM Creative", "gamemode creative", false));
            wWorld.items.add(cmdItem("GM Survival", "gamemode survival", false));
            wWorld.items.add(cmdItem("GM Spectator", "gamemode spectator", false));
            wWorld.items.add(cmdItem("Czas: Dzień", "time set day", false));
            wWorld.items.add(cmdItem("Czas: Noc", "time set night", false));
            wWorld.items.add(cmdItem("Pogoda: Czysto", "weather clear", false));
            wWorld.items.add(cmdItem("Pogoda: Burza", "weather thunder", false));
            wWorld.items.add(cmdItem("Night Vision", "effect give @s night_vision infinite 0 true", false));
            wWorld.items.add(cmdItem("Speed V", "effect give @s speed 300 4 true", false));
            wWorld.items.add(cmdItem("Ulecz Siebie", "effect give @s instant_health 1 10 true", false));
            wWorld.items.add(cmdItem("Clear Effects", "effect clear @s", false));
            wWorld.items.add(cmdItem("Daj Barrier", "give @s barrier", false));
            wWorld.items.add(cmdItem("Daj Cmd Block", "give @s command_block", false));
            wWorld.items.add(cmdItem("Daj Debug Stick", "give @s debug_stick", false));
            windows.add(wWorld);

            MhWindow wPl = new MhWindow("Players", 0, 0, winW);
            wPl.items.add(new MhItem("Alert (Input)", null, null, () -> runWithInput("alert ", "", false)));
            wPl.items.add(new MhItem("TP do Gracza", null, null, () -> runWithInput("tp @s ", "", true)));
            wPl.items.add(new MhItem("TP Gracza tu", null, null, () -> runWithInput("tp ", " @s", false)));
            wPl.items.add(new MhItem("Spectate", null, null, () -> runWithInput("spectate ", "", true)));
            wPl.items.add(new MhItem("Piorun XD", null, null, () -> runWithInput("execute at ", " run summon lightning_bolt", false)));
            wPl.items.add(new MhItem("Give +10K$", null, null, () -> runWithInput("dajhajs ", " 10000", false)));
            wPl.items.add(new MhItem("Give +100K$", null, null, () -> runWithInput("dajhajs ", " 100000", false)));
            wPl.items.add(new MhItem("Give +1M$", null, null, () -> runWithInput("dajhajs ", " 1000000", false)));
            wPl.items.add(new MhItem("Troll Menu", null, null, () -> runWithInput("troll ", "", true)));
            wPl.items.add(new MhItem("Sprawdzarka", null, null, () -> runWithInput("sprawdzarka ", " xray", false)));
            wPl.items.add(new MhItem("Czysty", null, null, () -> runWithInput("czysty ", "", false)));
            wPl.items.add(new MhItem("Klucz Legend.", null, null, () -> runWithInput("dajklucz ", " Legendarny", false)));
            wPl.items.add(new MhItem("Klucz Mityczny", null, null, () -> runWithInput("dajklucz ", " Mityczny", false)));
            wPl.items.add(new MhItem("Staty Gracza", null, null, () -> runWithInput("staty ", "", true)));
            wPl.items.add(new MhItem("Kick Gracza", null, null, () -> runWithInput("kick ", " Wyrzucono przez Admina", false)));
            wPl.items.add(new MhItem("Ban Gracza", null, null, () -> runWithInput("ban ", "", false)));
            wPl.items.add(new MhItem("Unban Gracza", null, null, () -> runWithInput("pardon ", "", false)));
            wPl.items.add(new MhItem("Reset Hasła", null, null, () -> runWithInput("resetujhaslo ", "", false)));
            wPl.items.add(new MhItem("Reset Gracza", null, null, () -> runWithInput("resetgracza ", "", false)));
            windows.add(wPl);
        }

        // 6. MC TWEAKS (szybkie ustawienia gry — dziala wszedzie!)
        int fovVal = mc.options.fov().get();
        int rdVal = mc.options.renderDistance().get();
        boolean maxGamma = mc.options.gamma().get() >= 0.95;
        boolean vsyncOn = mc.options.enableVsync().get();
        boolean bobOn = mc.options.bobView().get();
        boolean autoJumpOn = mc.options.autoJump().get();

        MhWindow wTweaks = new MhWindow("MC Tweaks", 0, 0, winW);
        wTweaks.items.add(new MhItem("FOV: " + fovVal, null, null, () -> {
            int next = fovVal < 85 ? 90 : (fovVal < 105 ? 110 : 70);
            mc.options.fov().set(next);
            mc.options.save();
            buildWindows(false);
        }));
        wTweaks.items.add(new MhItem("Render Dist: " + rdVal, null, null, () -> {
            int next = rdVal < 8 ? 8 : (rdVal < 12 ? 12 : (rdVal < 16 ? 16 : (rdVal < 24 ? 24 : 4)));
            mc.options.renderDistance().set(next);
            mc.options.save();
            buildWindows(false);
        }));
        wTweaks.items.add(new MhItem("Max Gamma", null, maxGamma, () -> {
            mc.options.gamma().set(maxGamma ? 0.5 : 1.0);
            mc.options.save();
            buildWindows(false);
        }));
        wTweaks.items.add(new MhItem("V-Sync", null, vsyncOn, () -> {
            mc.options.enableVsync().set(!vsyncOn);
            mc.options.save();
            buildWindows(false);
        }));
        wTweaks.items.add(new MhItem("View Bobbing", null, bobOn, () -> {
            mc.options.bobView().set(!bobOn);
            mc.options.save();
            buildWindows(false);
        }));
        wTweaks.items.add(new MhItem("Auto-Jump", null, autoJumpOn, () -> {
            mc.options.autoJump().set(!autoJumpOn);
            mc.options.save();
            buildWindows(false);
        }));
        if (inWorld) {
            wTweaks.items.add(new MhItem("Reload Chunks", null, null, () -> {
                if (mc.levelRenderer != null) mc.levelRenderer.allChanged();
                SideChatHud.addCard(Component.literal("§b[Client] §fPrzeładowano chunki!"), 0xFF4CC9F0, 3000L);
            }));
        }
        wTweaks.items.add(new MhItem("Reload Packs", null, null, () -> {
            mc.reloadResourcePacks();
            SideChatHud.addCard(Component.literal("§d[Client] §fPrzeładowuję paczki tekstur..."), 0xFF9D4EDD, 3500L);
        }));
        windows.add(wTweaks);

        // 7. CLIENT PRO
        JsonObject hud = ConfigManager.getHudConfig();
        String pos = hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
        int widthVal = hud.has("maxWidth") ? hud.get("maxWidth").getAsInt() : 240;
        String keyLabel = waitingForMenuKey ? "PRESS KEY..." : ConfigManager.getKeyName(ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT));

        MhWindow wVis = new MhWindow("Client Pro", 0, 0, winW);
        wVis.items.add(new MhItem("Panel Scale: " + getPanelScalePercent() + "%", null, null, () -> cyclePanelScale(false)));
        wVis.items.add(new MhItem("Key: " + keyLabel, null, null, () -> {
            waitingForMenuKey = true;
            waitingForBindId = null;
            waitKeyStart = System.currentTimeMillis();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("Theme: " + ConfigManager.getTheme(), null, null, () -> {
            ConfigManager.cycleTheme();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("Opacity: " + ConfigManager.getOpacityPercent() + "%", null, null, () -> {
            ConfigManager.cycleOpacity();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("Cards: " + pos, null, null, () -> {
            ConfigManager.getHudConfig().addProperty("position", "LEFT".equalsIgnoreCase(pos) ? "RIGHT" : "LEFT");
            ConfigManager.save();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("Width: " + widthVal + "px", null, null, () -> {
            ConfigManager.getHudConfig().addProperty("maxWidth", widthVal >= 320 ? 200 : widthVal + 40);
            ConfigManager.save();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("Sort Windows", null, null, () -> buildWindows(true)));
        wVis.items.add(new MhItem("Zwiń/Rozwiń All", null, null, () -> {
            boolean anyOpen = false;
            for (MhWindow w : windows) {
                if (!w.collapsed) {
                    anyOpen = true;
                    break;
                }
            }
            for (MhWindow w : windows) {
                w.collapsed = anyOpen;
            }
        }));
        if (inWorld) {
            wVis.items.add(new MhItem("Test Card", null, null, () ->
                    SideChatHud.addCard(Component.literal("§d[KubolArchia] §fMegaHack UI działa!"), 0xFF000000 | ConfigManager.getThemeAccentRgb(), 6000L)));
        }
        wVis.items.add(new MhItem("Reload JSON", null, null, () -> {
            ConfigManager.load();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("Clear Cards", null, null, SideChatHud::clearCards));
        if (this.parent != null) {
            wVis.items.add(new MhItem("← Wróć do Menu", null, null, this::onClose));
        }
        windows.add(wVis);

        // 8. UTILITY & YT
        MhWindow wUtil = new MhWindow("Utility & YT", 0, 0, winW);
        wUtil.items.add(tItem("Streamer Mode", "utilStreamerMode", false));
        wUtil.items.add(tItem("Hide Nicknames", "utilHideNicknames", false));
        wUtil.items.add(tItem("Chat Mentions", "utilChatMentions", true));
        wUtil.items.add(tItem("Border Flash", "utilBorderFlash", true));
        wUtil.items.add(tItem("AutoGG", "utilAutoGG", false));
        wUtil.items.add(tItem("Lag Detector (TPS)", "utilLagDetector", true));
        if (inWorld) {
            wUtil.items.add(new MhItem("Send Coords", null, null, () -> {
                if (mc.player != null) {
                    mc.player.connection.sendChat(String.format("Kordy: %d, %d, %d",
                            (int) Math.floor(mc.player.getX()),
                            (int) Math.floor(mc.player.getY()),
                            (int) Math.floor(mc.player.getZ())));
                    this.onClose();
                }
            }));
            wUtil.items.add(new MhItem("Copy Coords", null, null, () -> {
                if (mc.player != null) {
                    String coords = String.format("%d %d %d",
                            (int) Math.floor(mc.player.getX()),
                            (int) Math.floor(mc.player.getY()),
                            (int) Math.floor(mc.player.getZ()));
                    mc.keyboardHandler.setClipboard(coords);
                    SideChatHud.addCard(Component.literal("§aSkopiowano kordy: §f" + coords), 0xFF06D6A0, 3500L);
                }
            }));
            wUtil.items.add(new MhItem("Copy Server IP", null, null, () -> {
                ServerData srv = mc.getCurrentServer();
                String ip = (srv != null && srv.ip != null && !srv.ip.isEmpty()) ? srv.ip : "Singleplayer";
                mc.keyboardHandler.setClipboard(ip);
                SideChatHud.addCard(Component.literal("§bSkopiowano IP: §f" + ip), 0xFF4CC9F0, 3500L);
            }));
        }
        wUtil.items.add(new MhItem("+ Add Filter", null, null, () -> {
            String pat = inputBox != null ? inputBox.getValue().trim() : "";
            if (!pat.isEmpty()) {
                ConfigManager.addFilter(pat, "#00F5D4", false);
                inputBox.setValue("");
                SideChatHud.addCard(Component.literal("§aDodano filtr: §f" + pat), 0xFF00F5D4, 4000L);
            }
        }));
        wUtil.items.add(new MhItem("- Del Last Filter", null, null, () -> {
            JsonArray arr = ConfigManager.getFiltersArray();
            if (!arr.isEmpty()) {
                ConfigManager.removeFilter(arr.size() - 1);
                SideChatHud.addCard(Component.literal("§cUsunięto ostatni filtr!"), 0xFFFF4D6D, 4000L);
            }
        }));
        wUtil.items.add(new MhItem("YT: " + (YouTubeChatManager.isRunning() ? "LIVE" : "CONNECT"), null, null, () -> {
            if (YouTubeChatManager.isRunning()) {
                YouTubeChatManager.disconnect();
            } else {
                String raw = inputBox != null ? inputBox.getValue().trim() : "";
                if (raw.contains(";")) {
                    String[] p = raw.split(";", 2);
                    YouTubeChatManager.connect(p[0], p[1]);
                } else {
                    YouTubeChatManager.connect(ConfigManager.getYtApiKey(), raw.isEmpty() ? ConfigManager.getYtVideoId() : raw);
                }
            }
            buildWindows(false);
        }));
        if (inWorld) {
            wUtil.items.add(new MhItem("MEME ALERT XD", null, null, () -> {
                SideChatHud.addCard(Component.literal("§d§l[MEGAHACK] §f9999 IQ u Kubol1627!"), 0xFFB84DFF, 6000L);
                SideChatHud.triggerFlash(0xB84DFF, 800L);
            }));
        }
        windows.add(wUtil);

        if (!resetPos && oldPos.size() == windows.size()) {
            for (int i = 0; i < windows.size(); i++) {
                windows.get(i).x = oldPos.get(i)[0];
                windows.get(i).y = oldPos.get(i)[1];
                windows.get(i).collapsed = oldCol.get(i);
            }
        } else {
            int[] colY = new int[cols];
            Arrays.fill(colY, 8);
            for (MhWindow w : windows) {
                int bestCol = 0;
                for (int c = 1; c < cols; c++) {
                    if (colY[c] < colY[bestCol]) bestCol = c;
                }
                w.x = startX + bestCol * (winW + gap);
                w.y = colY[bestCol];
                int h = 15 + (w.collapsed ? 0 : w.items.size() * 12 + 4);
                colY[bestCol] += h + 6;
            }
        }
    }

    private MhItem tItem(String label, String key, boolean def) {
        boolean cur = ConfigManager.getBool(key, def);
        return new MhItem(label, "toggle:" + key, cur, () -> {
            ConfigManager.setBool(key, !cur);
            buildWindows(false);
        });
    }

    private MhItem cmdItem(String label, String cmd, boolean closeAfter) {
        return new MhItem(label, "cmd:" + cmd, null, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.connection.sendCommand(cmd);
            if (closeAfter) this.onClose();
        });
    }

    private void runWithInput(String prefix, String suffix, boolean closeAfter) {
        String val = inputBox != null ? inputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cWpisz najpierw nick/tekst w pasku na dole!"), 0xFFFF4D6D, 4000L);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(prefix + val + suffix);
        if (closeAfter) this.onClose();
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.9F, 0.18F)
        );
    }

    private int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    private void pollNewKeybind(long window, long now) {
        if ((!waitingForMenuKey && waitingForBindId == null) || window == 0L || now - waitKeyStart < 250L) return;

        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_ESCAPE) == GLFW.GLFW_PRESS) {
            waitingForMenuKey = false;
            waitingForBindId = null;
            buildWindows(false);
            return;
        }

        for (int k = 32; k <= 348; k++) {
            if (k == GLFW.GLFW_KEY_ESCAPE) continue;
            if (GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS) {
                if (waitingForMenuKey) {
                    ConfigManager.setInt("menuKey", k);
                    waitingForMenuKey = false;
                    SideChatHud.addCard(Component.literal("§aNowy klawisz panelu: §e" + ConfigManager.getKeyName(k)), 0xFF06D6A0, 4000L);
                } else if (waitingForBindId != null) {
                    ConfigManager.setKeybind(waitingForBindId, k);
                    SideChatHud.addCard(Component.literal("§aDodano Keybind §e[" + ConfigManager.getKeyName(k) + "]"), 0xFF06D6A0, 4000L);
                    waitingForBindId = null;
                }
                playClick();
                buildWindows(false);
                return;
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // Rysujemy wlasne tlo w render(), zeby super.render() nie zaslanialo okienek
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        long win = GLFW.glfwGetCurrentContext();
        pollNewKeybind(win, now);

        float openT = Math.min(1.0f, (now - openTime) / 200.0f);
        float ease = 1.0f - (float) Math.pow(1.0f - openT, 3);
        int slideY = (int) ((1.0f - ease) * 18);

        int accent = ConfigManager.getThemeAccentRgb();

        if (!isInWorld()) {
            KubolBackgroundRenderer.render(ctx, this.width, this.height, mouseX, mouseY);
        }
        ctx.fill(0, 0, this.width, this.height, withAlpha(0x05050A, 0.45f * ease));

        boolean lmbDown = win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean lmbClicked = lmbDown && !lmbWasDown;
        if (!lmbDown) draggingWin = null;
        lmbWasDown = lmbDown;

        boolean rmbDown = win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean rmbClicked = rmbDown && !rmbWasDown;
        rmbWasDown = rmbDown;

        boolean hoverScaleBtn = mouseX >= scaleBtnX && mouseX <= scaleBtnX + scaleBtnW
                && mouseY >= scaleBtnY && mouseY <= scaleBtnY + scaleBtnH;
        boolean overBottomBar = mouseY >= this.height - 26;

        Runnable pendingAction = null;
        if (hoverScaleBtn && (lmbClicked || rmbClicked)) {
            playClick();
            boolean rev = rmbClicked;
            pendingAction = () -> cyclePanelScale(rev);
        }

        float scale = getPanelScale();
        int vWidth = Math.max(120, (int) (this.width / scale));
        int vHeight = Math.max(100, (int) (this.height / scale));
        int vMouseX = (int) (mouseX / scale);
        int vMouseY = (int) (mouseY / scale);

        if (draggingWin != null) {
            draggingWin.x = Math.max(2, Math.min(vWidth - draggingWin.w - 2, vMouseX - dragOffX));
            draggingWin.y = Math.max(2, Math.min(vHeight - 36, vMouseY - dragOffY));
        }

        boolean blockWinClick = overBottomBar || hoverScaleBtn;
        boolean popupHandled = blockWinClick;

        if (!blockWinClick && ctxBindId != null && lmbClicked) {
            int popW = 86;
            boolean hasBind = ConfigManager.getKeybind(ctxBindId) > 0;
            int popH = hasBind ? 30 : 16;

            boolean inAdd = vMouseX >= ctxX && vMouseX <= ctxX + popW && vMouseY >= ctxY && vMouseY < ctxY + 15;
            boolean inRem = hasBind && vMouseX >= ctxX && vMouseX <= ctxX + popW && vMouseY >= ctxY + 15 && vMouseY <= ctxY + popH;

            if (inAdd) {
                waitingForBindId = ctxBindId;
                waitingForMenuKey = false;
                waitKeyStart = now;
                ctxBindId = null;
                playClick();
                popupHandled = true;
            } else if (inRem) {
                ConfigManager.removeKeybind(ctxBindId);
                SideChatHud.addCard(Component.literal("§cUsunięto Keybind dla §f" + ctxLabel), 0xFFFF4D6D, 3500L);
                ctxBindId = null;
                playClick();
                popupHandled = true;
            } else {
                ctxBindId = null;
            }
        }

        ctx.pose().pushMatrix();
        ctx.pose().scale(scale, scale);

        int headerH = 15;
        int rowH = 12;

        for (MhWindow w : new ArrayList<>(windows)) {
            int wx = w.x;
            int wy = w.y + slideY;

            boolean hHead = !blockWinClick && vMouseX >= wx && vMouseX <= wx + w.w && vMouseY >= wy && vMouseY <= wy + headerH;
            boolean hCollapse = !blockWinClick && vMouseX >= wx && vMouseX <= wx + 15 && vMouseY >= wy && vMouseY <= wy + headerH;

            ctx.fill(wx, wy, wx + w.w, wy + headerH, withAlpha(accent, 0.94f * ease));
            ctx.drawString(this.font, w.collapsed ? "+" : "-", wx + 5, wy + 4, withAlpha(0xFFFFFF, ease), false);
            ctx.drawCenteredString(this.font, w.title, wx + w.w / 2 + 3, wy + 4, withAlpha(0xFFFFFF, ease));

            if (!popupHandled && lmbClicked && hCollapse) {
                w.collapsed = !w.collapsed;
                playClick();
            } else if (!popupHandled && lmbClicked && hHead) {
                draggingWin = w;
                dragOffX = vMouseX - w.x;
                dragOffY = vMouseY - w.y;
            }

            if (w.collapsed) continue;

            int bodyH = w.items.size() * rowH + 4;
            ctx.fill(wx, wy + headerH, wx + w.w, wy + headerH + bodyH, withAlpha(0x16161E, 0.90f * ease));
            ctx.fill(wx, wy + headerH + bodyH - 1, wx + w.w, wy + headerH + bodyH, withAlpha(accent, 0.5f * ease));

            int ry = wy + headerH + 2;
            for (MhItem item : w.items) {
                boolean hRow = !blockWinClick && vMouseX >= wx && vMouseX <= wx + w.w && vMouseY >= ry && vMouseY < ry + rowH;
                boolean isOn = Boolean.TRUE.equals(item.state);

                if (hRow) {
                    ctx.fill(wx + 1, ry, wx + w.w - 1, ry + rowH, withAlpha(0x2A2A3B, 0.95f * ease));
                }
                if (isOn) {
                    ctx.fill(wx + 1, ry + 1, wx + 3, ry + rowH - 1, withAlpha(accent, ease));
                }

                int txtCol = isOn ? accent : (hRow ? 0xFFFFFF : 0xD2D6E6);
                ctx.drawString(this.font, item.label, wx + 6, ry + 2, withAlpha(txtCol, ease), false);

                if (item.bindId != null) {
                    String badge = null;
                    if (item.bindId.equals(waitingForBindId)) {
                        badge = "[...]";
                    } else {
                        int code = ConfigManager.getKeybind(item.bindId);
                        if (code > 0) badge = "[" + ConfigManager.getKeyName(code) + "]";
                    }
                    if (badge != null) {
                        int bw = this.font.width(badge);
                        ctx.drawString(this.font, badge, wx + w.w - bw - 3, ry + 2, withAlpha(0xFFD166, ease), false);
                    }
                }

                if (!popupHandled && lmbClicked && hRow && pendingAction == null) {
                    playClick();
                    pendingAction = item.action;
                } else if (!blockWinClick && rmbClicked && hRow && item.bindId != null) {
                    ctxBindId = item.bindId;
                    ctxLabel = item.label;
                    ctxX = Math.min(vWidth - 90, vMouseX);
                    ctxY = Math.min(vHeight - 55, vMouseY);
                    playClick();
                }
                ry += rowH;
            }
        }

        if (ctxBindId != null) {
            int popW = 86;
            boolean hasBind = ConfigManager.getKeybind(ctxBindId) > 0;
            int popH = hasBind ? 30 : 16;

            ctx.fill(ctxX - 1, ctxY - 1, ctxX + popW + 1, ctxY + popH + 1, withAlpha(accent, 0.95f));
            ctx.fill(ctxX, ctxY, ctxX + popW, ctxY + popH, 0xF212121A);

            boolean hAdd = vMouseX >= ctxX && vMouseX <= ctxX + popW && vMouseY >= ctxY && vMouseY < ctxY + 15;
            ctx.fill(ctxX, ctxY, ctxX + popW, ctxY + 15, hAdd ? withAlpha(accent, 0.35f) : 0x00000000);
            ctx.drawString(this.font, hasBind ? "Change Keybind" : "Add Keybind", ctxX + 5, ctxY + 4, 0xFFFFFFFF, false);

            if (hasBind) {
                boolean hRem = vMouseX >= ctxX && vMouseX <= ctxX + popW && vMouseY >= ctxY + 15 && vMouseY <= ctxY + popH;
                ctx.fill(ctxX, ctxY + 15, ctxX + popW, ctxY + popH, hRem ? 0x66FF4D6D : 0x00000000);
                ctx.drawString(this.font, "Remove Keybind", ctxX + 5, ctxY + 19, 0xFFFF6B81, false);
            }
        }

        ctx.pose().popMatrix();

        // Szybki przycisk zmiany skali panelu obok paska Input
        KubolUiRenderer.drawButton(
                ctx, this.font, scaleBtnX, scaleBtnY, scaleBtnW, scaleBtnH,
                Component.literal("§7Scale: §f" + getPanelScalePercent() + "%"),
                hoverScaleBtn ? 1f : 0f, true, accent, false, ease
        );

        if (pendingAction != null) {
            pendingAction.run();
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
