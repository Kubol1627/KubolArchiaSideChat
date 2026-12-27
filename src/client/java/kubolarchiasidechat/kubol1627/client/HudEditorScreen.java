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

        // Przycisk Resetuj Pozycje i Skale
        int rx = this.width / 2 - 68;
        int ry = 36;
        boolean hReset = mouseX >= rx && mouseX <= rx + 136 && mouseY >= ry && mouseY <= ry + 16;
        ctx.fill(rx, ry, rx + 136, ry + 16, hReset ? accent : 0xCC181822);
        ctx.drawCenteredString(this.font, "Resetuj Pozycje i Skale", this.width / 2, ry + 4, hReset ? 0xFF090C18 : 0xFFFFFFFF);
        if (clicked && hReset) {
            ConfigManager.resetWidgetPositions();
        }

        List<SideChatHud.WidgetBox> boxes = SideChatHud.getVisibleWidgets();
        boolean handledButton = false;

        // Ramki + przyciski [-], [+], [X] nad każdym widgetem
        for (SideChatHud.WidgetBox b : boxes) {
            boolean active = b.id.equals(draggingId);
            boolean hoverArea = mouseX >= b.x - 4 && mouseX <= b.x + Math.max(b.w, 42) + 4
                    && mouseY >= b.y - 16 && mouseY <= b.y + b.h + 4;
            int col = active ? 0xFF06D6A0 : (hoverArea ? accent : 0x88FFFFFF);

            ctx.fill(b.x - 2, b.y - 2, b.x + b.w + 2, b.y - 1, col);
            ctx.fill(b.x - 2, b.y + b.h + 1, b.x + b.w + 2, b.y + b.h + 2, col);
            ctx.fill(b.x - 2, b.y - 2, b.x - 1, b.y + b.h + 2, col);
            ctx.fill(b.x + b.w + 1, b.y - 2, b.x + b.w + 2, b.y + b.h + 2, col);

            if (hoverArea || active) {
                int by = Math.max(2, b.y - 14);
                int bxMinus = b.x;
                int bxPlus = b.x + 14;
                int bxDel = b.x + 28;

                boolean hMinus = mouseX >= bxMinus && mouseX <= bxMinus + 12 && mouseY >= by && mouseY <= by + 12;
                boolean hPlus = mouseX >= bxPlus && mouseX <= bxPlus + 12 && mouseY >= by && mouseY <= by + 12;
                boolean hDel = mouseX >= bxDel && mouseX <= bxDel + 12 && mouseY >= by && mouseY <= by + 12;

                ctx.fill(bxMinus, by, bxMinus + 12, by + 12, hMinus ? accent : 0xDD181824);
                ctx.drawCenteredString(this.font, "-", bxMinus + 6, by + 2, hMinus ? 0xFF090C18 : 0xFFFFFFFF);

                ctx.fill(bxPlus, by, bxPlus + 12, by + 12, hPlus ? accent : 0xDD181824);
                ctx.drawCenteredString(this.font, "+", bxPlus + 6, by + 2, hPlus ? 0xFF090C18 : 0xFFFFFFFF);

                ctx.fill(bxDel, by, bxDel + 12, by + 12, hDel ? 0xFFFF4D6D : 0xDD3A1624);
                ctx.drawCenteredString(this.font, "x", bxDel + 6, by + 2, 0xFFFFFFFF);

                String tag = b.name + " (" + ConfigManager.getWidgetScale(b.id) + "x)";
                ctx.drawString(this.font, tag, bxDel + 15, by + 2, col, true);

                if (clicked && hMinus) {
                    ConfigManager.changeWidgetScale(b.id, -0.1f);
                    handledButton = true;
                } else if (clicked && hPlus) {
                    ConfigManager.changeWidgetScale(b.id, 0.1f);
                    handledButton = true;
                } else if (clicked && hDel) {
                    for (String k : b.toggleKeys) {
                        ConfigManager.setBool(k, false);
                    }
                    handledButton = true;
                }
            }
        }

        if (clicked && !hReset && !handledButton) {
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
            int ny = Math.max(16, Math.min(this.height - 20, mouseY - dragOffsetY));
            ConfigManager.setWidgetPos(draggingId, nx, ny);
        }

        ctx.drawCenteredString(this.font, "§lPRZECIĄGNIJ WIDGETY  |  NAJEDŹ: [-] [+] SKALA  [x] USUŃ", this.width / 2, 10, accent);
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
