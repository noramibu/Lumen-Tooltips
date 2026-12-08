package me.noramibu.lumentooltips.client.screen;

import me.noramibu.lumentooltips.config.LumenConfig;
import me.noramibu.lumentooltips.config.LumenConfigManager;
import me.noramibu.lumentooltips.config.LumenInputBinding;
import me.noramibu.lumentooltips.tooltip.preview.LumenContainerContents;
import me.noramibu.lumentooltips.tooltip.preview.LumenEnderChestMemory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

public final class LumenContainerOpener {
    private LumenContainerOpener() {}

    public static boolean tryOpen(ItemStack stack, InputWithModifiers event) {
        LumenConfig.PreviewConfig previewConfig = LumenConfigManager.current().modules.preview;
        return previewConfig.enabled
                && LumenInputBinding.matches(previewConfig.openKey, event)
                && (previewConfig.openContainers && open(stack) || previewConfig.openBooks && openBook(stack));
    }

    public static @Nullable Slot hoveredSlot(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        return slotAt(
                screen,
                minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()),
                minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()));
    }

    public static @Nullable Slot slotAt(Screen screen, double x, double y) {
        for (var child : screen.children()) {
            if (child instanceof SlotGroup group) {
                for (SlotWidget widget : group.children()) {
                    if (widget.isActive()
                            && x >= widget.getX()
                            && x < widget.getRight()
                            && y >= widget.getY()
                            && y < widget.getBottom()) {
                        return widget.slot();
                    }
                }
            }
        }
        return null;
    }

    public static boolean isBook(ItemStack stack) {
        return stack.get(DataComponents.WRITTEN_BOOK_CONTENT) != null
                || stack.get(DataComponents.WRITABLE_BOOK_CONTENT) != null;
    }

    public static boolean isContainer(ItemStack stack) {
        return LumenContainerContents.isOpenable(stack)
                || previewConfig().enderChest && stack.is(Items.ENDER_CHEST) && LumenEnderChestMemory.isKnown();
    }

    private static boolean open(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LumenConfig.PreviewConfig config = previewConfig();
        Screen parent = minecraft.gui.screen();
        if (parent instanceof LumenContainerScreen && !config.nestedNavigation) {
            return false;
        }
        Inventory playerInventory = minecraft.player == null ? null : minecraft.player.getInventory();
        var items = config.enderChest && stack.is(Items.ENDER_CHEST) && LumenEnderChestMemory.isKnown()
                ? LumenEnderChestMemory.items()
                : LumenContainerContents.openableItems(stack).orElse(null);
        if (playerInventory == null || items == null) {
            return false;
        }
        minecraft.gui.setScreen(new LumenContainerScreen(stack.copy(), items, playerInventory, parent));
        return true;
    }

    private static LumenConfig.PreviewConfig previewConfig() {
        return LumenConfigManager.current().modules.preview;
    }

    private static boolean openBook(ItemStack stack) {
        BookViewScreen.BookAccess book = BookViewScreen.BookAccess.fromItem(stack);
        if (book == null) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Screen parent = minecraft.gui.screen();
        minecraft.gui.setScreen(new BookViewScreen(book) {
            @Override
            public void onClose() {
                minecraft.gui.setScreen(parent);
            }
        });
        return true;
    }
}
