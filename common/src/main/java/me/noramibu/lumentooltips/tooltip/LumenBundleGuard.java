package me.noramibu.lumentooltips.tooltip;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;

/**
 * Bundles can hold items that fail {@link ItemStack#validateStrict} (more than their max stack size, damageable
 * and stackable, ...). {@link ItemStackTemplate#create()} turns those into empty stacks, which hides them in the
 * bundle preview and crashes the game once the bundle's selected item changes (MC-306072).
 */
public final class LumenBundleGuard {
    private LumenBundleGuard() {}

    /**
     * Same as {@link ItemStackTemplate#create()}, but keeps invalid items instead of returning an empty stack.
     * Negative counts (only possible from a modified server) become 1, since those would be empty as well.
     */
    public static ItemStack copy(ItemStackTemplate template) {
        return new ItemStack(template.item(), Math.max(1, template.count()), template.components());
    }

    public static boolean isInvalid(ItemStackTemplate template) {
        return template.count() < 1 || ItemStack.validateStrict(copy(template)).isError();
    }

    /** True for a bundle holding an invalid item, or anything that has one inside (bundles in bundles, shulkers). */
    public static boolean holdsInvalidItem(ItemInstance item) {
        BundleContents bundle = item.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            for (ItemStackTemplate inner : bundle.items()) {
                if (isInvalid(inner) || holdsInvalidItem(inner)) {
                    return true;
                }
            }
        }
        ItemContainerContents container = item.get(DataComponents.CONTAINER);
        if (container != null) {
            for (ItemStackTemplate inner : container.nonEmptyItems()) {
                if (holdsInvalidItem(inner)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Adds the warning right after the item's lore, or under its name if it has none. */
    public static void appendWarning(ItemStack stack, List<Component> tooltip) {
        if (tooltip.isEmpty() || !holdsInvalidItem(stack)) {
            return;
        }
        int index = 1;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null && !lore.styledLines().isEmpty()) {
            int lastLore = tooltip.lastIndexOf(lore.styledLines().getLast());
            if (lastLore != -1) {
                index = lastLore + 1;
            }
        }
        tooltip.add(
                index,
                Component.translatable("tooltip.lumen_tooltips.bundle_crash_blocked")
                        .withStyle(ChatFormatting.RED));
    }
}
