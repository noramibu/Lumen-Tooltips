package me.noramibu.lumentooltips.tooltip;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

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
}
