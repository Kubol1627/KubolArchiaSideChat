package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public class KubolUiRenderer {

    public static int resolveAccent(Component message, boolean active) {
        if (!active) return 0x4B5563;
        String raw = message != null ? message.getString() : "";
        String low = raw.toLowerCase(Locale.ROOT);

        if (low.contains("kubol")) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 500.0));
            return KubolBackgroundRenderer.lerpColor(0x9D4EDD, 0x4CC9F0, pulse);
        }
        if (low.contains("quit") || low.contains("delete") || low.contains("cancel")
                || low.contains("disconnect") || low.contains("reset") || low.contains("remove")
                || low.contains("usuń") || low.contains("anuluj") || low.contains("wyjdź")
                || low.contains("rozłącz") || low.contains("zakończ")) {
            return 0xFF4D6D;
        }
        if (low.contains("done") || low.contains("play") || low.contains("join")
                || low.contains("create") || low.contains("save") || low.contains("apply")
                || low.contains("gotowe") || low.contains("graj") || low.contains("dołącz")
                || low.contains("zapisz") || low.contains("stwórz")) {
            return 0x4CC9F0;
        }
        return ConfigManager.getThemeAccentRgb();
    }

    public static void drawButton(
            GuiGraphics ctx,
            Font font,
            int x,
            int y,
            int w,
            int h,
            Component label,
            float hover,
            boolean active,
            int accentRgb,
            boolean hero,
            float alpha
    ) {
        if (alpha <= 0.01f) return;
        float hov = active ? Math.max(0f, Math.min(1f, hover)) : 0f;

        // Cien pod przyciskiem
        ctx.fill(x + 1, y + h, x + w + 1, y + h + 2, KubolBackgroundRenderer.withAlpha(0x000000, 0.35f * alpha));

        // Tlo dark-glass z subtelnym pionowym gradientem
        if (!active) {
            ctx.fill(x, y, x + w, y + h, KubolBackgroundRenderer.withAlpha(0x0E0F18, 0.65f * alpha));
        } else if (hero) {
            int topC = KubolBackgroundRenderer.lerpColor(0x281345, 0x3C1D6B, hov);
            int botC = KubolBackgroundRenderer.lerpColor(0x112040, 0x1A3B6E, hov);
            ctx.fillGradient(x, y, x + w, y + h,
                    KubolBackgroundRenderer.withAlpha(topC, 0.94f * alpha),
                    KubolBackgroundRenderer.withAlpha(botC, 0.94f * alpha));
        } else {
            int topC = KubolBackgroundRenderer.lerpColor(0x171829, 0x242742, hov);
            int botC = KubolBackgroundRenderer.lerpColor(0x10111D, 0x1A1C32, hov);
            ctx.fillGradient(x, y, x + w, y + h,
                    KubolBackgroundRenderer.withAlpha(topC, (0.84f + 0.12f * hov) * alpha),
                    KubolBackgroundRenderer.withAlpha(botC, (0.88f + 0.10f * hov) * alpha));
        }

        // Animowany blysk (shimmer) na przycisku Hero
        if (hero && active) {
            long cycle = System.currentTimeMillis() % 2800L;
            if (cycle < 1100L) {
                float p = cycle / 1100f;
                int sx = x - 26 + (int) ((w + 52) * p);
                ctx.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
                ctx.fill(sx, y, sx + 22, y + h, KubolBackgroundRenderer.withAlpha(0xFFFFFF, 0.08f * alpha));
                ctx.fill(sx + 6, y, sx + 14, y + h, KubolBackgroundRenderer.withAlpha(0xFFFFFF, 0.11f * alpha));
                ctx.disableScissor();
            }
        }

        // Delikatny gorny blysk szkla (1px wewnatrz)
        if (active) {
            ctx.fill(x + 1, y + 1, x + w - 1, y + 2, KubolBackgroundRenderer.withAlpha(0xFFFFFF, (0.06f + 0.09f * hov) * alpha));
        }

        // Ramka 1px
        int borderRgb = !active
                ? 0x222536
                : (hero ? accentRgb : KubolBackgroundRenderer.lerpColor(0x2F334D, accentRgb, hov));
        float borderA = (!active ? 0.55f : (hero ? 0.96f : (0.68f + 0.32f * hov))) * alpha;
        int borderCol = KubolBackgroundRenderer.withAlpha(borderRgb, borderA);
        ctx.fill(x, y, x + w, y + 1, borderCol);
        ctx.fill(x, y + h - 1, x + w, y + h, borderCol);
        ctx.fill(x, y, x + 1, y + h, borderCol);
        ctx.fill(x + w - 1, y, x + w, y + h, borderCol);

        // Swiecacy pasek akcentu po lewej
        if (active) {
            int barW = hero ? 3 : (int) (2 + hov * 2);
            ctx.fill(x, y, x + barW, y + h, KubolBackgroundRenderer.withAlpha(accentRgb, (hero ? 1f : (0.45f + 0.55f * hov)) * alpha));
        }

        // Tekst z bezpiecznym przycinaniem i plynnym przewijaniem dla dlugich nazw
        if (label != null) {
            int textRgb;
            if (!active) {
                textRgb = 0x6C738A;
            } else if (hero) {
                textRgb = 0xFFFFFF;
            } else if (accentRgb == 0xFF4D6D) {
                textRgb = KubolBackgroundRenderer.lerpColor(0xE2D5DA, 0xFF6B81, hov);
            } else {
                textRgb = KubolBackgroundRenderer.lerpColor(0xD8DCEB, 0xFFFFFF, hov);
            }
            int textCol = KubolBackgroundRenderer.withAlpha(textRgb, alpha);
            int textY = y + (h - 8) / 2;
            int padLeft = active ? 7 : 5;
            int padRight = 5;
            int availW = Math.max(4, w - padLeft - padRight);
            int tw = font.width(label);

            ctx.enableScissor(x + padLeft - 1, y + 1, x + w - padRight + 1, y + h - 1);
            if (tw <= availW) {
                int tx = x + (w - tw) / 2 + (active ? 1 : 0);
                ctx.drawString(font, label, tx, textY, textCol, true);
            } else {
                int overflow = tw - availW;
                double t = (System.currentTimeMillis() % 4500L) / 4500.0;
                double wave = 0.5 - 0.5 * Math.cos(t * Math.PI * 2.0);
                int scrollX = (int) (overflow * wave);
                ctx.drawString(font, label, x + padLeft - scrollX, textY, textCol, true);
            }
            ctx.disableScissor();
        }
    }

    public static void drawSlider(
            GuiGraphics ctx,
            Font font,
            int x,
            int y,
            int w,
            int h,
            Component label,
            double value,
            float hover,
            boolean active
    ) {
        float hov = active ? Math.max(0f, Math.min(1f, hover)) : 0f;
        int accent = ConfigManager.getThemeAccentRgb();
        double val = Math.max(0.0, Math.min(1.0, value));

        // Cien + tlo
        ctx.fill(x + 1, y + h, x + w + 1, y + h + 2, 0x44000000);
        int bgTop = KubolBackgroundRenderer.lerpColor(0x121322, 0x1A1C33, hov);
        int bgBot = KubolBackgroundRenderer.lerpColor(0x0D0E1A, 0x131526, hov);
        ctx.fillGradient(x, y, x + w, y + h,
                KubolBackgroundRenderer.withAlpha(bgTop, 0.88f),
                KubolBackgroundRenderer.withAlpha(bgBot, 0.92f));

        // Neonowe wypelnienie paska
        int fillW = (int) Math.round((w - 2) * val);
        if (fillW > 0) {
            ctx.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1,
                    KubolBackgroundRenderer.withAlpha(accent, active ? (0.28f + 0.18f * hov) : 0.14f));
            ctx.fill(x + 1, y + h - 3, x + 1 + fillW, y + h - 1,
                    KubolBackgroundRenderer.withAlpha(accent, active ? 0.85f : 0.35f));
        }

        // Uchwyt suwaka
        int knobX = x + 1 + (int) Math.round((w - 6) * val);
        int knobCol = active ? KubolBackgroundRenderer.lerpColor(accent, 0xFFFFFF, 0.35f + 0.35f * hov) : 0x555B70;
        ctx.fill(knobX, y + 2, knobX + 4, y + h - 2, KubolBackgroundRenderer.withAlpha(knobCol, 0.95f));

        // Ramka 1px
        int borderRgb = active ? KubolBackgroundRenderer.lerpColor(0x2F334D, accent, hov) : 0x222536;
        int borderCol = KubolBackgroundRenderer.withAlpha(borderRgb, active ? (0.72f + 0.28f * hov) : 0.55f);
        ctx.fill(x, y, x + w, y + 1, borderCol);
        ctx.fill(x, y + h - 1, x + w, y + h, borderCol);
        ctx.fill(x, y, x + 1, y + h, borderCol);
        ctx.fill(x + w - 1, y, x + w, y + h, borderCol);

        // Tekst
        if (label != null) {
            int textCol = active ? 0xFFFFFFFF : 0xFF6C738A;
            int tw = font.width(label);
            int textY = y + (h - 8) / 2;
            ctx.enableScissor(x + 4, y + 1, x + w - 4, y + h - 1);
            ctx.drawString(font, label, x + (w - tw) / 2, textY, textCol, true);
            ctx.disableScissor();
        }
    }
}
