package me.noramibu.lumentooltips.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.noramibu.lumentooltips.tooltip.LumenBundleGuard;
import net.minecraft.client.renderer.item.BundleSelectedItemSpecialRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BundleSelectedItemSpecialRenderer.class)
public abstract class BundleSelectedItemSpecialRendererMixin {
    // Draw a selected invalid item on the bundle icon instead of nothing (MC-306072).
    @WrapOperation(
            method = "update",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/item/ItemStackTemplate;create()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack lumenTooltips$showInvalidSelectedItem(ItemStackTemplate template, Operation<ItemStack> original) {
        return LumenBundleGuard.isInvalid(template) ? LumenBundleGuard.copy(template) : original.call(template);
    }
}
