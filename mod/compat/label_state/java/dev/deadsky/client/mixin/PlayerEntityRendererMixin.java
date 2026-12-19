package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.RainbowNamesModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Regenbogen-Namen ab 1.21.2: der Name steckt im Render-State (displayName). Wir faerben ihn dort ein,
 * das gilt fuer alle Spieler und unabhaengig von der (je Version anderen) Label-Methode.
 */
@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("RETURN"), require = 0)
    private void deadsky$rainbowName(AbstractClientPlayerEntity player, PlayerEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (RainbowNamesModule.active && state.displayName != null) {
            state.displayName = Rainbow.text(state.displayName.getString());
        }
    }
}
