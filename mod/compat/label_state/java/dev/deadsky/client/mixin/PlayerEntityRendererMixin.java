package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.RainbowNamesModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Regenbogen-Namen ab 1.21.2: der Name steckt im Render-State (displayName). Wir haengen uns an die
 * Basisklasse (stabile Signatur) und faerben dort ein, wenn der Renderer ein Spieler-Renderer ist.
 */
@Mixin(EntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;F)V",
            at = @At("RETURN"), require = 0)
    private void deadsky$rainbowName(Entity entity, EntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (RainbowNamesModule.active && (Object) this instanceof PlayerEntityRenderer && state.displayName != null) {
            state.displayName = Rainbow.text(state.displayName.getString());
        }
    }
}
