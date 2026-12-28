package kubolarchiasidechat.kubol1627.client.mixin;

import kubolarchiasidechat.kubol1627.client.KubolUiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
    @Unique
    private float kubol$hover = 0f;

    @Unique
    private long kubol$lastTime = 0L;

    @Inject(
            method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void kubolarchia$renderCustomButton(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Object self = this;
        if (!(self instanceof Button) && !(self instanceof CycleButton<?>)) {
            return;
        }
        if (self instanceof ImageButton || self instanceof SpriteIconButton) {
            return;
        }

        AbstractWidget widget = (AbstractWidget) self;
        Component msg = widget.getMessage();
        if (msg == null || msg.getString().isBlank()) {
            return;
        }

        long now = System.currentTimeMillis();
        float dt = kubol$lastTime == 0L ? 0.016f : Math.min(0.1f, Math.max(0.001f, (now - kubol$lastTime) / 1000f));
        kubol$lastTime = now;

        float target = (widget.active && widget.isHoveredOrFocused()) ? 1f : 0f;
        kubol$hover += (target - kubol$hover) * Math.min(1f, dt * 15f);

        int accent = KubolUiRenderer.resolveAccent(msg, widget.active);
        KubolUiRenderer.drawButton(
                guiGraphics,
                Minecraft.getInstance().font,
                widget.getX(),
                widget.getY(),
                widget.getWidth(),
                widget.getHeight(),
                msg,
                kubol$hover,
                widget.active,
                accent,
                false,
                1.0f
        );
        ci.cancel();
    }
}
