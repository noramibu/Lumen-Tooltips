package me.noramibu.lumentooltips.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import me.noramibu.lumentooltips.config.LumenConfig;
import me.noramibu.lumentooltips.config.LumenConfigManager;
import me.noramibu.lumentooltips.tooltip.LumenSlotTooltip;
import me.noramibu.lumentooltips.tooltip.LumenTextGuard;
import me.noramibu.lumentooltips.tooltip.layout.LumenTooltipLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Tooltip.class)
public abstract class TooltipMixin {
    @Shadow
    @Final
    private static int MAX_WIDTH;

    @Shadow
    @Final
    private @Nullable Component title;

    @Shadow
    @Final
    private List<Component> messages;

    @Shadow
    @Final
    private boolean extraSpaceAfterTitle;

    @Shadow
    @Final
    private boolean splitLines;

    @Shadow
    private @Nullable List<FormattedCharSequence> cachedTooltip;

    @Shadow
    private int cachedTitleLineCount;

    @Shadow
    private @Nullable Language splitWithLanguage;

    @Unique
    private @Nullable LumenConfig lumenTooltips$cachedConfig;

    @Unique
    private int lumenTooltips$cachedWidth;

    @ModifyVariable(
            method = "createForItem(Ljava/util/List;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/client/gui/components/Tooltip;",
            at = @At("HEAD"),
            argsOnly = true)
    private static List<Component> lumenTooltips$appendSlotHints(
            List<Component> lines, @Local(argsOnly = true) ItemStack stack) {
        return LumenSlotTooltip.appendHints(lines, stack);
    }

    @Inject(method = "toCharSequence", at = @At("HEAD"), cancellable = true)
    private void lumenTooltips$wrapItemTooltip(
            Minecraft minecraft, CallbackInfoReturnable<List<FormattedCharSequence>> callbackInfo) {
        if (!this.extraSpaceAfterTitle) {
            return;
        }

        LumenConfig config = LumenConfigManager.current();
        int width = LumenTooltipLayout.maxTextWidth(minecraft.getWindow().getGuiScaledWidth(), MAX_WIDTH);
        Language language = Language.getInstance();
        if (this.cachedTooltip == null
                || language != this.splitWithLanguage
                || config != this.lumenTooltips$cachedConfig
                || width != this.lumenTooltips$cachedWidth) {
            Font font = minecraft.font;
            List<FormattedCharSequence> lines = new ArrayList<>();
            if (this.title != null) {
                Component title = LumenTextGuard.protectTooltip(List.of(this.title)).getFirst();
                if (this.splitLines && !(title instanceof ClientTooltipComponent)) {
                    lines.addAll(font.split(title, width));
                } else {
                    lines.add(title.getVisualOrderText());
                }
            }
            this.cachedTitleLineCount = lines.size();
            List<Component> messages = LumenTextGuard.protectTooltip(this.messages);
            if (this.splitLines) {
                lumenTooltips$appendWrappedMessages(lines, messages, font, width);
            } else {
                for (Component message : messages) {
                    lines.add(message.getVisualOrderText());
                }
            }
            this.cachedTooltip = lines;
            this.splitWithLanguage = language;
            this.lumenTooltips$cachedConfig = config;
            this.lumenTooltips$cachedWidth = width;
        }
        callbackInfo.setReturnValue(this.cachedTooltip);
    }

    @Unique
    private static void lumenTooltips$appendWrappedMessages(
            List<FormattedCharSequence> lines, List<Component> messages, Font font, int width) {
        int start = 0;
        for (int index = 0; index < messages.size(); index++) {
            Component message = messages.get(index);
            if (message instanceof ClientTooltipComponent) {
                if (index > start) {
                    lines.addAll(font.split(CommonComponents.joinLines(messages.subList(start, index)), width));
                }
                lines.add(message.getVisualOrderText());
                start = index + 1;
            }
        }
        if (start < messages.size()) {
            lines.addAll(font.split(CommonComponents.joinLines(messages.subList(start, messages.size())), width));
        }
    }
}
