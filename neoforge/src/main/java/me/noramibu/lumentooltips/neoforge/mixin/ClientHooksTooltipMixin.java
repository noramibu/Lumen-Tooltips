package me.noramibu.lumentooltips.neoforge.mixin;

import java.util.stream.Stream;
import me.noramibu.lumentooltips.tooltip.layout.LumenTooltipLayout;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientHooks.class, remap = false)
public abstract class ClientHooksTooltipMixin {
    @ModifyVariable(method = "gatherTooltipComponentsFromElements", at = @At("LOAD"), name = "needsWrap")
    private static boolean lumenTooltips$respectSplitLines(boolean needsWrap, ItemStack stack) {
        return needsWrap && LumenTooltipLayout.shouldWrap(stack);
    }

    @Inject(method = "splitLine", at = @At("HEAD"), cancellable = true)
    private static void lumenTooltips$preserveGraphicLine(
            FormattedText text,
            Font font,
            int maxWidth,
            CallbackInfoReturnable<Stream<ClientTooltipComponent>> callbackInfo) {
        if (text instanceof ClientTooltipComponent component) {
            callbackInfo.setReturnValue(Stream.of(component));
        }
    }
}
