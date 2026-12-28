package kubolarchiasidechat.kubol1627.client.mixin;

import kubolarchiasidechat.kubol1627.client.KubolUiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin {
    @Shadow
    protected double value;

    @Unique
    private float kubol$hover = 0f;

    @Unique
    private long kubol$lastTime = 0L;

    @Inject(
            method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void kubolarchia$renderCustomSlider(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractWidget widget = (AbstractWidget) (Object) this;

        long now = System.currentTimeMillis();
        float dt = kubol$lastTime == 0L ? 0.016f : Math.min(0.1f, Math.max(0.001f, (now - kubol$lastTime) / 1000f));
        kubol$lastTime = now;

        float target = (widget.active && widget.isHoveredOrFocused()) ? 1f : 0f;
        kubol$hover += (target - kubol$hover) * Math.min(1f, dt * 15f);

        KubolUiRenderer.drawSlider(
                guiGraphics,
                Minecraft.getInstance().font,
                widget.getX(),
                widget.getY(),
                widget.getWidth(),
                widget.getHeight(),
                widget.getMessage(),
                this.value,
                kubol$hover,
                widget.active
        );
        ci.cancel();
    }
}
