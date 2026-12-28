package kubolarchiasidechat.kubol1627.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KubolRemasteredUI {

    private static final int BG_DARK = 0x20252C;
    private static final int NEON_BLUE = 0x00D2FF;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof PauseScreen) {
                setupPauseAnimations(screen);
            } else if (screen instanceof OptionsScreen || screen instanceof OptionsSubScreen) {
                setupOptionsAnimations(screen);
            } else if (screen instanceof JoinMultiplayerScreen) {
                setupMultiplayerRemastered(screen, scaledWidth, scaledHeight);
            }
        });
    }

    // ==================== 1. MENU PAUZY ====================
    private static void setupPauseAnimations(Screen screen) {
        List<AbstractWidget> allWidgets = collectWidgets(screen);
        List<AbstractWidget> buttons = new ArrayList<>();
        for (AbstractWidget w : allWidgets) {
            if (w instanceof Button) {
                buttons.add(w);
            }
        }
        if (buttons.isEmpty()) return;

        Map<AbstractWidget, int[]> targets = new HashMap<>();
        Map<AbstractWidget, Float> hoverMap = new HashMap<>();

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;

        for (AbstractWidget w : buttons) {
            targets.put(w, new int[]{w.getX(), w.getY()});
            hoverMap.put(w, 0f);
            minX = Math.min(minX, w.getX());
            minY = Math.min(minY, w.getY());
            maxX = Math.max(maxX, w.getX() + w.getWidth());
            maxY = Math.max(maxY, w.getY() + w.getHeight());
        }

        final int panelX1 = minX - 14;
        final int panelY1 = Math.max(6, minY - 26);
        final int panelX2 = maxX + 14;
        final int panelY2 = maxY + 12;
        final long openTime = System.currentTimeMillis();
        final long[] lastFrame = {openTime};

        // W beforeRender TYLKO ruszamy przyciskami (nic nie rysujemy pod blurem!)
        ScreenEvents.beforeRender(screen).register((scr, gfx, mouseX, mouseY, delta) -> {
            long now = System.currentTimeMillis();
            float dt = Math.min(0.1f, (now - lastFrame[0]) / 1000f);
            lastFrame[0] = now;

            boolean animOn = ConfigManager.getBool("remasteredAnimations", true);

            for (int i = 0; i < buttons.size(); i++) {
                AbstractWidget w = buttons.get(i);
                int[] base = targets.get(w);
                float t = animOn ? easeOutCubic(clamp((now - openTime - i * 32L) / 280f)) : 1f;
                int enterOffset = Math.round((1f - t) * -28f);

                boolean hovered = isInside(mouseX, mouseY, base[0], base[1], w.getWidth(), w.getHeight()) && w.active && w.visible;
                float h = updateHover(hoverMap, w, hovered, dt);
                int hoverOffset = animOn ? Math.round(smoothstep(h) * 5f) : 0;

                w.setX(base[0] + enterOffset + hoverOffset);
                w.setY(base[1]);
            }
        });

        // W afterRender rysujemy ostry naglowek i ramke NA WIERZCHU (poza przyciskami)
        ScreenEvents.afterRender(screen).register((scr, gfx, mouseX, mouseY, delta) -> {
            long now = System.currentTimeMillis();
            boolean animOn = ConfigManager.getBool("remasteredAnimations", true);
            float panelT = animOn ? easeOutCubic(clamp((now - openTime) / 260f)) : 1f;

            int alpha = (int) (panelT * 235);
            int accent = ConfigManager.getThemeAccentRgb();
            int slideY = Math.round((1f - panelT) * 10f);

            int y1 = panelY1 + slideY;
            int y2 = panelY2 + slideY;
            int headerBottom = y1 + 18;

            // Ostry pasek naglowka nad przyciskami
            gfx.fill(panelX1, y1, panelX2, headerBottom, (alpha << 24) | BG_DARK);

            // Neonowa kreska u gory
            int barWidth = Math.round((panelX2 - panelX1) * panelT);
            gfx.fillGradient(panelX1, y1, panelX1 + barWidth, y1 + 2,
                    (alpha << 24) | accent, (alpha << 24) | NEON_BLUE);

            // Cienka ramka dookola panelu (nie zakrywa przyciskow)
            int borderCol = ((int) (panelT * 140) << 24) | accent;
            gfx.fill(panelX1, y2 - 1, panelX2, y2, borderCol);
            gfx.fill(panelX1, y1, panelX1 + 1, y2, borderCol);
            gfx.fill(panelX2 - 1, y1, panelX2, y2, borderCol);

            if (alpha > 20) {
                gfx.drawString(Minecraft.getInstance().font, "KUBOLARCHIA // PAUZA",
                        panelX1 + 8, y1 + 6, (alpha << 24) | 0xE6ECFF, true);
            }

            if (ConfigManager.getBool("remasteredHoverGlow", true)) {
                drawNeonHoverBorders(gfx, buttons, hoverMap);
            }
        });
    }

    // ==================== 2. MENU OPCJI ====================
    private static void setupOptionsAnimations(Screen screen) {
        List<AbstractWidget> widgets = collectWidgets(screen);
        List<AbstractWidget> lists = new ArrayList<>();
        List<AbstractWidget> buttons = new ArrayList<>();
        Map<AbstractWidget, int[]> targets = new HashMap<>();
        Map<AbstractWidget, Float> hoverMap = new HashMap<>();

        for (AbstractWidget w : widgets) {
            targets.put(w, new int[]{w.getX(), w.getY()});
            if (w instanceof AbstractSelectionList<?>) {
                lists.add(w);
            } else {
                buttons.add(w);
                hoverMap.put(w, 0f);
            }
        }

        final long openTime = System.currentTimeMillis();
        final long[] lastFrame = {openTime};

        ScreenEvents.beforeRender(screen).register((scr, gfx, mouseX, mouseY, delta) -> {
            long now = System.currentTimeMillis();
            float dt = Math.min(0.1f, (now - lastFrame[0]) / 1000f);
            lastFrame[0] = now;

            boolean animOn = ConfigManager.getBool("remasteredAnimations", true);

            float listT = animOn ? easeOutCubic(clamp((now - openTime) / 260f)) : 1f;
            int listSlide = Math.round((1f - listT) * 22f);
            for (AbstractWidget list : lists) {
                int[] base = targets.get(list);
                list.setY(base[1] + listSlide);
            }

            for (int i = 0; i < buttons.size(); i++) {
                AbstractWidget w = buttons.get(i);
                int[] base = targets.get(w);
                float t = animOn ? easeOutCubic(clamp((now - openTime - Math.min(i, 12) * 20L) / 260f)) : 1f;
                int enterY = Math.round((1f - t) * 18f);

                boolean hovered = isInside(mouseX, mouseY, base[0], base[1], w.getWidth(), w.getHeight()) && w.active && w.visible;
                float h = updateHover(hoverMap, w, hovered, dt);
                int hoverY = animOn ? Math.round(smoothstep(h) * -2f) : 0;

                w.setX(base[0]);
                w.setY(base[1] + enterY + hoverY);
            }
        });

        ScreenEvents.afterRender(screen).register((scr, gfx, mouseX, mouseY, delta) -> {
            if (ConfigManager.getBool("remasteredHoverGlow", true)) {
                drawNeonHoverBorders(gfx, buttons, hoverMap);
            }
        });
    }

    // ==================== 3. NOWY UKŁAD MULTIPLAYER ====================
    private static void setupMultiplayerRemastered(Screen screen, int width, int height) {
        List<Button> sidebarButtons = new ArrayList<>();
        AbstractWidget serverList = null;

        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractSelectionList<?> list) {
                serverList = list;
            } else if (child instanceof Button btn) {
                sidebarButtons.add(btn);
            }
        }

        final int sidebarW = 152;
        final int sidebarX = width - sidebarW;
        final int btnW = sidebarW - 20;
        final int btnX = sidebarX + 10;

        if (serverList != null) {
            serverList.setX(12);
            serverList.setY(34);
            serverList.setWidth(Math.max(140, sidebarX - 24));
            serverList.setHeight(Math.max(100, height - 46));
        }

        Map<AbstractWidget, int[]> targets = new HashMap<>();
        Map<AbstractWidget, Float> hoverMap = new HashMap<>();

        int startY = 44;
        int step = 25;
        for (int i = 0; i < sidebarButtons.size(); i++) {
            Button btn = sidebarButtons.get(i);
            btn.setWidth(btnW);
            btn.setHeight(20);

            int targetY;
            boolean isLast = (i == sidebarButtons.size() - 1);
            int normalY = startY + i * step;
            if (isLast && height - 32 > normalY + 6) {
                targetY = height - 32;
            } else {
                targetY = normalY;
            }

            btn.setX(btnX);
            btn.setY(targetY);
            targets.put(btn, new int[]{btnX, targetY});
            hoverMap.put(btn, 0f);
        }

        final AbstractWidget finalList = serverList;
        final int listBaseX = finalList != null ? finalList.getX() : 12;
        final long openTime = System.currentTimeMillis();
        final long[] lastFrame = {openTime};

        ScreenEvents.beforeRender(screen).register((scr, gfx, mouseX, mouseY, delta) -> {
            long now = System.currentTimeMillis();
            float dt = Math.min(0.1f, (now - lastFrame[0]) / 1000f);
            lastFrame[0] = now;

            boolean animOn = ConfigManager.getBool("remasteredAnimations", true);
            float sideT = animOn ? easeOutCubic(clamp((now - openTime) / 280f)) : 1f;

            if (finalList != null) {
                finalList.setX(listBaseX - Math.round((1f - sideT) * 20f));
            }

            for (int i = 0; i < sidebarButtons.size(); i++) {
                Button btn = sidebarButtons.get(i);
                int[] base = targets.get(btn);
                float t = animOn ? easeOutCubic(clamp((now - openTime - i * 35L) / 300f)) : 1f;
                int enterX = Math.round((1f - t) * 45f);

                boolean hovered = isInside(mouseX, mouseY, base[0], base[1], btn.getWidth(), btn.getHeight()) && btn.active && btn.visible;
                float h = updateHover(hoverMap, btn, hovered, dt);
                int hoverX = animOn ? Math.round(smoothstep(h) * -4f) : 0;

                btn.setX(base[0] + enterX + hoverX);
                btn.setY(base[1]);
            }
        });

        ScreenEvents.afterRender(screen).register((scr, gfx, mouseX, mouseY, delta) -> {
            long now = System.currentTimeMillis();
            boolean animOn = ConfigManager.getBool("remasteredAnimations", true);
            float sideT = animOn ? easeOutCubic(clamp((now - openTime) / 280f)) : 1f;

            int slideInX = Math.round((1f - sideT) * sidebarW);
            int curSidebarX = sidebarX + slideInX;
            int accent = ConfigManager.getThemeAccentRgb();

            // Ostry naglowek sidebara (nad przyciskami) + neonowa linia oddzielajaca
            gfx.fill(curSidebarX, 0, width + slideInX, 34, 0xE6000000 | BG_DARK);
            gfx.fillGradient(curSidebarX, 0, curSidebarX + 2, height,
                    0xFF000000 | accent, 0xFF000000 | NEON_BLUE);

            int textAlpha = (int) (sideT * 255);
            if (textAlpha > 20) {
                gfx.drawString(Minecraft.getInstance().font, "SERWERY // REMASTERED",
                        curSidebarX + 10, 14, (textAlpha << 24) | 0xE6ECFF, true);
            }

            if (ConfigManager.getBool("remasteredHoverGlow", true)) {
                List<AbstractWidget> listForGlow = new ArrayList<>(sidebarButtons);
                drawNeonHoverBorders(gfx, listForGlow, hoverMap);
            }
        });
    }

    // ==================== POMOCNICZE ====================
    private static List<AbstractWidget> collectWidgets(Screen screen) {
        List<AbstractWidget> out = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget w) {
                out.add(w);
            }
        }
        return out;
    }

    private static void drawNeonHoverBorders(GuiGraphics gfx, List<AbstractWidget> widgets, Map<AbstractWidget, Float> hoverMap) {
        int accent = ConfigManager.getThemeAccentRgb();
        for (AbstractWidget w : widgets) {
            if (!w.visible) continue;
            float h = hoverMap.getOrDefault(w, 0f);
            if (h <= 0.02f) continue;

            int alpha = (int) (smoothstep(h) * 230);
            int cTop = (alpha << 24) | accent;
            int cBot = (alpha << 24) | NEON_BLUE;

            int x1 = w.getX() - 1;
            int y1 = w.getY() - 1;
            int x2 = w.getX() + w.getWidth() + 1;
            int y2 = w.getY() + w.getHeight() + 1;

            gfx.fill(x1, y1, x2, y1 + 1, cTop);
            gfx.fill(x1, y2 - 1, x2, y2, cBot);
            gfx.fillGradient(x1, y1, x1 + 1, y2, cTop, cBot);
            gfx.fillGradient(x2 - 1, y1, x2, y2, cTop, cBot);
        }
    }

    private static float updateHover(Map<AbstractWidget, Float> map, AbstractWidget w, boolean hovered, float dt) {
        float val = map.getOrDefault(w, 0f);
        val += (hovered ? 1f : -1f) * dt * 9f;
        val = clamp(val);
        map.put(w, val);
        return val;
    }

    private static boolean isInside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float smoothstep(float t) {
        return t * t * (3f - 2f * t);
    }
}
