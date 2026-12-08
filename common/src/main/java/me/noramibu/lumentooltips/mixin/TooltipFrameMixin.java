package me.noramibu.lumentooltips.mixin;

import me.noramibu.lumentooltips.tooltip.layout.LumenTooltipLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class TooltipFrameMixin {
    @Inject(method = "extractDeferredElements", at = @At("RETURN"))
    private void lumenTooltips$finishTooltipFrame(CallbackInfo callbackInfo) {
        LumenTooltipLayout.finishFrame();
    }
}
