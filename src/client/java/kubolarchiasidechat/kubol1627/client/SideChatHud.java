package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class SideChatHud {
    private static class Card {
        final Component text;
        final int accentColor;
        final long createdAt;
        final long durationMs;

        Card(Component text, int accentColor, long durationMs) {
            this.text = text;
            this.accentColor = accentColor;
            this.createdAt = System.currentTimeMillis();
            this.durationMs = durationMs;
        }
    }

    public static class WidgetBox {
        public final String id;
        public final String name;
        public final String[] toggleKeys;
        public final int x, y, w, h;

        WidgetBox(String id, String name, String[] toggleKeys, int x, int y, int w, int h) {
            this.id = id;
            this.name = name;
            this.toggleKeys = toggleKeys;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private static final List<Card> cards = new ArrayList<>();
    private static final Map<String, WidgetBox> lastBoxes = new HashMap<>();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final long SESSION_START = System.currentTimeMillis();

    private static final Deque<Long> lmbClicks = new ArrayDeque<>();
    private static final Deque<Long> rmbClicks = new ArrayDeque<>();
    private static boolean prevLmb = false;
    private static boolean prevRmb = false;

    private static long flashUntil = 0L;
    private static int flashColor = 0xB84DFF;
    private static long lastAutoGg = 0L;

    private static long lastTpsTime = 0L;
    private static long lastGameTime = -1L;
    private static double currentTps = 20.0;
    private static long lastLagAlert = 0L;

    public static List<WidgetBox> getVisibleWidgets() {
        return new ArrayList<>(lastBoxes.values());
    }

    public static void triggerFlash(int rgb, long durationMs) {
        if (!ConfigManager.getBool("utilBorderFlash", true)) return;
        flashColor = rgb & 0x00FFFFFF;
        flashUntil = System.currentTimeMillis() + durationMs;
    }

    public static boolean handleMessage(Component message) {
        String raw = message.getString().replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
        if (raw.isEmpty()) return true;

        Minecraft mc = Minecraft.getInstance();

        if (ConfigManager.getBool("utilAutoGG", false) && mc.player != null) {
            String low = raw.toLowerCase();
            if ((low.contains("[duel]") && low.contains("wygrał")) || (low.contains("[event]") && low.contains("wygrał"))) {
                long now = System.currentTimeMillis();
                if (now - lastAutoGg > 10000L) {
                    lastAutoGg = now;
                    mc.player.connection.sendChat("gg");
                }
            }
        }

        if (ConfigManager.getBool("utilChatMentions", true) && mc.player != null) {
            String myName = mc.player.getName().getString().toLowerCase();
            if (raw.toLowerCase().contains(myName) && !raw.toLowerCase().startsWith(myName + ":")) {
                addCard(Component.literal("§e§l[PING] §f" + raw), 0xFFFFD166, 7000L);
                triggerFlash(0xFFD166, 700L);
            }
        }

        if (!ConfigManager.isEnabled()) return true;

        JsonObject root = ConfigManager.getRoot();
        String profileName = ConfigManager.getActiveProfileName();

        if (root.has("blacklist") && root.getAsJsonObject("blacklist").has(profileName)) {
            JsonObject bl = root.getAsJsonObject("blacklist").getAsJsonObject(profileName);
            if (bl.has("enabled") && bl.get("enabled").getAsBoolean() && bl.has("rules")) {
                for (JsonElement el : bl.getAsJsonArray("rules")) {
                    if (matchesRule(raw, el.getAsJsonObject())) return true;
                }
            }
        }

        JsonArray filters = ConfigManager.getFiltersArray();
        JsonObject bestRule = null;
        int bestPriority = Integer.MIN_VALUE;

        for (JsonElement el : filters) {
            JsonObject rule = el.getAsJsonObject();
            int prio = rule.has("priority") ? rule.get("priority").getAsInt() : 0;
            if (prio > bestPriority && matchesRule(raw, rule)) {
                bestPriority = prio;
                bestRule = rule;
            }
        }

        if (bestRule != null) {
            int color = ConfigManager.parseHexColor(
                    bestRule.has("colorHex") ? bestRule.get("colorHex").getAsString() : "#00F5D4",
                    0xFF00F5D4
            );
            long durMs = (bestRule.has("durationSec") ? bestRule.get("durationSec").getAsLong() : 8L) * 1000L;
            addCard(message, color, durMs);
            if (raw.toLowerCase().contains("w walce")) triggerFlash(0xFF4D6D, 900L);

            boolean hide = bestRule.has("hideFromMainChat") && bestRule.get("hideFromMainChat").getAsBoolean();
            return !hide;
        }

        if (ConfigManager.isKubolAutoFilters()) {
            String low = raw.toLowerCase();
            if (low.contains("[sklep]") || low.contains("[itemshop]") || low.contains("[skup]") || low.contains("[rynek]")) {
                addCard(message, 0xFF00F5D4, 7000L);
                return true;
            }
            if (low.contains("[skrzynki]") || low.contains("[skrzynka]") || low.contains("[klucze]") || low.contains("[dzienna]")) {
                addCard(message, 0xFFFFD166, 8000L);
                triggerFlash(0xFFD166, 650L);
                return true;
            }
            if (low.contains("[kasyno]") || low.contains("[coinflip]") || low.contains("[bank]") || low.contains("[przelew]")) {
                addCard(message, 0xFF06D6A0, 7000L);
                return true;
            }
            if (low.contains("[event]") || low.contains("[rangi]") || low.contains("[pety]") || low.contains("[quest]")) {
                addCard(message, 0xFFC77DFF, 8000L);
                return true;
            }
            if (low.contains("[antylogout]") || low.contains("[bounty]") || low.contains("[duel]") || low.contains("[awaria]")) {
                addCard(message, 0xFFFF4D6D, 8000L);
                triggerFlash(0xFF4D6D, 900L);
                return true;
            }
        }

        return true;
    }

    private static boolean matchesRule(String text, JsonObject rule) {
        String type = rule.has("type") ? rule.get("type").getAsString() : "contains";
        String pattern = rule.has("pattern") ? rule.get("pattern").getAsString() : "";
        if (pattern.isEmpty()) return false;
        try {
            if ("regex".equalsIgnoreCase(type)) {
                return Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(text).find();
            } else {
                return text.toLowerCase().contains(pattern.toLowerCase());
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static void addCard(Component text, int color, long durationMs) {
        int maxCards = ConfigManager.getInt("maxCards", 7);
        cards.add(0, new Card(text, color, durationMs));
        while (cards.size() > maxCards) {
            cards.remove(cards.size() - 1);
        }
        if (ConfigManager.isSoundsEnabled()) {
            float pitch = ConfigManager.getInt("soundPitch", 125) / 100.0f;
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, pitch, 0.35F)
            );
        }
    }

    public static void clearCards() { cards.clear(); }

    private static void updateCps(long now) {
        long win = GLFW.glfwGetCurrentContext();
        if (win == 0L) return;
        boolean lmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (lmb && !prevLmb) lmbClicks.addLast(now);
        if (rmb && !prevRmb) rmbClicks.addLast(now);
        prevLmb = lmb;
        prevRmb = rmb;
        while (!lmbClicks.isEmpty() && now - lmbClicks.peekFirst() > 1000L) lmbClicks.removeFirst();
        while (!rmbClicks.isEmpty() && now - rmbClicks.peekFirst() > 1000L) rmbClicks.removeFirst();
    }

    private static void updateTps(Minecraft client, long now) {
        if (client.level == null) {
            lastGameTime = -1L;
            currentTps = 20.0;
            return;
        }
        if (lastGameTime == -1L) {
            lastGameTime = client.level.getGameTime();
            lastTpsTime = now;
            return;
        }
        if (now - lastTpsTime >= 2000L) {
            long curGameTime = client.level.getGameTime();
            long dtTicks = curGameTime - lastGameTime;
            double dtSec = (now - lastTpsTime) / 1000.0;
            if (dtTicks >= 0 && dtSec > 0.0) {
                currentTps = Math.max(0.0, Math.min(20.0, dtTicks / dtSec));
            }
            lastGameTime = curGameTime;
            lastTpsTime = now;

            if (ConfigManager.getBool("utilLagDetector", true) && currentTps < 16.5 && now - lastLagAlert > 15000L) {
                lastLagAlert = now;
                addCard(Component.literal(String.format("§c§l[LAG] §fSerwer laguje! TPS: §c%.1f", currentTps)), 0xFFFF4D6D, 7000L);
                triggerFlash(0xFF4D6D, 800L);
            }
        }
    }

    private static String getFacing(float yaw) {
        float rot = (yaw % 360 + 360) % 360;
        if (rot >= 315 || rot < 45) return "S";
        if (rot < 135) return "W";
        if (rot < 225) return "N";
        return "E";
    }

    public static void render(GuiGraphics ctx) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        long now = System.currentTimeMillis();
        updateCps(now);
        updateTps(client, now);
        lastBoxes.clear();

        Font font = client.font;
        int screenW = client.getWindow().getGuiScaledWidth();
        int screenH = client.getWindow().getGuiScaledHeight();
        int accentRgb = ConfigManager.getThemeAccentRgb();
        int accentFull = 0xFF000000 | accentRgb;
        int alphaBg = Math.max(80, Math.min(245, (int) (ConfigManager.getOpacityPercent() * 2.55f)));
        int bgColor = (alphaBg << 24) | 0x12121A;
        boolean streamerMode = ConfigManager.getBool("utilStreamerMode", false);

        if (now < flashUntil) {
            float f = (flashUntil - now) / 900.0f;
            int a = Math.max(0, Math.min(180, (int) (f * 180)));
            int col = (a << 24) | flashColor;
            ctx.fill(0, 0, screenW, 3, col);
            ctx.fill(0, screenH - 3, screenW, screenH, col);
            ctx.fill(0, 0, 3, screenH, col);
            ctx.fill(screenW - 3, 0, screenW, screenH, col);
        }

        // 1. Watermark
        if (ConfigManager.getBool("hudWatermark", true)) {
            String wm = streamerMode ? "KUBOLARCHIA [LIVE]" : "KUBOLARCHIA CLIENT";
            drawScaledTextWidget(ctx, font, "wm", "Watermark", new String[]{"hudWatermark"}, 8, 115, wm, bgColor, accentFull, accentFull);
        }

        // 2. FPS / CPS / Ping / TPS przy lagach
        List<String> row1 = new ArrayList<>();
        if (ConfigManager.getBool("hudFps", true)) row1.add("FPS: " + client.getFps());
        if (ConfigManager.getBool("hudCps", true)) row1.add("CPS: " + lmbClicks.size() + " | " + rmbClicks.size());
        if (ConfigManager.getBool("hudPing", true) && client.getConnection() != null) {
            PlayerInfo pi = client.getConnection().getPlayerInfo(client.player.getUUID());
            int ping = pi != null ? pi.getLatency() : 0;
            String pCol = ping >= 150 ? "§c" : (ping >= 80 ? "§e" : "§a");
            row1.add("PING: " + pCol + ping + "ms§f");
        }
        if (ConfigManager.getBool("utilLagDetector", true) && currentTps < 18.0) {
            String tCol = currentTps < 15.0 ? "§c" : "§e";
            row1.add(String.format("TPS: %s%.1f§f", tCol, currentTps));
        }
        if (!row1.isEmpty()) {
            drawScaledTextWidget(ctx, font, "stats", "FPS/CPS/Ping", new String[]{"hudFps", "hudCps", "hudPing"},
                    8, 133, String.join("  |  ", row1), bgColor, accentFull, 0xFFF5F7FF);
        }

        // 3. Online / Clock / Session / BPS
        List<String> row2 = new ArrayList<>();
        if (ConfigManager.getBool("hudOnline", false) && client.getConnection() != null) {
            row2.add("ONLINE: " + client.getConnection().getOnlinePlayers().size());
        }
        if (ConfigManager.getBool("hudClock", false)) row2.add(LocalTime.now().format(TIME_FMT));
        if (ConfigManager.getBool("hudSessionTime", false)) {
            long sec = (now - SESSION_START) / 1000L;
            row2.add(String.format("SESJA: %02d:%02d", sec / 60, sec % 60));
        }
        if (ConfigManager.getBool("hudBps", false)) {
            double bps = client.player.getDeltaMovement().horizontalDistance() * 20.0;
            row2.add(String.format("BPS: %.1f", bps));
        }
        if (!row2.isEmpty()) {
            drawScaledTextWidget(ctx, font, "extra", "Online/Zegar/BPS", new String[]{"hudOnline", "hudClock", "hudSessionTime", "hudBps"},
                    8, 151, String.join("  |  ", row2), bgColor, accentFull, 0xFFE2E8F0);
        }

        // 4. Coords
        if (ConfigManager.getBool("hudCoords", true)) {
            String coords = streamerMode
                    ? "XYZ: [UKRYTE]"
                    : String.format("XYZ: %d, %d, %d  [%s]",
                    (int) Math.floor(client.player.getX()),
                    (int) Math.floor(client.player.getY()),
                    (int) Math.floor(client.player.getZ()),
                    getFacing(client.player.getYRot()));
            drawScaledTextWidget(ctx, font, "coords", "Kordy XYZ", new String[]{"hudCoords"}, 8, 169, coords, bgColor, accentFull, 0xFFE2E8F0);
        }

        // 5. Durability
        if (ConfigManager.getBool("hudItemDurability", true)) {
            ItemStack hand = client.player.getMainHandItem();
            boolean inEditor = client.screen instanceof HudEditorScreen;
            if ((!hand.isEmpty() && hand.isDamageableItem()) || inEditor) {
                String txt = "Item (100%)";
                int durCol = 0xFF06D6A0;
                if (!hand.isEmpty() && hand.isDamageableItem()) {
                    int max = hand.getMaxDamage();
                    int left = max - hand.getDamageValue();
                    int pct = max > 0 ? (int) ((left * 100.0) / max) : 100;
                    durCol = pct > 50 ? 0xFF06D6A0 : (pct > 20 ? 0xFFFFD166 : 0xFFFF4D6D);
                    txt = hand.getHoverName().getString() + " (" + pct + "%)";
                }
                drawScaledTextWidget(ctx, font, "dur", "Item Durability", new String[]{"hudItemDurability"}, 8, 187, txt, bgColor, durCol, 0xFFF5F7FF);
            }
        }

        // 6. Biome
        if (ConfigManager.getBool("hudBiome", false) && client.level != null) {
            String biome = client.level.getBiome(client.player.blockPosition())
                    .unwrapKey().map(k -> k.identifier().getPath()).orElse("unknown");
            drawScaledTextWidget(ctx, font, "biome", "Biome", new String[]{"hudBiome"}, 8, 205, "BIOME: " + biome, bgColor, accentFull, 0xFFE2E8F0);
        }

        // 7. RAM %
        if (ConfigManager.getBool("hudRam", false)) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            long max = rt.maxMemory() / (1024 * 1024);
            int pct = max > 0 ? (int) ((used * 100) / max) : 0;
            drawScaledTextWidget(ctx, font, "ram", "RAM %", new String[]{"hudRam"}, 8, 223, "RAM: " + pct + "% (" + used + "MB)", bgColor, accentFull, 0xFFE2E8F0);
        }

        // 8. Server IP
        if (ConfigManager.getBool("hudServerIp", false)) {
            ServerData sd = client.getCurrentServer();
            String ip = streamerMode ? "[UKRYTE]" : (sd != null ? sd.ip : "Singleplayer");
            drawScaledTextWidget(ctx, font, "ip", "Server IP", new String[]{"hudServerIp"}, 8, 241, "IP: " + ip, bgColor, accentFull, 0xFFE2E8F0);
        }

        // 9. Armor % (ikony zbroi + procenty)
        if (ConfigManager.getBool("hudArmor", false)) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            List<ItemStack> equipped = new ArrayList<>();
            for (EquipmentSlot slot : slots) {
                ItemStack st = client.player.getItemBySlot(slot);
                if (!st.isEmpty()) {
                    equipped.add(st);
                }
            }

            if (equipped.isEmpty()) {
                drawScaledTextWidget(ctx, font, "armor", "Armor %", new String[]{"hudArmor"}, 8, 259, "ARMOR: Brak", bgColor, accentFull, 0xFFE2E8F0);
            } else {
                int x = ConfigManager.getWidgetX("armor", 8);
                int y = ConfigManager.getWidgetY("armor", 259);
                float scale = ConfigManager.getWidgetScale("armor");

                int totalW = 6;
                for (ItemStack st : equipped) {
                    String pctTxt = st.isDamageableItem()
                            ? ((int) (((st.getMaxDamage() - st.getDamageValue()) * 100.0) / Math.max(1, st.getMaxDamage()))) + "%"
                            : "";
                    totalW += 18 + (pctTxt.isEmpty() ? 4 : font.width(pctTxt) + 6);
                }
                int baseH = 20;

                ctx.pose().pushMatrix();
                ctx.pose().translate(x, y);
                ctx.pose().scale(scale, scale);

                ctx.fill(0, 0, totalW, baseH, bgColor);
                ctx.fill(0, 0, 2, baseH, accentFull);

                int curX = 5;
                for (ItemStack st : equipped) {
                    ctx.renderItem(st, curX, 2);
                    curX += 18;
                    if (st.isDamageableItem()) {
                        int pct = (int) (((st.getMaxDamage() - st.getDamageValue()) * 100.0) / Math.max(1, st.getMaxDamage()));
                        int col = pct > 50 ? 0xFF06D6A0 : (pct > 20 ? 0xFFFFD166 : 0xFFFF4D6D);
                        String pctTxt = pct + "%";
                        ctx.drawString(font, pctTxt, curX, 6, col, true);
                        curX += font.width(pctTxt) + 6;
                    } else {
                        curX += 4;
                    }
                }
                ctx.pose().popMatrix();

                lastBoxes.put("armor", new WidgetBox("armor", "Armor %", new String[]{"hudArmor"},
                        x, y, Math.round(totalW * scale), Math.round(baseH * scale)));
            }
        }

        // 10. Keystrokes
        if (ConfigManager.getBool("hudKeystrokes", true)) {
            int x = ConfigManager.getWidgetX("keys", 8);
            int y = ConfigManager.getWidgetY("keys", 280);
            float scale = ConfigManager.getWidgetScale("keys");
            ctx.pose().pushMatrix();
            ctx.pose().translate(x, y);
            ctx.pose().scale(scale, scale);
            renderKeystrokes(ctx, font, 0, 0, bgColor, accentFull);
            ctx.pose().popMatrix();
            lastBoxes.put("keys", new WidgetBox("keys", "Keystrokes", new String[]{"hudKeystrokes"},
                    x, y, Math.round(58 * scale), Math.round(68 * scale)));
        }

        // --- SIDECHAT CARDS ---
        if (!ConfigManager.isEnabled() || cards.isEmpty()) return;

        JsonObject hud = ConfigManager.getHudConfig();
        String pos = hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
        int offsetX = hud.has("offsetX") ? hud.get("offsetX").getAsInt() : 10;
        int y = hud.has("offsetY") ? hud.get("offsetY").getAsInt() : 36;
        int maxWidth = hud.has("maxWidth") ? hud.get("maxWidth").getAsInt() : 240;
        int gap = hud.has("gap") ? hud.get("gap").getAsInt() : 5;
        boolean rgbMode = "RGB".equalsIgnoreCase(ConfigManager.getTheme());
        boolean showBar = ConfigManager.getBool("showProgressBar", true);

        Iterator<Card> it = cards.iterator();
        while (it.hasNext()) {
            Card c = it.next();
            long age = now - c.createdAt;
            if (age >= c.durationMs) {
                it.remove();
                continue;
            }

            float slide = 1.0f;
            if (age < 260) {
                float t = age / 260.0f;
                slide = 1.0f - (float) Math.pow(1.0f - t, 3);
            } else if (c.durationMs - age < 200) {
                slide = (c.durationMs - age) / 200.0f;
            }

            List<FormattedCharSequence> lines = font.split(c.text, maxWidth - 14);
            int cardH = Math.max(18, lines.size() * 10 + 8);
            int baseX = "LEFT".equalsIgnoreCase(pos) ? offsetX : (screenW - maxWidth - offsetX);
            int shift = (int) ((1.0f - slide) * (maxWidth + 20));
            int drawX = "LEFT".equalsIgnoreCase(pos) ? baseX - shift : baseX + shift;
            int cardAccent = rgbMode ? accentFull : c.accentColor;

            ctx.fill(drawX, y, drawX + maxWidth, y + cardH, bgColor);
            ctx.fill(drawX, y, drawX + 3, y + cardH, cardAccent);

            if (showBar) {
                float progress = 1.0f - ((float) age / c.durationMs);
                int barW = (int) (maxWidth * Math.max(0f, progress));
                ctx.fill(drawX, y + cardH - 2, drawX + barW, y + cardH, cardAccent);
            }

            int textY = y + 4;
            for (FormattedCharSequence line : lines) {
                ctx.drawString(font, line, drawX + 8, textY, 0xFFF5F7FF, true);
                textY += 10;
            }
            y += cardH + gap;
        }
    }

    private static void drawScaledTextWidget(GuiGraphics ctx, Font font, String id, String name, String[] toggleKeys,
                                             int defX, int defY, String text, int bg, int accent, int textCol) {
        int x = ConfigManager.getWidgetX(id, defX);
        int y = ConfigManager.getWidgetY(id, defY);
        float scale = ConfigManager.getWidgetScale(id);
        int baseW = font.width(text) + 12;
        int baseH = 15;

        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(scale, scale);
        ctx.fill(0, 0, baseW, baseH, bg);
        ctx.fill(0, 0, 2, baseH, accent);
        ctx.drawString(font, text, 6, 4, textCol, true);
        ctx.pose().popMatrix();

        lastBoxes.put(id, new WidgetBox(id, name, toggleKeys, x, y, Math.round(baseW * scale), Math.round(baseH * scale)));
    }

    private static void renderKeystrokes(GuiGraphics ctx, Font font, int x, int y, int bg, int accent) {
        long win = GLFW.glfwGetCurrentContext();
        if (win == 0L) return;

        int s = 18;
        int g = 2;
        drawKey(ctx, font, x + s + g, y, s, s, "W", GLFW.glfwGetKey(win, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS, bg, accent);
        drawKey(ctx, font, x, y + s + g, s, s, "A", GLFW.glfwGetKey(win, GLFW.GLFW_KEY_A) == GLFW.GLFW_PRESS, bg, accent);
        drawKey(ctx, font, x + s + g, y + s + g, s, s, "S", GLFW.glfwGetKey(win, GLFW.GLFW_KEY_S) == GLFW.GLFW_PRESS, bg, accent);
        drawKey(ctx, font, x + (s + g) * 2, y + s + g, s, s, "D", GLFW.glfwGetKey(win, GLFW.GLFW_KEY_D) == GLFW.GLFW_PRESS, bg, accent);

        int fullW = s * 3 + g * 2;
        drawKey(ctx, font, x, y + (s + g) * 2, fullW, 12, "SPACE", GLFW.glfwGetKey(win, GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS, bg, accent);

        int halfW = (fullW - g) / 2;
        drawKey(ctx, font, x, y + (s + g) * 2 + 14, halfW, 14, "LMB", GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS, bg, accent);
        drawKey(ctx, font, x + halfW + g, y + (s + g) * 2 + 14, halfW, 14, "RMB", GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS, bg, accent);
    }

    private static void drawKey(GuiGraphics ctx, Font font, int x, int y, int w, int h, String label, boolean down, int bg, int accent) {
        ctx.fill(x, y, x + w, y + h, down ? accent : bg);
        ctx.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, down ? 0xFF090C18 : 0xFFF5F7FF);
    }
}
