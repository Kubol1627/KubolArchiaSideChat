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

import java.util.ArrayList;
import java.util.List;

public class KubolMainMenuScreen extends Screen {
    private static class CustomBtn {
        final String label;
        final int x, y, w, h;
        final int accentRgb;
        final boolean hero;
        final Runnable action;
        float hover = 0f;

        CustomBtn(String label, int x, int y, int w, int h, int accentRgb, boolean hero, Runnable action) {
            this.label = label;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.accentRgb = accentRgb;
            this.hero = hero;
            this.action = action;
        }
    }

    private final List<CustomBtn> buttons = new ArrayList<>();
    private long openTime = 0L;
    private long lastFrameTime = 0L;
    private long copiedUntil = 0L;
    private boolean lmbWasDown = true;

    public KubolMainMenuScreen() {
        super(Component.literal("KubolArchia Client"));
    }

    @Override
    protected void init() {
        this.openTime = System.currentTimeMillis();
        this.lastFrameTime = this.openTime;
        this.lmbWasDown = true;

        buttons.clear();

        int leftX = 28;
        int btnW = 190;
        int startY = this.height / 2 - 14;

        // 1. Glowny przycisk KubolArchii (Hero)
        buttons.add(new CustomBtn(
                "▶  Zagraj na KubolArchii",
                leftX, startY, btnW, 28,
                0x9D4EDD, true,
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
                leftX, startY + 36, btnW, 22,
                0x4CC9F0, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new SelectWorldScreen(this));
                }
        ));

        buttons.add(new CustomBtn(
                "Multiplayer",
                leftX, startY + 63, btnW, 22,
                0x4361EE, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new JoinMultiplayerScreen(this));
                }
        ));

        // 3. Prawa strona: Client Panel, Options i Quit Game
        int rightW = 128;
        int rightX = this.width - rightW - 28;
        int rightY = startY + 9;

        buttons.add(new CustomBtn(
                "Client Panel",
                rightX, rightY, rightW, 22,
                0x4CC9F0, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new AdminPanelScreen(this));
                }
        ));

        buttons.add(new CustomBtn(
                "Options...",
                rightX, rightY + 27, rightW, 22,
                0x9D4EDD, false,
                () -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
                }
        ));

        buttons.add(new CustomBtn(
                "Quit Game",
                rightX, rightY + 54, rightW, 22,
                0xFF4D6D, false,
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

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, Math.max(0.001f, (now - lastFrameTime) / 1000f));
        lastFrameTime = now;

        float openT = Math.min(1f, (now - openTime) / 280f);
        float ease = 1f - (float) Math.pow(1f - openT, 3);
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 500.0));
        int neonCycle = KubolBackgroundRenderer.lerpColor(0x9D4EDD, 0x4CC9F0, pulse);

        // Wspolne animowane tlo
        KubolBackgroundRenderer.render(ctx, this.width, this.height, mouseX, mouseY);

        // Logo + pulsujacy pasek neonowy
        int logoSlide = (int) ((1f - ease) * -14);
        ctx.pose().pushMatrix();
        ctx.pose().translate(28f, 30f + logoSlide);
        ctx.pose().scale(2.5f, 2.5f);
        ctx.drawString(this.font, "§d§lKUBOL§b§lARCHIA", 0, 0, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), true);
        ctx.pose().popMatrix();

        int lineY = 58 + logoSlide;
        ctx.fill(28, lineY, 224, lineY + 2, KubolBackgroundRenderer.withAlpha(neonCycle, 0.9f * ease));
        ctx.fill(28, lineY + 2, 160, lineY + 3, KubolBackgroundRenderer.withAlpha(0x4CC9F0, 0.35f * ease));

        // Klikalna pigulka z IP serwera
        long win = GLFW.glfwGetCurrentContext();
        boolean lmbDown = win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean lmbClicked = lmbDown && !lmbWasDown;
        lmbWasDown = lmbDown;

        boolean copied = now < copiedUntil;
        String ipText = copied ? "§a✓ Skopiowano IP do schowka!" : "§7CLIENT  |  §bKubolArchia.aternos.me";
        int pillX = 28;
        int pillY = 66 + logoSlide;
        int pillW = this.font.width(ipText) + 18;
        int pillH = 16;
        boolean hoverIp = mouseX >= pillX && mouseX <= pillX + pillW && mouseY >= pillY && mouseY <= pillY + pillH;

        ctx.fill(pillX, pillY, pillX + pillW, pillY + pillH, KubolBackgroundRenderer.withAlpha(hoverIp ? 0x22203A : 0x131322, 0.82f * ease));
        ctx.fill(pillX, pillY, pillX + pillW, pillY + 1, KubolBackgroundRenderer.withAlpha(copied ? 0x06D6A0 : (hoverIp ? 0x4CC9F0 : 0x3A3658), ease));
        ctx.fill(pillX, pillY + pillH - 1, pillX + pillW, pillY + pillH, KubolBackgroundRenderer.withAlpha(copied ? 0x06D6A0 : (hoverIp ? 0x9D4EDD : 0x3A3658), ease));
        ctx.fill(pillX + 5, pillY + 6, pillX + 9, pillY + 10, KubolBackgroundRenderer.withAlpha(0x06D6A0, (0.55f + 0.45f * pulse) * ease));
        ctx.drawString(this.font, ipText, pillX + 13, pillY + 4, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);

        if (lmbClicked && hoverIp && this.minecraft != null) {
            this.minecraft.keyboardHandler.setClipboard("KubolArchia.aternos.me");
            copiedUntil = now + 2200L;
            playClick();
        }

        // Prawa gorna karta info
        int cardW = 148;
        int cardH = 50;
        int cardX = this.width - cardW - 28;
        int cardY = 30 + logoSlide;
        String nick = (this.minecraft != null && this.minecraft.getUser() != null) ? this.minecraft.getUser().getName() : "Gracz";

        ctx.fill(cardX, cardY, cardX + cardW, cardY + cardH, KubolBackgroundRenderer.withAlpha(0x111220, 0.78f * ease));
        ctx.fill(cardX, cardY, cardX + cardW, cardY + 2, KubolBackgroundRenderer.withAlpha(neonCycle, 0.85f * ease));
        ctx.drawString(this.font, "§d§lKUBOL CLIENT", cardX + 8, cardY + 8, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);
        ctx.drawString(this.font, "§7Gracz: §f" + nick, cardX + 8, cardY + 21, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);
        ctx.drawString(this.font, "§7Panel: §b" + ConfigManager.getKeyName(ConfigManager.getInt("menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT)), cardX + 8, cardY + 34, KubolBackgroundRenderer.withAlpha(0xFFFFFF, ease), false);

        // Customowe przyciski dark-glass
        int btnSlide = (int) ((1f - ease) * 16);
        Runnable pendingAction = null;

        for (CustomBtn b : buttons) {
            int bx = b.x;
            int by = b.y + btnSlide;
            boolean hovered = mouseX >= bx && mouseX <= bx + b.w && mouseY >= by && mouseY <= by + b.h;
            float target = hovered ? 1f : 0f;
            b.hover += (target - b.hover) * Math.min(1f, dt * 14f);

            int accent = b.hero ? neonCycle : b.accentRgb;

            if (b.hero) {
                int topC = KubolBackgroundRenderer.lerpColor(0x23113C, 0x34195C, b.hover);
                int botC = KubolBackgroundRenderer.lerpColor(0x111E3A, 0x18345E, b.hover);
                ctx.fillGradient(bx, by, bx + b.w, by + b.h, KubolBackgroundRenderer.withAlpha(topC, 0.92f * ease), KubolBackgroundRenderer.withAlpha(botC, 0.92f * ease));
            } else {
                int bg = KubolBackgroundRenderer.lerpColor(0x131422, 0x1E2036, b.hover);
                ctx.fill(bx, by, bx + b.w, by + b.h, KubolBackgroundRenderer.withAlpha(bg, (0.82f + 0.12f * b.hover) * ease));
            }

            int borderRgb = b.hero ? neonCycle : KubolBackgroundRenderer.lerpColor(0x2E3148, accent, b.hover);
            float borderA = (b.hero ? 0.95f : (0.65f + 0.35f * b.hover)) * ease;
            ctx.fill(bx, by, bx + b.w, by + 1, KubolBackgroundRenderer.withAlpha(borderRgb, borderA));
            ctx.fill(bx, by + b.h - 1, bx + b.w, by + b.h, KubolBackgroundRenderer.withAlpha(borderRgb, borderA));
            ctx.fill(bx, by, bx + 1, by + b.h, KubolBackgroundRenderer.withAlpha(borderRgb, borderA));
            ctx.fill(bx + b.w - 1, by, bx + b.w, by + b.h, KubolBackgroundRenderer.withAlpha(borderRgb, borderA));

            int barW = b.hero ? 3 : (int) (2 + b.hover * 2);
            ctx.fill(bx, by, bx + barW, by + b.h, KubolBackgroundRenderer.withAlpha(accent, (b.hero ? 1f : 0.4f + 0.6f * b.hover) * ease));

            int textColor = b.hero
                    ? 0xFFFFFF
                    : KubolBackgroundRenderer.lerpColor(0xD8DCEB, b.accentRgb == 0xFF4D6D ? 0xFF6B81 : 0xFFFFFF, b.hover);
            int textY = by + (b.h - 8) / 2;
            ctx.drawCenteredString(this.font, b.hero ? "§l" + b.label : b.label, bx + b.w / 2, textY, KubolBackgroundRenderer.withAlpha(textColor, ease));

            if (lmbClicked && hovered && pendingAction == null) {
                playClick();
                pendingAction = b.action;
            }
        }

        // Stopka
        String leftFoot = "KubolArchia Client  •  Fabric";
        String rightFoot = "Minecraft 1.21.11  |  by Kubol1627";
        ctx.drawString(this.font, leftFoot, 10, this.height - 14, KubolBackgroundRenderer.withAlpha(0x94A3B8, 0.7f * ease), false);
        ctx.drawString(this.font, rightFoot, this.width - this.font.width(rightFoot) - 10, this.height - 14, KubolBackgroundRenderer.withAlpha(0x94A3B8, 0.7f * ease), false);

        if (pendingAction != null) {
            pendingAction.run();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
