package me.noramibu.lumentooltips.neoforge;

import me.noramibu.lumentooltips.LumenTooltips;
import me.noramibu.lumentooltips.client.screen.LumenConfigScreen;
import me.noramibu.lumentooltips.config.LumenConfigManager;
import me.noramibu.lumentooltips.tooltip.LumenItemStatistics;
import me.noramibu.lumentooltips.tooltip.LumenTextGuard;
import me.noramibu.lumentooltips.tooltip.layout.LumenTooltipLayout;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(LumenTooltips.MOD_ID)
public final class NeoForgeLumenTooltips {

    public NeoForgeLumenTooltips(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new LumenConfigScreen(parent));
        LumenTooltips.init(
                FMLPaths.CONFIGDIR.get(),
                new LumenTooltips.Platform(
                        namespace -> ModList.get()
                                .getModContainerById(namespace)
                                .map(mod -> mod.getModInfo().getDisplayName())
                                .orElse(namespace),
                        LumenItemStatistics::fuelTime,
                        LumenItemStatistics::compostChance,
                        NeoForgeLumenTooltips::baseBlastResistance,
                        () -> modVersion(LumenTooltips.MOD_ID),
                        () -> modVersion("minecraft")));
        NeoForge.EVENT_BUS.register(this);
    }

    private static String modVersion(String modId) {
        return ModList.get()
                .getModContainerById(modId)
                .map(mod -> mod.getModInfo().getVersion().toString())
                .orElse("");
    }

    @SuppressWarnings("deprecation")
    private static float baseBlastResistance(Block block) {
        return block.getExplosionResistance();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void prepareTooltip(RenderTooltipEvent.GatherComponents event) {
        var elements = event.getTooltipElements();
        elements.replaceAll(element -> element.mapLeft(
                text -> text instanceof Component component ? LumenTextGuard.protectTooltip(component) : text));
        if (LumenTooltipLayout.shouldWrap(event.getItemStack())) {
            int width = LumenTooltipLayout.maxTextWidth(event.getScreenWidth(), Integer.MAX_VALUE);
            int eventWidth = event.getMaxWidth();
            event.setMaxWidth(eventWidth > 0 ? Math.min(width, eventWidth) : width);
        }

        var food = LumenConfigManager.current().modules.food;
        if (!food.enabled
                || !(food.showHunger || food.showSaturation)
                || event.getItemStack().get(DataComponents.FOOD) == null) {
            return;
        }
        elements.removeIf(element -> element.map(text -> false, component -> component
                .getClass()
                .getName()
                .equals("squeek.appleskin.client.TooltipOverlayHandler$FoodTooltip")));
    }
}
