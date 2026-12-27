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

    private static String getFacing(float yaw) {
        float rot = (yaw % 360 + 360) % 360;
        if (rot >= 315 || rot < 45) return "S";
        if (rot < 135) return "W";
        if (rot < 225) return "N";
        return "E";
    }
