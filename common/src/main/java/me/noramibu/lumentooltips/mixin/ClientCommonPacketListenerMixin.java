package me.noramibu.lumentooltips.mixin;

import me.noramibu.lumentooltips.command.LumenClientCommand;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerMixin {
    @Shadow
    public abstract SuggestionBox commandSuggestions();

    @Inject(method = "handleCommands", at = @At("TAIL"))
    @SuppressWarnings("unchecked")
    private void lumenTooltips$registerClientCommands(CallbackInfo callbackInfo) {
        var commands = (CommandBoxAccessor<SuggestionContext>) commandSuggestions();
        LumenClientCommand.register(commands.lumenTooltips$getDispatcher());
    }
}
