package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

public class KubolBackgroundRenderer {
    private static final int PARTICLE_COUNT = 65;
    private static final float[] px = new float[PARTICLE_COUNT];
    private static final float[] py = new float[PARTICLE_COUNT];
    private static final float[] ps = new float[PARTICLE_COUNT];
    private static final int[] pCol = new int[PARTICLE_COUNT];
    private static boolean init = false;
    private static long lastTime = 0L;

    private static void ensureInit() {
        if (init) return;
        Random r = new Random();
        int[] palette = {0x9D4EDD, 0x7B2CBF, 0x4CC9F0, 0x4361EE, 0xC77DFF};
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = r.nextFloat();
            py[i] = r.nextFloat();
            ps[i] = 0.3f + r.nextFloat() * 0.9f;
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

        // Plynne ciemne tlo z poswiata u gory i na dole
        ctx.fillGradient(0, 0, width, height, 0xFF060711, 0xFF120B26);
        ctx.fillGradient(0, 0, width, height / 3, 0x287B2CBF, 0x00000000);
        ctx.fillGradient(0, (height * 2) / 3, width, height, 0x00000000, 0x284361EE);

        // Czasteczki z paralaksa
        float parX = (mouseX - width / 2f) * 0.025f;
        float parY = (mouseY - height / 2f) * 0.025f;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            py[i] -= (ps[i] * dt * 24f) / Math.max(1f, height);
            if (py[i] < -0.03f) {
                py[i] = 1.03f;
                px[i] = (px[i] + 0.173f) % 1.0f;
            }
            int x = (int) (px[i] * width - parX * ps[i]);
            int y = (int) (py[i] * height - parY * ps[i]);
            int size = ps[i] > 0.85f ? 3 : 2;
            int rgb = pCol[i];

            ctx.fill(x - 1, y - 1, x + size + 1, y + size + 1, withAlpha(rgb, 0.22f));
            ctx.fill(x, y, x + size, y + size, withAlpha(rgb, 0.88f));
        }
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
