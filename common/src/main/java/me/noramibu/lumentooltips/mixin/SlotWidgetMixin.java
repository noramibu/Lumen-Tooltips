package me.noramibu.lumentooltips.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.noramibu.lumentooltips.tooltip.LumenSlotTooltip;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
    @WrapOperation(
            method = {"updateTooltip", "updateTooltipNarration"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget$TooltipProvider;forSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/client/gui/components/Tooltip;"))
    private @Nullable Tooltip lumenTooltips$provideSlotTooltip(
            SlotWidget.TooltipProvider provider, Slot slot, Operation<Tooltip> original) {
        return LumenSlotTooltip.withSlot(slot, () -> original.call(provider, slot));
    }
}
