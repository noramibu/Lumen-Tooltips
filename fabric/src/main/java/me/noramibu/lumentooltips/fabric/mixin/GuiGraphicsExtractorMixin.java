package me.noramibu.lumentooltips.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.noramibu.lumentooltips.tooltip.LumenTextGuard;
import me.noramibu.lumentooltips.tooltip.layout.LumenTooltipLayout;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
    @Shadow
    public abstract int guiWidth();

    @WrapOperation(
            method =
                    "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;createTooltipComponents"
                            + "(Ljava/util/List;Ljava/util/Optional;)Ljava/util/List;"))
    private List<ClientTooltipComponent> lumenTooltips$wrapComponentTooltip(
            List<Component> lines,
            Optional<TooltipComponent> image,
            Operation<List<ClientTooltipComponent>> original,
            @Local(argsOnly = true) Font font) {
        return lumenTooltips$wrapTooltip(lines, image, original, font, true);
    }

    @WrapOperation(
            method = {
                "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
                "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;"
                        + "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;createTooltipComponents"
                            + "(Ljava/util/List;Ljava/util/Optional;)Ljava/util/List;"))
    private List<ClientTooltipComponent> lumenTooltips$wrapDirectItemTooltip(
            List<Component> lines,
            Optional<TooltipComponent> image,
            Operation<List<ClientTooltipComponent>> original,
            @Local(argsOnly = true) Font font,
            @Local(argsOnly = true) ItemStack stack) {
        return lumenTooltips$wrapTooltip(lines, image, original, font, LumenTooltipLayout.shouldWrap(stack));
    }

    @Unique
    private List<ClientTooltipComponent> lumenTooltips$wrapTooltip(
            List<Component> lines,
            Optional<TooltipComponent> image,
            Operation<List<ClientTooltipComponent>> original,
            Font font,
            boolean splitLines) {
        List<Component> safeLines = LumenTextGuard.protectTooltip(lines);
        List<FormattedCharSequence> wrapped =
                splitLines ? LumenTooltipLayout.wrapTextIfNeeded(font, safeLines, guiWidth()) : null;
        if (wrapped == null) {
            return original.call(safeLines, image);
        }
        List<ClientTooltipComponent> components = new ArrayList<>(wrapped.size() + 1);
        for (FormattedCharSequence line : wrapped) {
            components.add(ClientTooltipComponent.create(line));
        }
        image.ifPresent(preview ->
                components.add(components.isEmpty() ? 0 : 1, ClientTooltipComponent.create(preview)));
        return components;
    }
}
