package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class HudEditorScreen extends Screen {
    private boolean dragging = false;
    private boolean mouseWasDown = false;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    public HudEditorScreen() {
        super(Component.literal("HUD EDITOR"));
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        int accent = 0xFF000000 | ConfigManager.getThemeAccentRgb();

        // Lekkie przyciemnienie tła
        ctx.fill(0, 0, this.width, this.height, 0x6604060C);

        int hx = ConfigManager.getInt("hudX", 8);
        int hy = ConfigManager.getInt("hudY", 125);
        int boxW = 190;
        int boxH = ConfigManager.getBool("hudKeystrokes", false) ? 145 : 86;

        long win = GLFW.glfwGetCurrentContext();
        boolean mouseDown = win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (mouseDown && !mouseWasDown) {
            if (mouseX >= hx - 4 && mouseX <= hx + boxW + 4 && mouseY >= hy - 4 && mouseY <= hy + boxH + 4) {
                dragging = true;
                dragOffsetX = mouseX - hx;
                dragOffsetY = mouseY - hy;
            }
        } else if (!mouseDown && dragging) {
            dragging = false;
            ConfigManager.save();
        }
        mouseWasDown = mouseDown;

        if (dragging) {
            int nx = Math.max(4, Math.min(this.width - 40, mouseX - dragOffsetX));
            int ny = Math.max(4, Math.min(this.height - 30, mouseY - dragOffsetY));
            ConfigManager.getGlobal().addProperty("hudX", nx);
            ConfigManager.getGlobal().addProperty("hudY", ny);
            hx = nx;
            hy = ny;
        }

        // Ramka podglądu wokół HUD-a
        ctx.fill(hx - 3, hy - 3, hx + boxW + 3, hy - 2, accent);
        ctx.fill(hx - 3, hy + boxH + 2, hx + boxW + 3, hy + boxH + 3, accent);
        ctx.fill(hx - 3, hy - 3, hx - 2, hy + boxH + 3, accent);
        ctx.fill(hx + boxW + 2, hy - 3, hx + boxW + 3, hy + boxH + 3, accent);

        // Podpowiedź na środku ekranu
        ctx.drawCenteredString(this.font, "§lPRZECIĄGNIJ HUD MYSZKĄ", this.width / 2, 16, accent);
        ctx.drawCenteredString(this.font, "§7Pozycja: §fX=" + hx + "  Y=" + hy + "  §8|  §eESC aby zapisać i wyjść", this.width / 2, 28, 0xFFE2E8F0);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        ConfigManager.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
