package me.noramibu.lumentooltips.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.noramibu.lumentooltips.tooltip.LumenBundleGuard;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientBundleTooltip;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientBundleTooltip.class)
public abstract class ClientBundleTooltipMixin {
    // Show invalid bundle items in the vanilla preview instead of an empty slot (MC-306072).
    @WrapOperation(
            method = {"extractSlot", "extractSelectedItemTooltip"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/item/ItemStackTemplate;create()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack lumenTooltips$showInvalidBundleItem(ItemStackTemplate template, Operation<ItemStack> original) {
        return LumenBundleGuard.isInvalid(template) ? LumenBundleGuard.copy(template) : original.call(template);
    }
}
