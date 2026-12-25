package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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

    private static final List<Card> cards = new ArrayList<>();

    public static boolean handleMessage(Component message) {
        if (!ConfigManager.isEnabled()) return true;

        String raw = message.getString().replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
        if (raw.isEmpty()) return true;

        JsonObject root = ConfigManager.getRoot();
        String profileName = "kubolarchia";
        if (root.has("global") && root.getAsJsonObject("global").has("activeProfile")) {
            profileName = root.getAsJsonObject("global").get("activeProfile").getAsString();
        }

        if (root.has("blacklist") && root.getAsJsonObject("blacklist").has(profileName)) {
            JsonObject bl = root.getAsJsonObject("blacklist").getAsJsonObject(profileName);
            if (bl.has("enabled") && bl.get("enabled").getAsBoolean() && bl.has("rules")) {
                for (JsonElement el : bl.getAsJsonArray("rules")) {
                    if (matchesRule(raw, el.getAsJsonObject())) {
                        return true;
                    }
                }
            }
        }

        if (root.has("filters") && root.getAsJsonObject("filters").has(profileName)) {
            JsonArray filters = root.getAsJsonObject("filters").getAsJsonArray(profileName);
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

                boolean hide = bestRule.has("hideFromMainChat") && bestRule.get("hideFromMainChat").getAsBoolean();
                return !hide;
            }
        }

        // Auto-filtry KubolArchii (łapią [Sklep], [Skrzynki], [Kasyno] itd. nawet jeśli nie ma ich w JSON)
        if (ConfigManager.isKubolAutoFilters()) {
            String low = raw.toLowerCase();
            if (low.contains("[sklep]") || low.contains("[itemshop]") || low.contains("[skup]") || low.contains("[rynek]")) {
                addCard(message, 0xFF00F5D4, 7000L);
                return true;
            }
            if (low.contains("[skrzynki]") || low.contains("[skrzynka]") || low.contains("[klucze]") || low.contains("[dzienna]")) {
                addCard(message, 0xFFFFD166, 8000L);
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
                return Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                        .matcher(text).find();
            } else {
                return text.toLowerCase().contains(pattern.toLowerCase());
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static void addCard(Component text, int color, long durationMs) {
        cards.add(0, new Card(text, color, durationMs));
        if (cards.size() > 7) {
            cards.remove(cards.size() - 1);
        }
        if (ConfigManager.isSoundsEnabled()) {
            Minecraft client = Minecraft.getInstance();
            client.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.25F, 0.35F)
            );
        }
    }

    public static void clearCards() {
        cards.clear();
    }

    public static void render(GuiGraphics ctx) {
        if (!ConfigManager.isEnabled()) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || cards.isEmpty()) return;

        Font font = client.font;
        int screenW = client.getWindow().getGuiScaledWidth();
        JsonObject hud = ConfigManager.getHudConfig();

        String pos = hud.has("position") ? hud.get("position").getAsString() : "RIGHT";
        int offsetX = hud.has("offsetX") ? hud.get("offsetX").getAsInt() : 10;
        int y = hud.has("offsetY") ? hud.get("offsetY").getAsInt() : 36;
        int maxWidth = hud.has("maxWidth") ? hud.get("maxWidth").getAsInt() : 240;
        int gap = hud.has("gap") ? hud.get("gap").getAsInt() : 5;

        int alphaBg = Math.max(80, Math.min(245, (int) (ConfigManager.getOpacityPercent() * 2.55f)));
        int bgColor = (alphaBg << 24) | 0x0B0F1E;
        boolean rgbMode = "RGB".equalsIgnoreCase(ConfigManager.getTheme());
        int rgbAccent = 0xFF000000 | ConfigManager.getThemeAccentRgb();

        long now = System.currentTimeMillis();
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

            int accent = rgbMode ? rgbAccent : c.accentColor;

            ctx.fill(drawX, y, drawX + maxWidth, y + cardH, bgColor);
            ctx.fill(drawX, y, drawX + 3, y + cardH, accent);

            float progress = 1.0f - ((float) age / c.durationMs);
            int barW = (int) (maxWidth * Math.max(0f, progress));
            ctx.fill(drawX, y + cardH - 2, drawX + barW, y + cardH, accent);

            int textY = y + 4;
            for (FormattedCharSequence line : lines) {
                ctx.drawString(font, line, drawX + 8, textY, 0xFFF5F7FF, true);
                textY += 10;
            }

            y += cardH + gap;
        }
    }
}
