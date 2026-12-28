package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class KubolMainMenuScreen extends Screen {
    private static final String[] SPLASHES = {
            "Zero pay-to-win taxów!",
            "MegaHack UI + SideChat w jednym!",
            "Kliknij IP żeby skopiować!",
            "Najlepszy SMP: KubolArchia.aternos.me",
            "R-SHIFT otwiera panel w każdym miejscu!",
            "Zrobione w 100% dla KubolArchii!"
    };
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static class CustomBtn {
        final Component label;
        final int x, y, w, h;
        final int fixedAccent;
        final boolean useThemeAccent;
        final boolean hero;
        final Runnable action;
        float hover = 0f;

        CustomBtn(String label, int x, int y, int w, int h, int fixedAccent, boolean useThemeAccent, boolean hero, Runnable action) {
            this.label = Component.literal(label);
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.fixedAccent = fixedAccent;
            this.useThemeAccent = useThemeAccent;
            this.hero = hero;
            this.action = action;
        }
    }

    private final List<CustomBtn> buttons = new ArrayList<>();
    private final String splash;
    private long openTime = 0L;
    private long lastFrameTime = 0L;
    private long copiedUntil = 0L;
    private boolean lmbWasDown = true;

    public KubolMainMenuScreen() {
        super(Component.literal("KubolArchia Client"));
        this.splash = SPLASHES[new Random().nextInt(SPLASHES.length)];
    }

    @Override
    protected void init() {
        this.openTime = System.currentTimeMillis();
        this.lastFrameTime = this.openTime;
        this.lmbWasDown = true;

        buttons.clear();

        int leftX = 28;
        int btnW = 200;
        int startY = this.height / 2 - 4;

        // 1. Glowny przycisk KubolArchii (Hero)
        buttons.add(new CustomBtn(
                "§l▶  Zagraj na KubolArchii",
                leftX, startY, btnW, 30,
                0x9D4EDD, false, true,
                () -> {
                    if (this.minecraft == null) return;
                    ServerAddress addr = ServerAddress.parseString("KubolArchia.aternos.me");
                    ServerData data = new ServerData("KubolArchia", "KubolArchia.aternos.me", ServerData.Type.OTHER);
                    ConnectScreen.startConnecting(this, this.minecraft, addr, data, false, null);
                }
        ));

        // 2. Singleplayer & Multiplayer
        buttons.add(new CustomBtn(
                "Singleplayer",
                leftX, startY + 38, btnW, 23,
                0x4CC9F0, false, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new SelectWorldScreen(this));
                }
        ));

        buttons.add(new CustomBtn(
                "Multiplayer",
                leftX, startY + 66, btnW, 23,
                0x4361EE, false, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new JoinMultiplayerScreen(this));
                }
        ));

        // 3. Prawa strona: Client Panel, Options i Quit Game
        int rightW = 136;
        int rightX = this.width - rightW - 28;
        int rightY = startY + 10;

        buttons.add(new CustomBtn(
                "§d✦ §fClient Panel",
                rightX, rightY, rightW, 23,
                0x4CC9F0, true, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new AdminPanelScreen(this));
                }
        ));

        buttons.add(new CustomBtn(
                "Options...",
                rightX, rightY + 28, rightW, 23,
                0x9D4EDD, true, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
                }
        ));

        buttons.add(new CustomBtn(
                "Quit Game",
                rightX, rightY + 56, rightW, 23,
                0xFF4D6D, false, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.stop();
                }
        ));
    }

    private void playClick() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.85F, 0.22F)
            );
        }
    }

    private void drawCornerAccents(GuiGraphics ctx, int x, int y, int w, int h, int col) {
        int len = 7;
        ctx.fill(x, y, x + len, y + 1, col);
        ctx.fill(x, y, x + 1, y + len, col);
        ctx.fill(x + w - len, y, x + w, y + 1, col);
        ctx.fill(x + w - 1, y, x + w, y + len, col);
        ctx.fill(x, y + h - 1, x + len, y + h, col);
        ctx.fill(x, y + h - len, x + 1, y + h, col);
        ctx.fill(x + w - len, y + h - 1, x + w, y + h, col);
        ctx.fill(x + w - 1, y + h - len, x + w, y + h, col);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, Math.max(0.001f, (now - lastFrameTime) / 1000f));
        lastFrameTime = now;

        float openT = Math.min(1f, (now - openTime) / 300f);
        float ease = 1f - (float) Math.pow(1f - openT, 3);
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 500.0));
        int themeAccent = ConfigManager.getThemeAccentRgb();
        int neonCycle = KubolBackgroundRenderer.lerpColor(themeAccent, 0x4CC9F0, pulse);

        // Wspolne animowane tlo z konstelacjami
        KubolBackgroundRenderer.render(ctx, this.width, this.height, mouseX, mouseY);

        // 1. Logo z delikatnym glowem + animowany pasek pod logo
        int logoSlide = (int) ((1f - ease) * -14);
        ctx.fill(22, 22 + logoSlide, 240, 56 + logoSlide, KubolBackgroundRenderer.withAlpha(neonCycle, 0.08f * ease));

        ctx.pose().pushMatrix();
        ctx.pose().translate(28f, 26f + logoSlide);
        ctx.pose().scale(2.6f, 2.6f);
        ctx.drawString(this.font, "§d§lKUBOL§b§lARCHIA", 0, 0, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), true);
        ctx.pose().popMatrix();

        int lineY = 55 + logoSlide;
        int lineW = 204;
        ctx.fill(28, lineY, 28 + lineW, lineY + 2, KubolBackgroundRenderer.withAlpha(neonCycle, 0.9f * ease));
        // Latajacy blysk po linii pod logo
        int dotX = 28 + (int) (((now % 2400L) / 2400f) * (lineW - 22));
        ctx.fill(dotX, lineY, dotX + 22, lineY + 2, KubolBackgroundRenderer.withAlpha(0xFFFFFF, 0.75f * ease));

        // Splash pod logo
        ctx.drawString(this.font, "§7✦ §f" + splash, 29, 62 + logoSlide, KubolBackgroundRenderer.withAlpha(0xCBD5E1, 0.88f * ease), false);

        // 2. Klikalna pigulka z IP serwera
        long win = GLFW.glfwGetCurrentContext();
        boolean lmbDown = win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean lmbClicked = lmbDown && !lmbWasDown;
        lmbWasDown = lmbDown;

        boolean copied = now < copiedUntil;
        String ipText = copied ? "§a✓ Skopiowano IP do schowka!" : "§7IP: §bKubolArchia.aternos.me  §8[Kopiuj]";
        int pillX = 28;
        int pillY = 76 + logoSlide;
        int pillW = this.font.width(ipText) + 18;
        int pillH = 17;
        boolean hoverIp = mouseX >= pillX && mouseX <= pillX + pillW && mouseY >= pillY && mouseY <= pillY + pillH;

        ctx.fill(pillX, pillY, pillX + pillW, pillY + pillH, KubolBackgroundRenderer.withAlpha(hoverIp ? 0x24223E : 0x131424, 0.86f * ease));
        int ipBorder = copied ? 0x06D6A0 : (hoverIp ? neonCycle : 0x363A59);
        ctx.fill(pillX, pillY, pillX + pillW, pillY + 1, KubolBackgroundRenderer.withAlpha(ipBorder, ease));
        ctx.fill(pillX, pillY + pillH - 1, pillX + pillW, pillY + pillH, KubolBackgroundRenderer.withAlpha(ipBorder, ease));
        ctx.fill(pillX, pillY, pillX + 1, pillY + pillH, KubolBackgroundRenderer.withAlpha(ipBorder, ease));
        ctx.fill(pillX + pillW - 1, pillY, pillX + pillW, pillY + pillH, KubolBackgroundRenderer.withAlpha(ipBorder, ease));
        ctx.fill(pillX + 5, pillY + 6, pillX + 9, pillY + 10, KubolBackgroundRenderer.withAlpha(0x06D6A0, (0.55f + 0.45f * pulse) * ease));
        ctx.drawString(this.font, ipText, pillX + 13, pillY + 4, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);

        if (lmbClicked && hoverIp && this.minecraft != null) {
            this.minecraft.keyboardHandler.setClipboard("KubolArchia.aternos.me");
            copiedUntil = now + 2200L;
            playClick();
        }

        // 3. Prawa gorna karta profilu + zegar + klikalna zmiana motywu
        int cardW = 160;
        int cardH = 74;
        int cardX = this.width - cardW - 28;
        int cardY = 26 + logoSlide;
        String nick = (this.minecraft != null && this.minecraft.getUser() != null) ? this.minecraft.getUser().getName() : "Gracz";
        int fps = this.minecraft != null ? this.minecraft.getFps() : 0;
        String clock = LocalTime.now().format(CLOCK_FMT);
        String keyName = ConfigManager.getKeyName(ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT));

        ctx.fillGradient(cardX, cardY, cardX + cardW, cardY + cardH,
                KubolBackgroundRenderer.withAlpha(0x161728, 0.84f * ease),
                KubolBackgroundRenderer.withAlpha(0x0F101D, 0.88f * ease));
        ctx.fill(cardX, cardY, cardX + cardW, cardY + 2, KubolBackgroundRenderer.withAlpha(neonCycle, 0.92f * ease));
        drawCornerAccents(ctx, cardX, cardY, cardW, cardH, KubolBackgroundRenderer.withAlpha(neonCycle, 0.75f * ease));

        ctx.drawString(this.font, "§d§lKUBOL CLIENT", cardX + 9, cardY + 8, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);
        ctx.drawString(this.font, "§8" + clock, cardX + cardW - this.font.width(clock) - 8, cardY + 8, KubolBackgroundRenderer.withAlpha(0x94A3B8, ease), false);
        ctx.drawString(this.font, "§7Gracz: §f" + nick, cardX + 9, cardY + 21, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);
        ctx.drawString(this.font, "§7Panel: §b" + keyName + "  §8|  §a" + fps + " FPS", cardX + 9, cardY + 33, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);

        // Klikalny przycisk zmiany motywu w karcie
        int thX = cardX + 8;
        int thY = cardY + 48;
        int thW = cardW - 16;
        int thH = 18;
        boolean hoverTheme = mouseX >= thX && mouseX <= thX + thW && mouseY >= thY && mouseY <= thY + thH;
        KubolUiRenderer.drawButton(
                ctx, this.font, thX, thY, thW, thH,
                Component.literal("§7Motyw: §f" + ConfigManager.getTheme()),
                hoverTheme ? 1f : 0f, true, themeAccent, false, ease
        );
        if (lmbClicked && hoverTheme) {
            ConfigManager.cycleTheme();
            playClick();
        }

        // 4. Glowne przyciski z plynnym slide'em po najechaniu
        int btnSlide = (int) ((1f - ease) * 18);
        Runnable pendingAction = null;

        for (CustomBtn b : buttons) {
            int baseX = b.x;
            int by = b.y + btnSlide;
            boolean hovered = mouseX >= baseX && mouseX <= baseX + b.w && mouseY >= by && mouseY <= by + b.h;
            float target = hovered ? 1f : 0f;
            b.hover += (target - b.hover) * Math.min(1f, dt * 14f);

            int slideX = (baseX < this.width / 2) ? (int) (b.hover * 4f) : (int) (-b.hover * 4f);
            int bx = baseX + slideX;
            int accent = b.hero ? neonCycle : (b.useThemeAccent ? themeAccent : b.fixedAccent);

            KubolUiRenderer.drawButton(ctx, this.font, bx, by, b.w, b.h, b.label, b.hover, true, accent, b.hero, ease);

            if (lmbClicked && hovered && pendingAction == null) {
                playClick();
                pendingAction = b.action;
            }
        }

        // 5. Stopka z eleganckim paskiem na dole
        int footY = this.height - 18;
        ctx.fill(0, footY - 3, this.width, this.height, KubolBackgroundRenderer.withAlpha(0x090A14, 0.65f * ease));
        ctx.fill(0, footY - 3, this.width, footY - 2, KubolBackgroundRenderer.withAlpha(neonCycle, 0.25f * ease));
        String leftFoot = "KubolArchia Client  •  Fabric 1.21.11";
        String rightFoot = "by Kubol1627  |  R-SHIFT = Panel";
        ctx.drawString(this.font, leftFoot, 10, footY + 2, KubolBackgroundRenderer.withAlpha(0x94A3B8, 0.82f * ease), false);
        ctx.drawString(this.font, rightFoot, this.width - this.font.width(rightFoot) - 10, footY + 2, KubolBackgroundRenderer.withAlpha(0x94A3B8, 0.82f * ease), false);

        if (pendingAction != null) {
            pendingAction.run();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
