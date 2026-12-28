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

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminPanelScreen extends Screen {
    private static final int[] SCALE_STEPS = {100, 85, 75, 65, 55};

    private static class SubOpt {
        final String label;
        final int color;
        final boolean closePopup;
        final Runnable action;

        SubOpt(String label, int color, boolean closePopup, Runnable action) {
            this.label = label;
            this.color = color;
            this.closePopup = closePopup;
            this.action = action;
        }
    }

    private static class MhItem {
        final String id;
        final String label;
        final String bindId;
        final Boolean state;
        final Runnable action;
        final List<SubOpt> subOptions = new ArrayList<>();
        String desc = null;

        MhItem(String id, String label, String bindId, Boolean state, Runnable action) {
            this.id = id;
            this.label = label;
            this.bindId = bindId;
            this.state = state;
            this.action = action;
        }

        MhItem desc(String d) {
            this.desc = d;
            return this;
        }

        MhItem sub(String label, Runnable action) {
            this.subOptions.add(new SubOpt(label, 0xFFE6ECFF, false, action));
            return this;
        }

        MhItem sub(String label, int color, boolean closePopup, Runnable action) {
            this.subOptions.add(new SubOpt(label, color, closePopup, action));
            return this;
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
    private final Map<String, MhItem> itemIndex = new HashMap<>();
    private MhWindow draggingWin = null;
    private int dragOffX = 0, dragOffY = 0;

    private long openTime;
    private boolean lmbWasDown = true;
    private boolean rmbWasDown = false;

    private boolean waitingForMenuKey = false;
    private String waitingForBindId = null;
    private long waitKeyStart = 0L;

    private MhItem ctxItem = null;
    private String ctxItemId = null;
    private int ctxX = 0, ctxY = 0;

    private EditBox searchBox;
    private EditBox inputBox;
    private int scaleBtnX, scaleBtnY, scaleBtnW, scaleBtnH;
    private int scrollY = 0;
    private int totalOptionCount = 0;

    public AdminPanelScreen() {
        this(null);
    }

    public AdminPanelScreen(Screen parent) {
        super(Component.literal("KUBOLARCHIA REMASTERED MEGAHACK"));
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
        this.scrollY = 0;
        boolean inWorld = isInWorld();
        boolean isAdmin = hasAdminAccess();

        this.scaleBtnW = 68;
        this.scaleBtnH = 16;
        int totalW = Math.min(540, this.width - 16);
        int searchW = Math.min(115, Math.max(75, totalW / 4));
        int barW = Math.max(100, totalW - searchW - this.scaleBtnW - 12);
        int startBarX = (this.width - totalW) / 2;
        int barY = this.height - 22;

        String prevSearch = this.searchBox != null ? this.searchBox.getValue() : "";
        String prevInput = this.inputBox != null ? this.inputBox.getValue() : "";

        this.searchBox = new EditBox(this.font, startBarX, barY, searchW, 16, Component.literal("Szukaj"));
        this.searchBox.setMaxLength(40);
        this.searchBox.setValue(prevSearch);
        this.searchBox.setHint(Component.literal("Szukaj opcji..."));
        this.searchBox.setResponder(s -> {
            this.scrollY = 0;
            buildWindows(true);
        });
        this.addRenderableWidget(this.searchBox);

        this.inputBox = new EditBox(this.font, startBarX + searchW + 6, barY, barW, 16, Component.literal("Input"));
        this.inputBox.setMaxLength(160);
        this.inputBox.setValue(prevInput);
        this.inputBox.setHint(Component.literal(
                !inWorld
                        ? "Menu Mode  |  PPM na opcji = Pod-opcje + Keybind  |  Scroll = Przewijaj"
                        : (isAdmin
                        ? "Input: nick / tekst / filtr / YT  |  PPM = Pod-opcje + Keybind!"
                        : "Input: filtr / tekst / YT  |  PPM na opcji = Pod-opcje + Keybind!")
        ));
        this.addRenderableWidget(this.inputBox);

        this.scaleBtnX = startBarX + searchW + 6 + barW + 6;
        this.scaleBtnY = barY;

        buildWindows(true);
    }

    private void buildWindows(boolean resetPos) {
        Map<String, int[]> oldPosByTitle = new HashMap<>();
        Map<String, Boolean> oldColByTitle = new HashMap<>();
        if (!resetPos && !windows.isEmpty()) {
            for (MhWindow w : windows) {
                oldPosByTitle.put(w.title, new int[]{w.x, w.y});
                oldColByTitle.put(w.title, w.collapsed);
            }
        }
        windows.clear();
        itemIndex.clear();

        Minecraft mc = Minecraft.getInstance();
        boolean inWorld = isInWorld();
        float scale = getPanelScale();
        int vWidth = Math.max(120, (int) (this.width / scale));

        int winW = 114;
        int gap = 5;
        int cols = Math.max(1, (vWidth - 12) / (winW + gap));
        int startX = 8;

        List<MhWindow> rawWindows = new ArrayList<>();

        // ==================== 1. HUD MODS ====================
        MhWindow wHud = new MhWindow("HUD Mods", 0, 0, winW);
        if (inWorld) {
            wHud.items.add(new MhItem("hud_edit", "Edit HUD (Drag)", null, null, () -> mc.setScreen(new HudEditorScreen()))
                    .desc("Przeciągaj widgety myszką")
                    .sub("Reset Pozycji All", 0xFFFF6B81, true, () -> {
                        ConfigManager.resetWidgetPositions();
                        SideChatHud.addCard(Component.literal("§aZresetowano pozycje HUD!"), 0xFF06D6A0, 3000L);
                    }));
        }
        wHud.items.add(tItem("SideChat HUD", "enabled", true)
                .desc("Boczne powiadomienia czatu")
                .sub("Strona: LEFT", () -> { ConfigManager.getHudConfig().addProperty("position", "LEFT"); ConfigManager.save(); buildWindows(false); })
                .sub("Strona: RIGHT", () -> { ConfigManager.getHudConfig().addProperty("position", "RIGHT"); ConfigManager.save(); buildWindows(false); })
                .sub("Max Kart +1", () -> { ConfigManager.setMaxCards(ConfigManager.getMaxCards() + 1); buildWindows(false); })
                .sub("Max Kart -1", () -> { ConfigManager.setMaxCards(ConfigManager.getMaxCards() - 1); buildWindows(false); })
                .sub("Wyczyść Karty", 0xFFFF6B81, true, SideChatHud::clearCards));
        wHud.items.add(tItem("Auto-Filtry SMP", "kubolAutoFilters", true).desc("Wbudowane filtry KubolArchia"));
        wHud.items.add(widgetItem("Watermark", "hudWatermark", true, "wm"));
        wHud.items.add(widgetItem("FPS Counter", "hudFps", true, "stats"));
        wHud.items.add(widgetItem("CPS Counter", "hudCps", true, "stats"));
        wHud.items.add(widgetItem("Ping Display", "hudPing", true, "stats"));
        wHud.items.add(widgetItem("Kordy XYZ", "hudCoords", true, "coords"));
        wHud.items.add(widgetItem("Item Durability", "hudItemDurability", true, "dur"));
        wHud.items.add(widgetItem("Keystrokes", "hudKeystrokes", true, "keys"));
        wHud.items.add(widgetItem("Biome Display", "hudBiome", false, "biome"));
        wHud.items.add(widgetItem("RAM Usage %", "hudRam", false, "ram"));
        wHud.items.add(widgetItem("Server IP", "hudServerIp", false, "ip"));
        wHud.items.add(widgetItem("Armor %", "hudArmor", false, "armor"));
        wHud.items.add(widgetItem("Speedometer BPS", "hudBps", false, "extra"));
        wHud.items.add(widgetItem("Clock", "hudClock", false, "extra"));
        wHud.items.add(widgetItem("Session Time", "hudSessionTime", false, "extra"));
        wHud.items.add(widgetItem("Online Players", "hudOnline", false, "extra"));
        wHud.items.add(tItem("Progress Bar", "showProgressBar", true).desc("Pasek czasu na kartach"));
        wHud.items.add(tItem("Card Sounds", "soundsEnabled", true)
                .sub("Pitch: Niski", () -> ConfigManager.setSoundPitch(90))
                .sub("Pitch: Normal", () -> ConfigManager.setSoundPitch(135))
                .sub("Pitch: Wysoki", () -> ConfigManager.setSoundPitch(185)));
        wHud.items.add(new MhItem("hud_reset_all", "Reset HUD Pos", null, null, () -> {
            ConfigManager.resetWidgetPositions();
            SideChatHud.addCard(Component.literal("§aZresetowano wszystkie widgety!"), 0xFF06D6A0, 3000L);
        }).desc("Przywraca domyślny układ HUD"));
        rawWindows.add(wHud);

        // ==================== 2. KUBOL SMP ====================
        if (inWorld) {
            MhWindow wSmp = new MhWindow("Kubol SMP", 0, 0, winW);
            wSmp.items.add(cmdItem("/menu", "menu", true));
            wSmp.items.add(cmdItem("/sklep", "sklep", true));
            wSmp.items.add(cmdItem("/sell", "sell", true));
            wSmp.items.add(cmdItem("/sell all", "sell all", false));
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
            wSmp.items.add(cmdItem("/sethome", "sethome", false));
            wSmp.items.add(cmdItem("/dzialka", "dzialka", true));
            wSmp.items.add(cmdItem("/kit", "kit", true));
            wSmp.items.add(cmdItem("/warp", "warp", true));
            wSmp.items.add(cmdItem("/klan", "klan", true));
            wSmp.items.add(cmdItem("/baltop", "baltop", true));
            wSmp.items.add(cmdItem("/kosz", "kosz", true));
            wSmp.items.add(cmdItem("/tpaccept", "tpaccept", false));
            wSmp.items.add(inputCmdItem("/tpa (Input)", "tpa ", "", false));
            wSmp.items.add(cmdItem("/napraw wszystko", "napraw wszystko", false));
            rawWindows.add(wSmp);
        }

        // ==================== 3-5. ADMIN / WORLD / PLAYERS (OP ONLY) ====================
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
            wAdm.items.add(cmdItem("Vanish (/v)", "v", false));
            wAdm.items.add(cmdItem("Fly (/fly)", "fly", false));
            wAdm.items.add(cmdItem("God (/god)", "god", false));
            wAdm.items.add(cmdItem("Feed (/feed)", "feed", false));
            wAdm.items.add(cmdItem("Clear Drops", "kill @e[type=item]", false));
            wAdm.items.add(cmdItem("Whitelist ON", "whitelist on", false));
            wAdm.items.add(cmdItem("Whitelist OFF", "whitelist off", false));
            wAdm.items.add(cmdItem("Save World", "save-all", false));
            rawWindows.add(wAdm);

            MhWindow wWorld = new MhWindow("World & GM", 0, 0, winW);
            wWorld.items.add(cmdItem("GM Creative", "gamemode creative", false));
            wWorld.items.add(cmdItem("GM Survival", "gamemode survival", false));
            wWorld.items.add(cmdItem("GM Spectator", "gamemode spectator", false));
            wWorld.items.add(cmdItem("GM Adventure", "gamemode adventure", false));
            wWorld.items.add(cmdItem("Czas: Dzień", "time set day", false));
            wWorld.items.add(cmdItem("Czas: Południe", "time set noon", false));
            wWorld.items.add(cmdItem("Czas: Zachód", "time set sunset", false));
            wWorld.items.add(cmdItem("Czas: Noc", "time set night", false));
            wWorld.items.add(cmdItem("Pogoda: Czysto", "weather clear", false));
            wWorld.items.add(cmdItem("Pogoda: Deszcz", "weather rain", false));
            wWorld.items.add(cmdItem("Pogoda: Burza", "weather thunder", false));
            wWorld.items.add(cmdItem("Night Vision", "effect give @s night_vision infinite 0 true", false));
            wWorld.items.add(cmdItem("Speed V", "effect give @s speed 300 4 true", false));
            wWorld.items.add(cmdItem("Speed X", "effect give @s speed 300 9 true", false));
            wWorld.items.add(cmdItem("Jump Boost V", "effect give @s jump_boost 300 4 true", false));
            wWorld.items.add(cmdItem("Haste V", "effect give @s haste 300 4 true", false));
            wWorld.items.add(cmdItem("Strength X", "effect give @s strength 300 9 true", false));
            wWorld.items.add(cmdItem("Resistance V", "effect give @s resistance 300 4 true", false));
            wWorld.items.add(cmdItem("Invisibility", "effect give @s invisibility infinite 0 true", false));
            wWorld.items.add(cmdItem("Ulecz Siebie", "effect give @s instant_health 1 10 true", false));
            wWorld.items.add(cmdItem("Clear Effects", "effect clear @s", false));
            wWorld.items.add(cmdItem("Scale: 0.3 (Mini)", "attribute @s minecraft:scale base set 0.3", false));
            wWorld.items.add(cmdItem("Scale: 1.0 (Norm)", "attribute @s minecraft:scale base set 1", false));
            wWorld.items.add(cmdItem("Scale: 3.0 (Big)", "attribute @s minecraft:scale base set 3", false));
            wWorld.items.add(cmdItem("Daj Barrier", "give @s barrier", false));
            wWorld.items.add(cmdItem("Daj Cmd Block", "give @s command_block", false));
            wWorld.items.add(cmdItem("Daj Debug Stick", "give @s debug_stick", false));
            wWorld.items.add(cmdItem("Daj Light Block", "give @s light", false));
            rawWindows.add(wWorld);

            MhWindow wPl = new MhWindow("Players", 0, 0, winW);
            wPl.items.add(inputCmdItem("Alert (Input)", "alert ", "", false));
            wPl.items.add(inputCmdItem("Broadcast Say", "say ", "", false));
            wPl.items.add(inputCmdItem("TP do Gracza", "tp @s ", "", true));
            wPl.items.add(inputCmdItem("TP Gracza tu", "tp ", " @s", false));
            wPl.items.add(cmdItem("TP All do mnie", "tp @a @s", false));
            wPl.items.add(inputCmdItem("Spectate", "spectate ", "", true));
            wPl.items.add(inputCmdItem("Invsee", "invsee ", "", true));
            wPl.items.add(inputCmdItem("Endersee", "endersee ", "", true));
            wPl.items.add(inputCmdItem("Piorun XD", "execute at ", " run summon lightning_bolt", false));
            wPl.items.add(inputCmdItem("Levitation XD", "effect give ", " levitation 10 2", false));
            wPl.items.add(inputCmdItem("Freeze (Slow)", "effect give ", " slowness 30 255", false));
            wPl.items.add(inputCmdItem("Blindness", "effect give ", " blindness 20 1", false));
            wPl.items.add(inputCmdItem("Nausea XD", "effect give ", " nausea 20 2", false));
            wPl.items.add(inputCmdItem("Mini Gracz", "attribute ", " minecraft:scale base set 0.4", false));
            wPl.items.add(inputCmdItem("Giant Gracz", "attribute ", " minecraft:scale base set 3", false));
            wPl.items.add(inputCmdItem("Reset Scale", "attribute ", " minecraft:scale base set 1", false));
            wPl.items.add(inputCmdItem("Give +10K$", "dajhajs ", " 10000", false));
            wPl.items.add(inputCmdItem("Give +100K$", "dajhajs ", " 100000", false));
            wPl.items.add(inputCmdItem("Give +1M$", "dajhajs ", " 1000000", false));
            wPl.items.add(inputCmdItem("Give +10M$", "dajhajs ", " 10000000", false));
            wPl.items.add(inputCmdItem("Troll Menu", "troll ", "", true));
            wPl.items.add(inputCmdItem("Sprawdzarka", "sprawdzarka ", " xray", false));
            wPl.items.add(inputCmdItem("Czysty", "czysty ", "", false));
            wPl.items.add(inputCmdItem("Klucz Epicki", "dajklucz ", " Epicki", false));
            wPl.items.add(inputCmdItem("Klucz Legend.", "dajklucz ", " Legendarny", false));
            wPl.items.add(inputCmdItem("Klucz Mityczny", "dajklucz ", " Mityczny", false));
            wPl.items.add(inputCmdItem("Staty Gracza", "staty ", "", true));
            wPl.items.add(inputCmdItem("Clear EQ", "clear ", "", false));
            wPl.items.add(inputCmdItem("Kill Gracza", "kill ", "", false));
            wPl.items.add(inputCmdItem("Kick Gracza", "kick ", " Wyrzucono przez Admina", false));
            wPl.items.add(inputCmdItem("Ban Gracza", "ban ", "", false));
            wPl.items.add(inputCmdItem("Unban Gracza", "pardon ", "", false));
            wPl.items.add(inputCmdItem("Reset Hasła", "resetujhaslo ", "", false));
            wPl.items.add(inputCmdItem("Reset Gracza", "resetgracza ", "", false));
            rawWindows.add(wPl);
        }

        // ==================== 6. MC TWEAKS (FULL CONTROL + PPM) ====================
        int fovVal = mc.options.fov().get();
        int rdVal = mc.options.renderDistance().get();
        int simVal = mc.options.simulationDistance().get();
        int fpsVal = mc.options.framerateLimit().get();
        boolean maxGamma = mc.options.gamma().get() >= 0.95;
        boolean vsyncOn = mc.options.enableVsync().get();
        boolean bobOn = mc.options.bobView().get();
        boolean autoJumpOn = mc.options.autoJump().get();
        boolean toggleSprintOn = mc.options.toggleSprint().get();
        boolean toggleCrouchOn = mc.options.toggleCrouch().get();
        boolean shadowsOn = mc.options.entityShadows().get();
        boolean subtitlesOn = mc.options.showSubtitles().get();
        boolean rawMouseOn = mc.options.rawMouseInput().get();
        boolean reduceDebugOn = mc.options.reducedDebugInfo().get();
        boolean hideLightningOn = mc.options.hideLightningFlash().get();
        int fovFxPct = (int) Math.round(mc.options.fovEffectScale().get() * 100);
        int scrFxPct = (int) Math.round(mc.options.screenEffectScale().get() * 100);
        int dmgTiltPct = (int) Math.round(mc.options.damageTiltStrength().get() * 100);
        int darkPct = (int) Math.round(mc.options.darknessEffectScale().get() * 100);
        int glintSpdPct = (int) Math.round(mc.options.glintSpeed().get() * 100);
        int glintStrPct = (int) Math.round(mc.options.glintStrength().get() * 100);
        int sensPct = (int) Math.round(mc.options.sensitivity().get() * 200);
        int chatOpPct = (int) Math.round(mc.options.chatOpacity().get() * 100);
        int chatScPct = (int) Math.round(mc.options.chatScale().get() * 100);

        MhWindow wTweaks = new MhWindow("MC Tweaks", 0, 0, winW);
        wTweaks.items.add(new MhItem("tw_fov", "FOV: " + fovVal, null, null, () -> setFov(fovVal < 85 ? 90 : (fovVal < 105 ? 110 : 70)))
                .desc("Pole widzenia (30-110)")
                .sub("-5 FOV", () -> setFov(mc.options.fov().get() - 5))
                .sub("+5 FOV", () -> setFov(mc.options.fov().get() + 5))
                .sub("Normal (70)", () -> setFov(70))
                .sub("PvP (90)", () -> setFov(90))
                .sub("Quake Pro (110)", () -> setFov(110)));

        wTweaks.items.add(new MhItem("tw_rd", "Render Dist: " + rdVal, null, null, () ->
                setRenderDist(rdVal < 8 ? 8 : (rdVal < 12 ? 12 : (rdVal < 16 ? 16 : (rdVal < 24 ? 24 : 4)))))
                .desc("Zasięg renderowania chunków")
                .sub("-2 Chunki", () -> setRenderDist(mc.options.renderDistance().get() - 2))
                .sub("+2 Chunki", () -> setRenderDist(mc.options.renderDistance().get() + 2))
                .sub("Ultra FPS (4)", () -> setRenderDist(4))
                .sub("Normal (12)", () -> setRenderDist(12))
                .sub("Far (20)", () -> setRenderDist(20)));

        wTweaks.items.add(new MhItem("tw_sim", "Sim Dist: " + simVal, null, null, () ->
                setSimDist(simVal < 8 ? 8 : (simVal < 12 ? 12 : 5)))
                .sub("-1 Sim", () -> setSimDist(mc.options.simulationDistance().get() - 1))
                .sub("+1 Sim", () -> setSimDist(mc.options.simulationDistance().get() + 1))
                .sub("Min (5)", () -> setSimDist(5))
                .sub("Standard (12)", () -> setSimDist(12)));

        wTweaks.items.add(new MhItem("tw_fps", "Max FPS: " + (fpsVal >= 260 ? "UNL" : fpsVal), null, null, () ->
                setFpsLimit(fpsVal < 120 ? 120 : (fpsVal < 240 ? 240 : (fpsVal < 260 ? 260 : 60))))
                .sub("60 FPS", () -> setFpsLimit(60))
                .sub("120 FPS", () -> setFpsLimit(120))
                .sub("144 FPS", () -> setFpsLimit(144))
                .sub("240 FPS", () -> setFpsLimit(240))
                .sub("Unlimited", 0xFF06D6A0, false, () -> setFpsLimit(260)));

        wTweaks.items.add(new MhItem("tw_gamma", "Max Gamma", null, maxGamma, () -> setGamma(maxGamma ? 0.5 : 1.0))
                .sub("Ciemno (0%)", () -> setGamma(0.0))
                .sub("Normal (50%)", () -> setGamma(0.5))
                .sub("Jasno (100%)", () -> setGamma(1.0)));

        wTweaks.items.add(mcBoolItem("tw_vsync", "V-Sync", vsyncOn, () -> mc.options.enableVsync().set(!vsyncOn)));
        wTweaks.items.add(mcBoolItem("tw_bob", "View Bobbing", bobOn, () -> mc.options.bobView().set(!bobOn)));
        wTweaks.items.add(mcBoolItem("tw_autojump", "Auto-Jump", autoJumpOn, () -> mc.options.autoJump().set(!autoJumpOn)));
        wTweaks.items.add(mcBoolItem("tw_tsprint", "Toggle Sprint", toggleSprintOn, () -> mc.options.toggleSprint().set(!toggleSprintOn)));
        wTweaks.items.add(mcBoolItem("tw_tcrouch", "Toggle Crouch", toggleCrouchOn, () -> mc.options.toggleCrouch().set(!toggleCrouchOn)));
        wTweaks.items.add(mcBoolItem("tw_shadows", "Entity Shadows", shadowsOn, () -> mc.options.entityShadows().set(!shadowsOn)));
        wTweaks.items.add(mcBoolItem("tw_subs", "Subtitles", subtitlesOn, () -> mc.options.showSubtitles().set(!subtitlesOn)));
        wTweaks.items.add(mcBoolItem("tw_rawmouse", "Raw Mouse", rawMouseOn, () -> mc.options.rawMouseInput().set(!rawMouseOn)));
        wTweaks.items.add(mcBoolItem("tw_lightning", "Hide Lightning", hideLightningOn, () -> mc.options.hideLightningFlash().set(!hideLightningOn)));
        wTweaks.items.add(mcBoolItem("tw_rdebug", "Reduce F3", reduceDebugOn, () -> mc.options.reducedDebugInfo().set(!reduceDebugOn)));
        wTweaks.items.add(mcBoolItem("tw_smoothcam", "Smooth Camera", mc.options.smoothCamera, () -> mc.options.smoothCamera = !mc.options.smoothCamera));
        wTweaks.items.add(mcBoolItem("tw_tooltips", "Adv. Tooltips", mc.options.advancedItemTooltips, () -> mc.options.advancedItemTooltips = !mc.options.advancedItemTooltips));
        wTweaks.items.add(mcBoolItem("tw_pauselost", "Pause Unfocus", mc.options.pauseOnLostFocus, () -> mc.options.pauseOnLostFocus = !mc.options.pauseOnLostFocus));

        wTweaks.items.add(doubleOptItem("tw_fovfx", "FOV Effects: " + fovFxPct + "%", mc.options.fovEffectScale().get(),
                v -> { mc.options.fovEffectScale().set(v); mc.options.save(); buildWindows(false); }));
        wTweaks.items.add(doubleOptItem("tw_scrfx", "Distortion: " + scrFxPct + "%", mc.options.screenEffectScale().get(),
                v -> { mc.options.screenEffectScale().set(v); mc.options.save(); buildWindows(false); }));
        wTweaks.items.add(doubleOptItem("tw_dmgtilt", "Dmg Tilt: " + dmgTiltPct + "%", mc.options.damageTiltStrength().get(),
                v -> { mc.options.damageTiltStrength().set(v); mc.options.save(); buildWindows(false); }));
        wTweaks.items.add(doubleOptItem("tw_dark", "Darkness: " + darkPct + "%", mc.options.darknessEffectScale().get(),
                v -> { mc.options.darknessEffectScale().set(v); mc.options.save(); buildWindows(false); }));
        wTweaks.items.add(doubleOptItem("tw_glintspd", "Glint Spd: " + glintSpdPct + "%", mc.options.glintSpeed().get(),
                v -> { mc.options.glintSpeed().set(v); mc.options.save(); buildWindows(false); }));
        wTweaks.items.add(doubleOptItem("tw_glintstr", "Glint Str: " + glintStrPct + "%", mc.options.glintStrength().get(),
                v -> { mc.options.glintStrength().set(v); mc.options.save(); buildWindows(false); }));

        wTweaks.items.add(new MhItem("tw_sens", "Mouse Sens: " + sensPct + "%", null, null, () -> setSens(mc.options.sensitivity().get() >= 0.75 ? 0.25 : mc.options.sensitivity().get() + 0.15))
                .sub("-5% Sens", () -> setSens(mc.options.sensitivity().get() - 0.025))
                .sub("+5% Sens", () -> setSens(mc.options.sensitivity().get() + 0.025))
                .sub("Low (50%)", () -> setSens(0.25))
                .sub("Normal (100%)", () -> setSens(0.5))
                .sub("Fast (150%)", () -> setSens(0.75)));

        wTweaks.items.add(doubleOptItem("tw_chatop", "Chat Opac: " + chatOpPct + "%", mc.options.chatOpacity().get(),
                v -> { mc.options.chatOpacity().set(v); mc.options.save(); buildWindows(false); }));
        wTweaks.items.add(doubleOptItem("tw_chatsc", "Chat Scale: " + chatScPct + "%", mc.options.chatScale().get(),
                v -> { mc.options.chatScale().set(v); mc.options.save(); buildWindows(false); }));

        if (inWorld) {
            wTweaks.items.add(new MhItem("tw_chunks", "Reload Chunks", null, null, () -> {
                if (mc.levelRenderer != null) mc.levelRenderer.allChanged();
                SideChatHud.addCard(Component.literal("§b[Client] §fPrzeładowano chunki!"), 0xFF4CC9F0, 3000L);
            }));
        }
        wTweaks.items.add(new MhItem("tw_packs", "Reload Packs", null, null, () -> {
            mc.reloadResourcePacks();
            SideChatHud.addCard(Component.literal("§d[Client] §fPrzeładowuję paczki tekstur..."), 0xFF9D4EDD, 3500L);
        }));
        rawWindows.add(wTweaks);

        // ==================== 7. REMASTERED UI / CLIENT PRO ====================
        JsonObject hud = ConfigManager.getHudConfig();
        String pos = hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
        int widthVal = hud.has("maxWidth") ? hud.get("maxWidth").getAsInt() : 240;
        String keyLabel = waitingForMenuKey ? "PRESS KEY..." : ConfigManager.getKeyName(ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT));

        MhWindow wVis = new MhWindow("Remastered UI", 0, 0, winW);

        MhItem themeItem = new MhItem("ui_theme", "Theme: " + ConfigManager.getTheme(), null, null, () -> {
            ConfigManager.cycleTheme();
            buildWindows(false);
        }).desc("12 motywów kolorystycznych");
        for (String t : ConfigManager.getAllThemes()) {
            themeItem.sub("Motyw: " + t, 0xFFE6ECFF, false, () -> {
                ConfigManager.setTheme(t);
                buildWindows(false);
            });
        }
        wVis.items.add(themeItem);

        MhItem styleItem = new MhItem("ui_style", "Style: " + ConfigManager.getPanelStyle(), null, null, () -> {
            ConfigManager.cyclePanelStyle();
            buildWindows(false);
        }).desc("Styl tła okienek");
        for (String st : ConfigManager.getPanelStyles()) {
            styleItem.sub("Styl: " + st, 0xFFE6ECFF, false, () -> {
                ConfigManager.setString("panelStyle", st);
                buildWindows(false);
            });
        }
        wVis.items.add(styleItem);

        MhItem scaleItem = new MhItem("ui_scale", "Panel Scale: " + getPanelScalePercent() + "%", null, null, () -> cyclePanelScale(false));
        for (int s : SCALE_STEPS) {
            scaleItem.sub("Skala " + s + "%", 0xFFE6ECFF, false, () -> {
                ConfigManager.setInt("panelScale", s);
                buildWindows(true);
            });
        }
        wVis.items.add(scaleItem);

        wVis.items.add(tItem("Panel Glow", "panelGlow", true).desc("Neonowe obramówki okien"));
        wVis.items.add(tItem("Rainbow Headers", "rainbowHeaders", false).desc("Tęczowe nagłówki okien"));
        wVis.items.add(tItem("UI Animations", "remasteredAnimations", true).desc("Animacje w menu i opcjach"));
        wVis.items.add(tItem("Hover Glow", "remasteredHoverGlow", true).desc("Neonowy hover przycisków"));
        wVis.items.add(tItem("Click Sounds", "panelSounds", true)
                .sub("Pitch: Bass (70%)", () -> { ConfigManager.setSoundPitch(70); playClick(); })
                .sub("Pitch: Normal (125%)", () -> { ConfigManager.setSoundPitch(125); playClick(); })
                .sub("Pitch: Sharp (175%)", () -> { ConfigManager.setSoundPitch(175); playClick(); })
                .sub("Pitch: Max (200%)", () -> { ConfigManager.setSoundPitch(200); playClick(); }));

        wVis.items.add(new MhItem("ui_menukey", "Key: " + keyLabel, null, null, () -> {
            waitingForMenuKey = true;
            waitingForBindId = null;
            waitKeyStart = System.currentTimeMillis();
            buildWindows(false);
        }).sub("Reset -> RSHIFT", () -> {
            ConfigManager.setInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT);
            buildWindows(false);
        }));

        wVis.items.add(new MhItem("ui_opacity", "Opacity: " + ConfigManager.getOpacityPercent() + "%", null, null, () -> {
            ConfigManager.cycleOpacity();
            buildWindows(false);
        })
                .sub("45% (Glass)", () -> { ConfigManager.setInt("opacity", 45); buildWindows(false); })
                .sub("70% (Mid)", () -> { ConfigManager.setInt("opacity", 70); buildWindows(false); })
                .sub("88% (Default)", () -> { ConfigManager.setInt("opacity", 88); buildWindows(false); })
                .sub("100% (Solid)", () -> { ConfigManager.setInt("opacity", 100); buildWindows(false); }));

        wVis.items.add(new MhItem("ui_maxcards", "Max Cards: " + ConfigManager.getMaxCards(), null, null, () -> {
            int cur = ConfigManager.getMaxCards();
            ConfigManager.setMaxCards(cur >= 12 ? 3 : cur + 2);
            buildWindows(false);
        })
                .sub("3 Karty", () -> { ConfigManager.setMaxCards(3); buildWindows(false); })
                .sub("7 Kart", () -> { ConfigManager.setMaxCards(7); buildWindows(false); })
                .sub("12 Kart", () -> { ConfigManager.setMaxCards(12); buildWindows(false); }));

        wVis.items.add(new MhItem("ui_cardspos", "Cards: " + pos, null, null, () -> {
            ConfigManager.getHudConfig().addProperty("position", "LEFT".equalsIgnoreCase(pos) ? "RIGHT" : "LEFT");
            ConfigManager.save();
            buildWindows(false);
        }));

        wVis.items.add(new MhItem("ui_width", "Width: " + widthVal + "px", null, null, () -> {
            ConfigManager.getHudConfig().addProperty("maxWidth", widthVal >= 320 ? 180 : widthVal + 35);
            ConfigManager.save();
            buildWindows(false);
        })
                .sub("Compact (180px)", () -> { ConfigManager.getHudConfig().addProperty("maxWidth", 180); ConfigManager.save(); buildWindows(false); })
                .sub("Normal (240px)", () -> { ConfigManager.getHudConfig().addProperty("maxWidth", 240); ConfigManager.save(); buildWindows(false); })
                .sub("Wide (320px)", () -> { ConfigManager.getHudConfig().addProperty("maxWidth", 320); ConfigManager.save(); buildWindows(false); }));

        wVis.items.add(new MhItem("ui_sort", "Sort Windows", null, null, () -> {
            scrollY = 0;
            buildWindows(true);
        }));
        wVis.items.add(new MhItem("ui_collapse_all", "Zwiń/Rozwiń All", null, null, () -> {
            boolean anyOpen = false;
            for (MhWindow w : windows) {
                if (!w.collapsed) { anyOpen = true; break; }
            }
            for (MhWindow w : windows) w.collapsed = anyOpen;
        }));
        if (inWorld) {
            wVis.items.add(new MhItem("ui_testcard", "Test Card", null, null, () ->
                    SideChatHud.addCard(Component.literal("§d[KubolArchia] §fRemastered UI działa!"), 0xFF000000 | ConfigManager.getThemeAccentRgb(), 6000L)));
        }
        wVis.items.add(new MhItem("ui_reload", "Reload JSON", null, null, () -> {
            ConfigManager.load();
            buildWindows(false);
        }));
        wVis.items.add(new MhItem("ui_clearcards", "Clear Cards", null, null, SideChatHud::clearCards));
        wVis.items.add(new MhItem("ui_clearbinds", "Clear All Binds", null, null, () -> {
            ConfigManager.clearAllKeybinds();
            SideChatHud.addCard(Component.literal("§cWyczyszczono wszystkie keybindy!"), 0xFFFF4D6D, 3500L);
            buildWindows(false);
        }).sub("Clear Ulubione", 0xFFFF6B81, true, () -> {
            ConfigManager.clearFavorites();
            buildWindows(true);
        }));
        if (this.parent != null) {
            wVis.items.add(new MhItem("ui_back", "← Wróć do Menu", null, null, this::onClose));
        }
        rawWindows.add(wVis);

        // ==================== 8. UTILITY & YT ====================
        MhWindow wUtil = new MhWindow("Utility & YT", 0, 0, winW);
        wUtil.items.add(tItem("Streamer Mode", "utilStreamerMode", false).desc("Maskuje hasła /login i /reg"));
        wUtil.items.add(tItem("Hide Nicknames", "utilHideNicknames", false).desc("Ukrywa nicki nad głowami"));
        wUtil.items.add(tItem("Chat Mentions", "utilChatMentions", true));
        wUtil.items.add(tItem("Border Flash", "utilBorderFlash", true)
                .sub("Test: Purple", () -> SideChatHud.triggerFlash(0xB84DFF, 600L))
                .sub("Test: Cyan", () -> SideChatHud.triggerFlash(0x00F5D4, 600L))
                .sub("Test: Crimson", () -> SideChatHud.triggerFlash(0xFF4D6D, 600L))
                .sub("Test: Gold", () -> SideChatHud.triggerFlash(0xFFD166, 600L)));

        MhItem autoGgItem = tItem("AutoGG", "utilAutoGG", false).desc("Tekst: " + ConfigManager.getAutoGgText());
        for (String gg : ConfigManager.getAutoGgPresets()) {
            autoGgItem.sub("Tekst: " + gg, 0xFFE6ECFF, false, () -> {
                ConfigManager.setString("utilAutoGGText", gg);
                SideChatHud.addCard(Component.literal("§aAutoGG ustawione na: §f" + gg), 0xFF06D6A0, 3000L);
                buildWindows(false);
            });
        }
        wUtil.items.add(autoGgItem);

        wUtil.items.add(tItem("Lag Detector (TPS)", "utilLagDetector", true));
        if (inWorld) {
            wUtil.items.add(new MhItem("ut_sendcoords", "Send Coords", null, null, () -> {
                if (mc.player != null) {
                    mc.player.connection.sendChat(String.format("Kordy: %d, %d, %d",
                            (int) Math.floor(mc.player.getX()),
                            (int) Math.floor(mc.player.getY()),
                            (int) Math.floor(mc.player.getZ())));
                    this.onClose();
                }
            }));
            wUtil.items.add(new MhItem("ut_copycoords", "Copy Coords", null, null, () -> {
                if (mc.player != null) {
                    String coords = String.format("%d %d %d",
                            (int) Math.floor(mc.player.getX()),
                            (int) Math.floor(mc.player.getY()),
                            (int) Math.floor(mc.player.getZ()));
                    mc.keyboardHandler.setClipboard(coords);
                    SideChatHud.addCard(Component.literal("§aSkopiowano kordy: §f" + coords), 0xFF06D6A0, 3500L);
                }
            }).sub("Copy z /tp", 0xFFE6ECFF, true, () -> {
                if (mc.player != null) {
                    String cmd = String.format("/tp %d %d %d",
                            (int) Math.floor(mc.player.getX()),
                            (int) Math.floor(mc.player.getY()),
                            (int) Math.floor(mc.player.getZ()));
                    mc.keyboardHandler.setClipboard(cmd);
                    SideChatHud.addCard(Component.literal("§aSkopiowano: §f" + cmd), 0xFF06D6A0, 3500L);
                }
            }));
            wUtil.items.add(new MhItem("ut_nether", "Nether Coords", null, null, () -> {
                if (mc.player != null) {
                    int x = (int) Math.floor(mc.player.getX());
                    int z = (int) Math.floor(mc.player.getZ());
                    String msg = "Nether: " + (x / 8) + ", " + (z / 8) + " | OW: " + (x * 8) + ", " + (z * 8);
                    mc.keyboardHandler.setClipboard(msg);
                    SideChatHud.addCard(Component.literal("§6[Portal] §f" + msg), 0xFFFF7B00, 6000L);
                }
            }).desc("Przelicza portal x8 / :8 i kopiuje"));
            wUtil.items.add(new MhItem("ut_facing", "Copy Facing", null, null, () -> {
                if (mc.player != null) {
                    String dir = mc.player.getDirection().getName().toUpperCase();
                    mc.keyboardHandler.setClipboard(dir);
                    SideChatHud.addCard(Component.literal("§bKierunek: §f" + dir), 0xFF4CC9F0, 3000L);
                }
            }));
            wUtil.items.add(new MhItem("ut_copyip", "Copy Server IP", null, null, () -> {
                ServerData srv = mc.getCurrentServer();
                String ip = (srv != null && srv.ip != null && !srv.ip.isEmpty()) ? srv.ip : "Singleplayer";
                mc.keyboardHandler.setClipboard(ip);
                SideChatHud.addCard(Component.literal("§bSkopiowano IP: §f" + ip), 0xFF4CC9F0, 3500L);
            }));
        }
        wUtil.items.add(new MhItem("ut_gc", "Clean RAM (GC)", null, null, () -> {
            Runtime rt = Runtime.getRuntime();
            long before = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            System.gc();
            long after = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            SideChatHud.addCard(Component.literal("§a[RAM] §f" + before + "MB -> " + after + "MB"), 0xFF06D6A0, 4000L);
        }));
        wUtil.items.add(new MhItem("ut_addfilter", "+ Add Filter", null, null, () -> addFilterFromInput("#00F5D4", false))
                .desc("Dodaje filtr z paska Input")
                .sub("+ Filtr Ukryty", 0xFF00F5D4, true, () -> addFilterFromInput("#00F5D4", true))
                .sub("+ Filtr Złoty", 0xFFFFD166, true, () -> addFilterFromInput("#FFD166", false))
                .sub("+ Filtr Czerwony", 0xFFFF4D6D, true, () -> addFilterFromInput("#FF4D6D", false))
                .sub("+ Filtr Fiolet", 0xFFB84DFF, true, () -> addFilterFromInput("#B84DFF", false)));
        wUtil.items.add(new MhItem("ut_delfilter", "- Del Last Filter", null, null, () -> {
            JsonArray arr = ConfigManager.getFiltersArray();
            if (!arr.isEmpty()) {
                ConfigManager.removeFilter(arr.size() - 1);
                SideChatHud.addCard(Component.literal("§cUsunięto ostatni filtr!"), 0xFFFF4D6D, 4000L);
            }
        }));
        wUtil.items.add(new MhItem("ut_yt", "YT: " + (YouTubeChatManager.isRunning() ? "LIVE" : "CONNECT"), null, YouTubeChatManager.isRunning(), () -> {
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
        rawWindows.add(wUtil);

        // ==================== 9. QUICK CHAT & FUN ====================
        MhWindow wFun = new MhWindow("Chat & Fun", 0, 0, winW);
        if (inWorld) {
            wFun.items.add(chatMacroItem("Say: gg", "gg"));
            wFun.items.add(chatMacroItem("Say: siema!", "siema!"));
            wFun.items.add(chatMacroItem("Say: kto pvp?", "kto pvp?"));
            wFun.items.add(chatMacroItem("Say: XD", "XD"));
            wFun.items.add(chatMacroItem("Say: KubolArchia!", "KubolArchia TOP!"));
            wFun.items.add(new MhItem("fun_sellchat", "Sprzedam (Input)", null, null, () -> sendChatWithInput("Sprzedam: ", "")));
            wFun.items.add(new MhItem("fun_buychat", "Kupię (Input)", null, null, () -> sendChatWithInput("Kupię: ", "")));
            wFun.items.add(new MhItem("fun_customcmd", "Run Cmd (Input)", null, null, () -> {
                String val = inputBox != null ? inputBox.getValue().trim() : "";
                if (val.isEmpty()) {
                    SideChatHud.addCard(Component.literal("§cWpisz komendę w Input!"), 0xFFFF4D6D, 3500L);
                    return;
                }
                if (val.startsWith("/")) val = val.substring(1);
                if (mc.player != null) mc.player.connection.sendCommand(val);
            }));
        }
        wFun.items.add(new MhItem("fun_meme", "MEME ALERT XD", null, null, () -> {
            SideChatHud.addCard(Component.literal("§d§l[MEGAHACK] §f9999 IQ u Kubol1627!"), 0xFFB84DFF, 6000L);
            SideChatHud.triggerFlash(0xB84DFF, 800L);
        }));
        wFun.items.add(new MhItem("fun_bsod", "Fake BSOD Toast", null, null, () -> {
            SideChatHud.addCard(Component.literal("§9§l:( §fCRITICAL_KUBOL_OVERLOAD (0x1627)"), 0xFF0078D7, 7000L);
            SideChatHud.triggerFlash(0x0078D7, 900L);
        }).desc("Tylko karta + flash, nie crashuje XD"));
        wFun.items.add(new MhItem("fun_rainbow", "Rainbow Burst", null, null, () -> {
            SideChatHud.addCard(Component.literal("§cR§6A§eI§aN§bB§9O§dW §fMODE ACTIVATED!"), 0xFF00F5D4, 5000L);
            SideChatHud.triggerFlash(0x00F5D4, 700L);
        }));
        wFun.items.add(new MhItem("fun_raminfo", "Show RAM Info", null, null, () -> {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            long max = rt.maxMemory() / (1024 * 1024);
            SideChatHud.addCard(Component.literal("§b[SYSTEM] §fRAM: " + used + " / " + max + " MB"), 0xFF3A86FF, 5000L);
        }));
        rawWindows.add(wFun);

        // Indeksujemy wszystkie itemy i liczymy ich ilosc
        totalOptionCount = 0;
        for (MhWindow w : rawWindows) {
            for (MhItem item : w.items) {
                itemIndex.put(item.id, item);
                totalOptionCount++;
            }
        }

        // Dynamiczne okno ULUBIONE (jesli gracz cos przypial przez PPM)
        MhWindow wFav = new MhWindow("★ Ulubione", 0, 0, winW);
        for (MhWindow w : rawWindows) {
            for (MhItem item : w.items) {
                if (ConfigManager.isFavorite(item.id)) {
                    wFav.items.add(item);
                }
            }
        }
        if (!wFav.items.isEmpty()) {
            rawWindows.add(0, wFav);
        }

        // Filtrowanie po wyszukiwarce
        String query = searchBox != null ? searchBox.getValue().trim().toLowerCase() : "";
        for (MhWindow w : rawWindows) {
            if (query.isEmpty()) {
                windows.add(w);
            } else {
                MhWindow filtered = new MhWindow(w.title, w.x, w.y, w.w);
                boolean titleMatch = w.title.toLowerCase().contains(query);
                for (MhItem item : w.items) {
                    if (titleMatch
                            || item.label.toLowerCase().contains(query)
                            || (item.desc != null && item.desc.toLowerCase().contains(query))) {
                        filtered.items.add(item);
                    }
                }
                if (!filtered.items.isEmpty()) {
                    windows.add(filtered);
                }
            }
        }

        // Odswiez otwarty popup PPM, zeby mial swieze etykiety po kliknieciu
        if (ctxItemId != null) {
            ctxItem = itemIndex.get(ctxItemId);
            if (ctxItem == null) ctxItemId = null;
        }

        // Rozmieszczanie okien
        boolean canReusePos = !resetPos && query.isEmpty();
        int[] colY = new int[cols];
        Arrays.fill(colY, 16);

        for (MhWindow w : windows) {
            if (canReusePos && oldPosByTitle.containsKey(w.title)) {
                int[] p = oldPosByTitle.get(w.title);
                w.x = p[0];
                w.y = p[1];
                w.collapsed = oldColByTitle.getOrDefault(w.title, false);
            } else {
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

    // ==================== BUILDERY OPCJI ====================
    private MhItem tItem(String label, String key, boolean def) {
        boolean cur = ConfigManager.getBool(key, def);
        return new MhItem("t_" + key, label, "toggle:" + key, cur, () -> {
            ConfigManager.setBool(key, !cur);
            buildWindows(false);
        });
    }

    private MhItem widgetItem(String label, String key, boolean def, String widgetId) {
        float sc = ConfigManager.getWidgetScale(widgetId);
        return tItem(label, key, def)
                .desc("Skala widgetu: " + sc + "x")
                .sub("Skala +0.1x", () -> { ConfigManager.changeWidgetScale(widgetId, 0.1f); buildWindows(false); })
                .sub("Skala -0.1x", () -> { ConfigManager.changeWidgetScale(widgetId, -0.1f); buildWindows(false); })
                .sub("Skala 1.0x", () -> { ConfigManager.setWidgetScale(widgetId, 1.0f); buildWindows(false); })
                .sub("Otwórz HUD Editor", 0xFF00F5D4, true, () -> {
                    if (isInWorld()) Minecraft.getInstance().setScreen(new HudEditorScreen());
                });
    }

    private MhItem cmdItem(String label, String cmd, boolean closeAfter) {
        return new MhItem("c_" + cmd, label, "cmd:" + cmd, null, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.connection.sendCommand(cmd);
            if (closeAfter) this.onClose();
        })
                .desc("/" + cmd)
                .sub("Odpal bez zamykania", 0xFF06D6A0, false, () -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) mc.player.connection.sendCommand(cmd);
                })
                .sub("Kopiuj /" + (cmd.length() > 12 ? cmd.substring(0, 12) + ".." : cmd), 0xFF4CC9F0, true, () -> {
                    Minecraft.getInstance().keyboardHandler.setClipboard("/" + cmd);
                    SideChatHud.addCard(Component.literal("§bSkopiowano: §f/" + cmd), 0xFF4CC9F0, 3000L);
                });
    }

    private MhItem inputCmdItem(String label, String prefix, String suffix, boolean closeAfter) {
        return new MhItem("ic_" + label, label, null, null, () -> runWithInput(prefix, suffix, closeAfter))
                .desc("/" + prefix + "<Input>" + suffix)
                .sub("Wstaw do Input", 0xFF4CC9F0, true, () -> {
                    if (inputBox != null) inputBox.setValue(prefix.trim());
                });
    }

    private MhItem chatMacroItem(String label, String text) {
        return new MhItem("chat_" + label, label, null, null, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.connection.sendChat(text);
            this.onClose();
        }).sub("Kopiuj tekst", 0xFF4CC9F0, true, () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(text);
            SideChatHud.addCard(Component.literal("§bSkopiowano: §f" + text), 0xFF4CC9F0, 2500L);
        });
    }

    private MhItem mcBoolItem(String id, String label, boolean state, Runnable toggle) {
        return new MhItem(id, label, null, state, () -> {
            toggle.run();
            Minecraft.getInstance().options.save();
            buildWindows(false);
        });
    }

    private MhItem doubleOptItem(String id, String label, double cur, java.util.function.DoubleConsumer setter) {
        return new MhItem(id, label, null, cur > 0.01, () -> setter.accept(cur >= 0.99 ? 0.0 : (cur < 0.49 ? 0.5 : 1.0)))
                .sub("0% (OFF)", () -> setter.accept(0.0))
                .sub("25%", () -> setter.accept(0.25))
                .sub("50%", () -> setter.accept(0.5))
                .sub("75%", () -> setter.accept(0.75))
                .sub("100% (MAX)", () -> setter.accept(1.0));
    }

    private void setFov(int val) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.fov().set(Math.max(30, Math.min(110, val)));
        mc.options.save();
        buildWindows(false);
    }

    private void setRenderDist(int val) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.renderDistance().set(Math.max(2, Math.min(32, val)));
        mc.options.save();
        buildWindows(false);
    }

    private void setSimDist(int val) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.simulationDistance().set(Math.max(5, Math.min(32, val)));
        mc.options.save();
        buildWindows(false);
    }

    private void setFpsLimit(int val) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.framerateLimit().set(Math.max(10, Math.min(260, val)));
        mc.options.save();
        buildWindows(false);
    }

    private void setGamma(double val) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.gamma().set(Math.max(0.0, Math.min(1.0, val)));
        mc.options.save();
        buildWindows(false);
    }

    private void setSens(double val) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.sensitivity().set(Math.max(0.0, Math.min(1.0, val)));
        mc.options.save();
        buildWindows(false);
    }

    private void addFilterFromInput(String hex, boolean hideMain) {
        String pat = inputBox != null ? inputBox.getValue().trim() : "";
        if (pat.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cWpisz najpierw tekst filtra w Input!"), 0xFFFF4D6D, 3500L);
            return;
        }
        ConfigManager.addFilter(pat, hex, hideMain);
        inputBox.setValue("");
        SideChatHud.addCard(Component.literal("§aDodano filtr: §f" + pat + (hideMain ? " §7(Ukryty)" : "")),
                ConfigManager.parseHexColor(hex, 0xFF00F5D4), 4000L);
    }

    private void sendChatWithInput(String prefix, String suffix) {
        String val = inputBox != null ? inputBox.getValue().trim() : "";
        if (val.isEmpty()) {
            SideChatHud.addCard(Component.literal("§cWpisz tekst w pasku Input na dole!"), 0xFFFF4D6D, 3500L);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendChat(prefix + val + suffix);
        this.onClose();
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
        if (!ConfigManager.getBool("panelSounds", true)) return;
        float pitch = ConfigManager.getSoundPitch() / 100.0f;
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, pitch, 0.16F)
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

    private List<SubOpt> buildPopupEntries(MhItem item, long now) {
        List<SubOpt> entries = new ArrayList<>();
        entries.addAll(item.subOptions);

        boolean fav = ConfigManager.isFavorite(item.id);
        entries.add(new SubOpt(fav ? "★ Usuń z Ulubionych" : "☆ Przypnij do Ulubionych",
                fav ? 0xFFFFD166 : 0xFFE6ECFF, true, () -> {
            boolean added = ConfigManager.toggleFavorite(item.id);
            SideChatHud.addCard(Component.literal(added ? "§e★ Dodano do Ulubionych!" : "§7Usunięto z Ulubionych"), 0xFFFFD166, 2500L);
            buildWindows(true);
        }));

        if (item.bindId != null) {
            int curBind = ConfigManager.getKeybind(item.bindId);
            boolean hasBind = curBind > 0;
            entries.add(new SubOpt(hasBind ? "⌨ Zmień Keybind [" + ConfigManager.getKeyName(curBind) + "]" : "⌨ Dodaj Keybind",
                    0xFF00F5D4, true, () -> {
                waitingForBindId = item.bindId;
                waitingForMenuKey = false;
                waitKeyStart = now;
            }));
            if (hasBind) {
                entries.add(new SubOpt("✖ Usuń Keybind", 0xFFFF6B81, true, () -> {
                    ConfigManager.removeKeybind(item.bindId);
                    SideChatHud.addCard(Component.literal("§cUsunięto Keybind dla §f" + item.label), 0xFFFF4D6D, 3500L);
                    buildWindows(false);
                }));
            }
        }
        return entries;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (ctxItem != null) {
            ctxItem = null;
            ctxItemId = null;
        }
        scrollY -= (int) (verticalAmount * 22);
        if (scrollY < 0) scrollY = 0;
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // Wlasne tlo rysowane w render()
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
        String panelStyle = ConfigManager.getPanelStyle();
        boolean panelGlow = ConfigManager.getBool("panelGlow", true);
        boolean rainbowHeaders = ConfigManager.getBool("rainbowHeaders", false);

        if (!isInWorld()) {
            KubolBackgroundRenderer.render(ctx, this.width, this.height, mouseX, mouseY);
        }
        ctx.fill(0, 0, this.width, this.height, withAlpha(0x05050A, 0.48f * ease));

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

        // Clamp scrollY
        int maxBottom = 0;
        for (MhWindow w : windows) {
            int bh = 15 + (w.collapsed ? 0 : w.items.size() * 12 + 4);
            maxBottom = Math.max(maxBottom, w.y + bh);
        }
        int maxScroll = Math.max(0, maxBottom - (vHeight - 40));
        if (scrollY > maxScroll) scrollY = maxScroll;
        if (scrollY < 0) scrollY = 0;

        if (draggingWin != null) {
            draggingWin.x = Math.max(2, Math.min(vWidth - draggingWin.w - 2, vMouseX - dragOffX));
            draggingWin.y = Math.max(14, vMouseY - dragOffY + scrollY);
        }

        boolean blockWinClick = overBottomBar || hoverScaleBtn;
        boolean popupHandled = blockWinClick;

        // Obsluga klikniecia w popup PPM
        List<SubOpt> activePopupEntries = null;
        int popW = 118;
        int popHeaderH = 15;
        int popRowH = 13;
        int popH = 0;
        int drawCtxX = ctxX;
        int drawCtxY = ctxY;

        if (ctxItem != null) {
            activePopupEntries = buildPopupEntries(ctxItem, now);
            int maxTextW = this.font.width("⚙ " + ctxItem.label) + 14;
            for (SubOpt sub : activePopupEntries) {
                maxTextW = Math.max(maxTextW, this.font.width(sub.label) + 14);
            }
            if (ctxItem.desc != null) {
                maxTextW = Math.max(maxTextW, this.font.width(ctxItem.desc) + 12);
            }
            popW = Math.max(108, Math.min(185, maxTextW));
            int descH = ctxItem.desc != null ? 13 : 0;
            popH = popHeaderH + activePopupEntries.size() * popRowH + descH + 4;

            drawCtxX = Math.max(4, Math.min(vWidth - popW - 4, ctxX));
            drawCtxY = Math.max(14, Math.min(vHeight - popH - 34, ctxY));

            if (!blockWinClick && lmbClicked) {
                boolean insidePop = vMouseX >= drawCtxX && vMouseX <= drawCtxX + popW
                        && vMouseY >= drawCtxY && vMouseY <= drawCtxY + popH;
                if (insidePop) {
                    int relY = vMouseY - (drawCtxY + popHeaderH + 2);
                    int idx = relY >= 0 ? relY / popRowH : -1;
                    if (idx >= 0 && idx < activePopupEntries.size()) {
                        SubOpt chosen = activePopupEntries.get(idx);
                        playClick();
                        pendingAction = chosen.action;
                        if (chosen.closePopup) {
                            ctxItem = null;
                            ctxItemId = null;
                        }
                    }
                    popupHandled = true;
                } else {
                    ctxItem = null;
                    ctxItemId = null;
                }
            }
        }

        ctx.pose().pushMatrix();
        ctx.pose().scale(scale, scale);

        // Gorny mini pasek statusu
        String topBar = "KUBOLARCHIA REMASTERED  |  " + totalOptionCount + " opcji  |  PPM = Pod-opcje & Ulubione  |  Scroll = Przewiń";
        ctx.drawString(this.font, topBar, 8, 4, withAlpha(0xA6B0CF, ease), false);

        int headerH = 15;
        int rowH = 12;
        int winIdx = 0;

        for (MhWindow w : new ArrayList<>(windows)) {
            int wx = w.x;
            int wy = w.y + slideY - scrollY;
            int winAccent = rainbowHeaders
                    ? (Color.HSBtoRGB(((now % 4000L) / 4000.0f + winIdx * 0.11f) % 1.0f, 0.8f, 1.0f) & 0x00FFFFFF)
                    : accent;
            winIdx++;

            boolean hHead = !blockWinClick && vMouseX >= wx && vMouseX <= wx + w.w && vMouseY >= wy && vMouseY <= wy + headerH;
            boolean hCollapse = !blockWinClick && vMouseX >= wx && vMouseX <= wx + 15 && vMouseY >= wy && vMouseY <= wy + headerH;

            int bodyH = w.collapsed ? 0 : (w.items.size() * rowH + 4);

            // Neonowa ramka zewnetrzna okna
            if (panelGlow) {
                ctx.fill(wx - 1, wy - 1, wx + w.w + 1, wy + headerH + bodyH + 1, withAlpha(winAccent, 0.32f * ease));
            }

            // Naglowek okna
            int headBg = "CYBER".equals(panelStyle) ? 0x161B26 : winAccent;
            ctx.fill(wx, wy, wx + w.w, wy + headerH, withAlpha(headBg, 0.94f * ease));
            if ("CYBER".equals(panelStyle)) {
                ctx.fill(wx, wy, wx + w.w, wy + 2, withAlpha(winAccent, ease));
            }
            ctx.drawString(this.font, w.collapsed ? "+" : "-", wx + 5, wy + 4, withAlpha(0xFFFFFF, ease), false);
            ctx.drawCenteredString(this.font, w.title, wx + w.w / 2 + 3, wy + 4, withAlpha(0xFFFFFF, ease));

            if (!popupHandled && lmbClicked && hCollapse) {
                w.collapsed = !w.collapsed;
                playClick();
            } else if (!popupHandled && rmbClicked && hHead) {
                w.collapsed = !w.collapsed;
                playClick();
            } else if (!popupHandled && lmbClicked && hHead) {
                draggingWin = w;
                dragOffX = vMouseX - w.x;
                dragOffY = vMouseY - (w.y - scrollY);
            }

            if (w.collapsed) continue;

            float bodyAlpha = "SOLID".equals(panelStyle) ? 0.98f : ("NEON".equals(panelStyle) ? 0.84f : 0.90f);
            int bodyRgb = "CYBER".equals(panelStyle) ? 0x10141D : 0x16161E;
            ctx.fill(wx, wy + headerH, wx + w.w, wy + headerH + bodyH, withAlpha(bodyRgb, bodyAlpha * ease));
            ctx.fill(wx, wy + headerH + bodyH - 1, wx + w.w, wy + headerH + bodyH, withAlpha(winAccent, 0.65f * ease));

            int ry = wy + headerH + 2;
            for (MhItem item : w.items) {
                boolean hRow = !blockWinClick && vMouseX >= wx && vMouseX <= wx + w.w && vMouseY >= ry && vMouseY < ry + rowH;
                boolean isOn = Boolean.TRUE.equals(item.state);
                boolean isCtxSelected = item.id.equals(ctxItemId);

                if (hRow || isCtxSelected) {
                    ctx.fill(wx + 1, ry, wx + w.w - 1, ry + rowH, withAlpha(isCtxSelected ? winAccent : 0x2A2A3B, isCtxSelected ? 0.28f : 0.95f * ease));
                }
                if (isOn) {
                    ctx.fill(wx + 1, ry + 1, wx + 3, ry + rowH - 1, withAlpha(winAccent, ease));
                }

                int txtCol = isOn ? winAccent : (hRow ? 0xFFFFFF : 0xD2D6E6);
                ctx.drawString(this.font, item.label, wx + 6, ry + 2, withAlpha(txtCol, ease), false);

                // Prawa strona wiersza: keybind albo wskaznik pod-opcji PPM
                int rightCursor = wx + w.w - 3;
                if (!item.subOptions.isEmpty()) {
                    String dot = "▸";
                    int dw = this.font.width(dot);
                    ctx.drawString(this.font, dot, rightCursor - dw, ry + 2, withAlpha(hRow ? winAccent : 0x6B7490, ease), false);
                    rightCursor -= (dw + 2);
                }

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
                        ctx.drawString(this.font, badge, rightCursor - bw, ry + 2, withAlpha(0xFFD166, ease), false);
                    }
                }

                if (!popupHandled && lmbClicked && hRow && pendingAction == null) {
                    playClick();
                    pendingAction = item.action;
                } else if (!blockWinClick && rmbClicked && hRow) {
                    ctxItem = item;
                    ctxItemId = item.id;
                    ctxX = vMouseX + 2;
                    ctxY = vMouseY + 2;
                    playClick();
                }
                ry += rowH;
            }
        }

        // Renderowanie zaawansowanego Popupu PPM
        if (ctxItem != null && activePopupEntries != null) {
            ctx.fill(drawCtxX - 1, drawCtxY - 1, drawCtxX + popW + 1, drawCtxY + popH + 1, withAlpha(accent, 0.96f));
            ctx.fill(drawCtxX, drawCtxY, drawCtxX + popW, drawCtxY + popH, 0xF511131C);

            // Naglowek popupu
            ctx.fill(drawCtxX, drawCtxY, drawCtxX + popW, drawCtxY + popHeaderH, withAlpha(accent, 0.32f));
            ctx.drawString(this.font, "⚙ " + ctxItem.label, drawCtxX + 5, drawCtxY + 4, 0xFFFFFFFF, false);

            int py = drawCtxY + popHeaderH + 2;
            for (SubOpt sub : activePopupEntries) {
                boolean hSub = vMouseX >= drawCtxX && vMouseX <= drawCtxX + popW
                        && vMouseY >= py && vMouseY < py + popRowH;
                if (hSub) {
                    ctx.fill(drawCtxX + 1, py, drawCtxX + popW - 1, py + popRowH, withAlpha(accent, 0.35f));
                }
                ctx.drawString(this.font, sub.label, drawCtxX + 6, py + 2, sub.color, false);
                py += popRowH;
            }

            if (ctxItem.desc != null) {
                ctx.fill(drawCtxX + 4, py, drawCtxX + popW - 4, py + 1, withAlpha(accent, 0.35f));
                ctx.drawString(this.font, ctxItem.desc, drawCtxX + 5, py + 3, 0xFF8C96B5, false);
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
