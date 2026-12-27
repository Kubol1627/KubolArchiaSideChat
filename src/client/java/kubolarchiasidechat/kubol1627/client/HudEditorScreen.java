package kubolarchiasidechat.kubol1627.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class HudEditorScreen extends Screen {
    private String draggingId = null;
    private boolean mouseWasDown = false;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    public HudEditorScreen() {
        super(Component.literal("HUD EDITOR"));
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        int accent = 0xFF000000 | ConfigManager.getThemeAccentRgb();
        ctx.fill(0, 0, this.width, this.height, 0x5504060C);

        long win = GLFW.glfwGetCurrentContext();
        boolean mouseDown = win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean clicked = mouseDown && !mouseWasDown;

        // Przycisk Resetuj Pozycje na górze
        int rx = this.width / 2 - 55;
        int ry = 36;
        boolean hReset = mouseX >= rx && mouseX <= rx + 110 && mouseY >= ry && mouseY <= ry + 16;
        ctx.fill(rx, ry, rx + 110, ry + 16, hReset ? accent : 0xCC181822);
        ctx.drawCenteredString(this.font, "Resetuj Pozycje", this.width / 2, ry + 4, hReset ? 0xFF090C18 : 0xFFFFFFFF);
        if (clicked && hReset) {
            ConfigManager.resetWidgetPositions();
        }

        List<SideChatHud.WidgetBox> boxes = SideChatHud.getVisibleWidgets();

        if (clicked && !hReset) {
            for (SideChatHud.WidgetBox b : boxes) {
                if (mouseX >= b.x - 3 && mouseX <= b.x + b.w + 3 && mouseY >= b.y - 3 && mouseY <= b.y + b.h + 3) {
                    draggingId = b.id;
                    dragOffsetX = mouseX - b.x;
                    dragOffsetY = mouseY - b.y;
                    break;
                }
            }
        } else if (!mouseDown && draggingId != null) {
            draggingId = null;
            ConfigManager.save();
        }
        mouseWasDown = mouseDown;

        if (draggingId != null) {
            int nx = Math.max(2, Math.min(this.width - 30, mouseX - dragOffsetX));
            int ny = Math.max(2, Math.min(this.height - 20, mouseY - dragOffsetY));
            ConfigManager.setWidgetPos(draggingId, nx, ny);
        }

        // Ramki wokół każdego osobnego widgetu
        for (SideChatHud.WidgetBox b : boxes) {
            boolean active = b.id.equals(draggingId);
            boolean hover = mouseX >= b.x - 3 && mouseX <= b.x + b.w + 3 && mouseY >= b.y - 3 && mouseY <= b.y + b.h + 3;
            int col = active ? 0xFF06D6A0 : (hover ? accent : 0x99FFFFFF);

            ctx.fill(b.x - 2, b.y - 2, b.x + b.w + 2, b.y - 1, col);
            ctx.fill(b.x - 2, b.y + b.h + 1, b.x + b.w + 2, b.y + b.h + 2, col);
            ctx.fill(b.x - 2, b.y - 2, b.x - 1, b.y + b.h + 2, col);
            ctx.fill(b.x + b.w + 1, b.y - 2, b.x + b.w + 2, b.y + b.h + 2, col);

            if (hover || active) {
                ctx.drawString(this.font, b.name, b.x, b.y - 10, col, true);
            }
        }

        ctx.drawCenteredString(this.font, "§lPRZECIĄGNIJ KAŻDY ELEMENT OSOBNO MYSZKĄ", this.width / 2, 10, accent);
        ctx.drawCenteredString(this.font, "§7ESC aby zapisać i wrócić do gry", this.width / 2, 22, 0xFFE2E8F0);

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
