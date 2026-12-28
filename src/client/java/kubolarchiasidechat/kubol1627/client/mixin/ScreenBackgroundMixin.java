package kubolarchiasidechat.kubol1627.client.mixin;

import kubolarchiasidechat.kubol1627.client.AdminPanelScreen;
import kubolarchiasidechat.kubol1627.client.KubolBackgroundRenderer;
import kubolarchiasidechat.kubol1627.client.KubolMainMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
    @Shadow
    public int width;

    @Shadow
    public int height;

    @Inject(
        method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void kubolarchia$customMenuBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        Object self = this;
        if (mc.level == null && !(self instanceof KubolMainMenuScreen) && !(self instanceof AdminPanelScreen)) {
            KubolBackgroundRenderer.render(guiGraphics, this.width, this.height, mouseX, mouseY);
            ci.cancel();
        }
    }
}
