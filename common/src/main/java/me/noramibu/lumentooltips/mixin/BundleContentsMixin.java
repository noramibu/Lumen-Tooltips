package me.noramibu.lumentooltips.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.noramibu.lumentooltips.tooltip.LumenBundleGuard;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BundleContents.class)
public abstract class BundleContentsMixin {
    // MC-306072: an invalid item becomes an empty stack here and toImmutable() then throws "Stack must be non-empty".
    @WrapOperation(
            method = "asMutable",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/item/ItemStackTemplate;create()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack lumenTooltips$keepInvalidBundleItem(ItemStackTemplate template, Operation<ItemStack> original) {
        return LumenBundleGuard.isInvalid(template) ? LumenBundleGuard.copy(template) : original.call(template);
    }
}
