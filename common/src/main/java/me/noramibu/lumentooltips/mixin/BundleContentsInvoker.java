package me.noramibu.lumentooltips.mixin;

import java.util.List;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BundleContents.class)
public interface BundleContentsInvoker {
    @Invoker("<init>")
    static BundleContents create(List<ItemStackTemplate> items, int selectedItem) {
        throw new AssertionError();
    }
}
