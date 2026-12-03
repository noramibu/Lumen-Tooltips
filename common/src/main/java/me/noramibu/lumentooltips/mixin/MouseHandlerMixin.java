package me.noramibu.lumentooltips.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import me.noramibu.lumentooltips.client.LumenItemEditor;
import me.noramibu.lumentooltips.tooltip.layout.LumenTooltipLayout;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void lumenTooltips$releaseSaveButton(
            long window, MouseButtonInfo button, int action, CallbackInfo callbackInfo) {
        if (action == InputConstants.RELEASE) {
            LumenItemEditor.keyReleased(button);
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lumenTooltips$scrollTooltip(
            long window, double horizontalAmount, double verticalAmount, CallbackInfo callbackInfo) {
        if (LumenTooltipLayout.scroll(verticalAmount)) {
            callbackInfo.cancel();
        }
    }
}
