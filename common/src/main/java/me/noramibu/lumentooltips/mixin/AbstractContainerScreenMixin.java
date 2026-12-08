package me.noramibu.lumentooltips.mixin;

import me.noramibu.lumentooltips.client.LumenItemEditor;
import me.noramibu.lumentooltips.client.screen.LumenContainerOpener;
import me.noramibu.lumentooltips.config.LumenConfigManager;
import me.noramibu.lumentooltips.config.LumenInputBinding;
import me.noramibu.lumentooltips.tooltip.preview.LumenEnderChestMemory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> extends Screen
        implements MenuAccess<T> {
    protected AbstractContainerScreenMixin(Component title) {
        super(title);
    }

    @Shadow
    public abstract T getMenu();

    @Inject(method = "removed", at = @At("HEAD"))
    private void lumenTooltips$captureEnderChest(CallbackInfo callbackInfo) {
        LumenEnderChestMemory.capture(getMenu(), this.title);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void lumenTooltips$handleHoveredItem(
            KeyEvent event, CallbackInfoReturnable<Boolean> callbackInfo) {
        if (lumenTooltips$handleHoveredItem(LumenContainerOpener.hoveredSlot(this), event)) {
            callbackInfo.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void lumenTooltips$handleClickedItem(
            MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callbackInfo) {
        if (lumenTooltips$handleHoveredItem(LumenContainerOpener.slotAt(this, event.x(), event.y()), event)) {
            callbackInfo.setReturnValue(true);
        }
    }

    @Unique
    private boolean lumenTooltips$handleHoveredItem(Slot slot, InputWithModifiers event) {
        return slot != null
                && !slot.getItem().isEmpty()
                && getMenu().getCarried().isEmpty()
                && (lumenTooltips$saveToItemEditor(slot, event)
                        || lumenTooltips$openItemEditor(slot, event)
                        || LumenContainerOpener.tryOpen(slot.getItem(), event));
    }

    @Unique
    private boolean lumenTooltips$saveToItemEditor(Slot slot, InputWithModifiers event) {
        return !(event instanceof KeyEvent
                && this.getFocused() instanceof EditBox text
                && text.canConsumeInput())
                && LumenItemEditor.trySaveToStorage(slot.getItem(), event);
    }

    @Unique
    private boolean lumenTooltips$openItemEditor(Slot slot, InputWithModifiers event) {
        Minecraft minecraft = Minecraft.getInstance();
        Slot inventorySlot = lumenTooltips$backingSlot(slot);
        if (!LumenItemEditor.isAvailable()
                || minecraft.player == null
                || inventorySlot == null
                || inventorySlot.container != minecraft.player.getInventory()
                || !LumenInputBinding.matches(LumenConfigManager.current().controls.itemEditorKey, event)) {
            return false;
        }
        return LumenItemEditor.openInventorySlot(inventorySlot.getContainerSlot());
    }

    @Unique
    private Slot lumenTooltips$backingSlot(Slot slot) {
        return slot instanceof CreativeSlotWrapperAccessor wrapper
                ? wrapper.lumenTooltips$getTarget()
                : slot;
    }
}
