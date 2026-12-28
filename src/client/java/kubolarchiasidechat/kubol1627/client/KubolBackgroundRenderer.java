package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

public class KubolBackgroundRenderer {
    private static final int PARTICLE_COUNT = 52;
    private static final float[] px = new float[PARTICLE_COUNT];
    private static final float[] py = new float[PARTICLE_COUNT];
    private static final float[] ps = new float[PARTICLE_COUNT];
    private static final int[] pCol = new int[PARTICLE_COUNT];
    private static final int[] screenX = new int[PARTICLE_COUNT];
    private static final int[] screenY = new int[PARTICLE_COUNT];
    private static boolean init = false;
    private static long lastTime = 0L;

    private static void ensureInit() {
        if (init) return;
        Random r = new Random();
        int[] palette = {0x9D4EDD, 0x7B2CBF, 0x4CC9F0, 0x4361EE, 0xC77DFF};
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = r.nextFloat();
            py[i] = r.nextFloat();
            ps[i] = 0.35f + r.nextFloat() * 0.85f;
            pCol[i] = palette[r.nextInt(palette.length)];
        }
        lastTime = System.currentTimeMillis();
        init = true;
    }

    public static void render(GuiGraphics ctx, int width, int height, int mouseX, int mouseY) {
        ensureInit();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, Math.max(0f, (now - lastTime) / 1000f));
        lastTime = now;

        float breathe = (float) (0.5 + 0.5 * Math.sin(now / 1400.0));
        int accent = ConfigManager.getThemeAccentRgb();

        // 1. Plynne ciemne tlo + oddychajaca poswiata
        ctx.fillGradient(0, 0, width, height, 0xFF05060F, 0xFF100A24);
        ctx.fillGradient(0, 0, width, height / 2, withAlpha(accent, 0.11f + 0.07f * breathe), 0x00000000);
        ctx.fillGradient(0, height / 2, width, height, 0x00000000, withAlpha(0x4361EE, 0.11f + 0.06f * (1f - breathe)));

        // 2. Aktualizacja pozycji czasteczek
        float parX = (mouseX - width / 2f) * 0.028f;
        float parY = (mouseY - height / 2f) * 0.028f;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            py[i] -= (ps[i] * dt * 22f) / Math.max(1f, height);
            if (py[i] < -0.04f) {
                py[i] = 1.04f;
                px[i] = (px[i] + 0.173f) % 1.0f;
            }
            screenX[i] = (int) (px[i] * width - parX * ps[i]);
            screenY[i] = (int) (py[i] * height - parY * ps[i]);
        }

        // 3. Subtelne neonowe linie (konstelacje miedzy bliskimi kropkami)
        int maxDistSq = 66 * 66;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            int links = 0;
            for (int j = i + 1; j < PARTICLE_COUNT && links < 2; j++) {
                int dx = screenX[j] - screenX[i];
                int dy = screenY[j] - screenY[i];
                int dSq = dx * dx + dy * dy;
                if (dSq < maxDistSq && dSq > 4) {
                    float strength = 1f - (float) Math.sqrt(dSq) / 66f;
                    int lineCol = withAlpha(pCol[i], strength * 0.20f);
                    int steps = 7;
                    for (int s = 1; s < steps; s++) {
                        int lx = screenX[i] + (dx * s) / steps;
                        int ly = screenY[i] + (dy * s) / steps;
                        ctx.fill(lx, ly, lx + 1, ly + 1, lineCol);
                    }
                    links++;
                }
            }
        }

        // 4. Rysowanie czasteczek z poswiata
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            int x = screenX[i];
            int y = screenY[i];
            int size = ps[i] > 0.85f ? 3 : 2;
            int rgb = pCol[i];

            ctx.fill(x - 1, y - 1, x + size + 1, y + size + 1, withAlpha(rgb, 0.24f));
            ctx.fill(x, y, x + size, y + size, withAlpha(rgb, 0.90f));
        }

        // 5. Delikatna winieta na gorze i dole
        ctx.fillGradient(0, 0, width, 24, 0x55000000, 0x00000000);
        ctx.fillGradient(0, height - 28, width, height, 0x00000000, 0x77000000);
    }

    public static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }
}
