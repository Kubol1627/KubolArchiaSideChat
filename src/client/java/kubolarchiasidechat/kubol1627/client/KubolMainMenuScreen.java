package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

import java.util.Random;

public class KubolMainMenuScreen extends Screen {
    private static final int PARTICLE_COUNT = 55;
    private final float[] px = new float[PARTICLE_COUNT];
    private final float[] py = new float[PARTICLE_COUNT];
    private final float[] ps = new float[PARTICLE_COUNT];
    private final int[] pCol = new int[PARTICLE_COUNT];
    private boolean particlesInit = false;

    private int playBtnX, playBtnY, playBtnW, playBtnH;

    public KubolMainMenuScreen() {
        super(Component.literal("KubolArchia Client"));
    }

    @Override
    protected void init() {
        if (!particlesInit) {
            Random r = new Random();
            int[] palette = {0xFF9D4EDD, 0xFF7B2CBF, 0xFF4CC9F0, 0xFF4361EE, 0xFFB84DFF};
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                px[i] = r.nextFloat() * Math.max(1, this.width);
                py[i] = r.nextFloat() * Math.max(1, this.height);
                ps[i] = 0.25f + r.nextFloat() * 0.75f;
                pCol[i] = palette[r.nextInt(palette.length)];
            }
            particlesInit = true;
        }

        int leftX = 24;
        int btnW = 175;
        int btnH = 22;
        int startY = this.height / 2 - 28;

        this.playBtnX = leftX;
        this.playBtnY = startY;
        this.playBtnW = btnW;
        this.playBtnH = 26;

        // 1. Wielki przycisk na KubolArchia
        this.addRenderableWidget(Button.builder(
                Component.literal("§d§lZagraj na KubolArchii"),
                btn -> {
                    if (this.minecraft == null) return;
                    ServerAddress addr = ServerAddress.parseString("KubolArchia.aternos.me");
                    ServerData data = new ServerData("KubolArchia", "KubolArchia.aternos.me", ServerData.Type.OTHER);
                    ConnectScreen.startConnecting(this, this.minecraft, addr, data, false, null);
                }
        ).bounds(playBtnX, playBtnY, playBtnW, playBtnH).build());

        // 2. Singleplayer & Multiplayer po lewej
        this.addRenderableWidget(Button.builder(
                Component.literal("Singleplayer"),
                btn -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new SelectWorldScreen(this));
                }
        ).bounds(leftX, startY + 34, btnW, btnH).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Multiplayer"),
                btn -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new JoinMultiplayerScreen(this));
                }
        ).bounds(leftX, startY + 60, btnW, btnH).build());

        // 3. Options i Quit po prawej (jak na screenie)
        int rightW = 115;
        int rightX = this.width - rightW - 24;
        int rightY = this.height / 2 + 6;

        this.addRenderableWidget(Button.builder(
                Component.literal("Options..."),
                btn -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
                }
        ).bounds(rightX, rightY, rightW, btnH).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§cQuit Game"),
                btn -> {
                    if (this.minecraft != null) this.minecraft.stop();
                }
        ).bounds(rightX, rightY + 26, rightW, btnH).build());
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // Czarne tlo z lekkim fioletowo-niebieskim gradientem
        ctx.fillGradient(0, 0, this.width, this.height, 0xFF060710, 0xFF100B24);

        // Delikatne neonowe poswiaty w rogach
        ctx.fillGradient(0, 0, this.width / 2, this.height / 2, 0x267B2CBF, 0x00000000);
        ctx.fillGradient(this.width / 2, this.height / 2, this.width, this.height, 0x00000000, 0x264361EE);

        // Latajace czasteczki w kolorach KubolArchii
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            py[i] -= ps[i] * 0.55f;
            if (py[i] < -4) {
                py[i] = this.height + 4;
                px[i] = (px[i] + 73) % Math.max(1, this.width);
            }
            int x = (int) px[i];
            int y = (int) py[i];
            int size = ps[i] > 0.7f ? 3 : 2;
            ctx.fill(x, y, x + size, y + size, pCol[i]);
        }

        // Logo KubolArchia w lewym gornym rogu
        ctx.pose().pushMatrix();
        ctx.pose().translate(24, 34);
        ctx.pose().scale(2.4f, 2.4f);
        ctx.drawString(this.font, "§d§lKUBOL§b§lARCHIA", 0, 0, 0xFFFFFFFF, true);
        ctx.pose().popMatrix();

        ctx.drawString(this.font, "§7CLIENT EDITION  |  §bKubolArchia.aternos.me", 25, 62, 0xFFB8C0E0, true);

        // Neonowa ramka wokol przycisku "Zagraj na KubolArchii"
        ctx.fill(playBtnX - 2, playBtnY - 2, playBtnX + playBtnW + 2, playBtnY + playBtnH + 2, 0xFF9D4EDD);
        ctx.fill(playBtnX - 1, playBtnY - 1, playBtnX + playBtnW + 1, playBtnY + playBtnH + 1, 0xFF4CC9F0);

        super.render(ctx, mouseX, mouseY, delta);

        // Stopka
        String ver = "Minecraft 1.21.11  |  KubolArchia Client";
        ctx.drawString(this.font, ver, this.width - this.font.width(ver) - 8, this.height - 14, 0x88CBD5E1, false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
