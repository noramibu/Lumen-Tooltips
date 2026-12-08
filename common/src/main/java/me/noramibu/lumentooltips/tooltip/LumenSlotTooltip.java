package me.noramibu.lumentooltips.tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import me.noramibu.lumentooltips.client.LumenItemEditor;
import me.noramibu.lumentooltips.config.LumenConfigManager;
import me.noramibu.lumentooltips.config.LumenInputBinding;
import me.noramibu.lumentooltips.mixin.CreativeSlotWrapperAccessor;
import me.noramibu.lumentooltips.tooltip.preview.LumenTooltipPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class LumenSlotTooltip {
    private static final ScopedValue<Slot> CURRENT_SLOT = ScopedValue.newInstance();

    private LumenSlotTooltip() {}

    public static @Nullable Tooltip withSlot(Slot slot, Supplier<@Nullable Tooltip> tooltip) {
        return ScopedValue.where(CURRENT_SLOT, slot).call(tooltip::get);
    }

    public static List<Component> appendHints(List<Component> lines, ItemStack stack) {
        if (!CURRENT_SLOT.isBound()) {
            return lines;
        }
        Slot slot = CURRENT_SLOT.get();
        boolean potionPreview = LumenTooltipPreview.isPotionPreviewActive(stack);
        Minecraft minecraft = Minecraft.getInstance();
        var config = LumenConfigManager.current();
        boolean showHints = config.modules.tooltip.showControlHints
                && LumenItemEditor.isAvailable()
                && minecraft.gui.screen() instanceof AbstractContainerScreen<?> screen
                && screen.getMenu().getCarried().isEmpty();
        if (!potionPreview && !showHints) {
            return lines;
        }
        List<Component> tooltip = new ArrayList<>(lines);
        if (potionPreview) {
            tooltip.removeIf(line -> line.getContents() instanceof TranslatableContents contents
                    && contents.getKey().startsWith("itemGroup."));
        }
        if (showHints) {
            Slot inventorySlot = slot instanceof CreativeSlotWrapperAccessor wrapper
                    ? wrapper.lumenTooltips$getTarget()
                    : slot;
            String editKey = config.controls.itemEditorKey;
            if (config.modules.tooltip.showEditItemHint
                    && minecraft.player != null
                    && inventorySlot.container == minecraft.player.getInventory()
                    && !LumenInputBinding.UNBOUND.equals(editKey)) {
                tooltip.add(LumenTooltipAppender.controlHint(editKey, "tooltip.lumen_tooltips.action.edit_item"));
            }
            String saveKey = config.modules.itemEditor.saveKey;
            if (config.modules.tooltip.showSaveItemHint && !LumenInputBinding.UNBOUND.equals(saveKey)) {
                tooltip.add(LumenTooltipAppender.controlHint(saveKey, "tooltip.lumen_tooltips.action.save_item"));
            }
        }
        return tooltip;
    }
}
