package me.noramibu.lumentooltips.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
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
    @ModifyExpressionValue(
            method = "onButton",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/MouseHandler;simulateRightClick"
                                    + "(Lnet/minecraft/client/input/MouseButtonInfo;Z)"
                                    + "Lnet/minecraft/client/input/MouseButtonInfo;"))
    private MouseButtonInfo lumenTooltips$releaseSaveButton(
            MouseButtonInfo button, @Local(argsOnly = true) int action) {
        if (action == InputConstants.RELEASE) {
            LumenItemEditor.keyReleased(button);
        }
        return button;
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lumenTooltips$scrollTooltip(
            long window, double horizontalAmount, double verticalAmount, CallbackInfo callbackInfo) {
        if (LumenTooltipLayout.scroll(verticalAmount)) {
            callbackInfo.cancel();
        }
    }
}
