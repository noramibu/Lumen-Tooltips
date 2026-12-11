package me.noramibu.lumentooltips.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BundleItem.class)
public abstract class BundleItemMixin {
    @Inject(method = "toggleSelectedItem", at = @At("HEAD"), cancellable = true)
    private static void lumenTooltips$toggleSelectedItem(ItemStack stack, int requestedIndex, CallbackInfo callback) {
        var contents = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (contents == null) {
            return;
        }
        int currentIndex = contents.getSelectedItemIndex();
        boolean inBounds = requestedIndex >= 0 && requestedIndex < contents.size();
        int nextIndex = inBounds && requestedIndex != currentIndex ? requestedIndex : -1;
        if (nextIndex != currentIndex) {
            stack.set(DataComponents.BUNDLE_CONTENTS, BundleContentsInvoker.create(contents.items(), nextIndex));
        }
        callback.cancel();
    }
}
