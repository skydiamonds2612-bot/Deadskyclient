package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.NoOverlaysModule;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kein-Kuerbis-Overlay: das dunkle Kuerbis-Bild vor dem Gesicht wird nicht gezeichnet. */
@Mixin(InGameHud.class)
public class PumpkinMixin {
    @Inject(method = "renderOverlay(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/util/Identifier;F)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$pumpkin(@Coerce Object ctx, Identifier tex, float opacity, CallbackInfo ci) {
        if (NoOverlaysModule.hidePumpkin(tex.getPath())) {
            ci.cancel();
        }
    }

    @Inject(method = "renderOverlay(Lnet/minecraft/util/Identifier;F)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$pumpkin119(Identifier tex, float opacity, CallbackInfo ci) {
        if (NoOverlaysModule.hidePumpkin(tex.getPath())) {
            ci.cancel();
        }
    }
}
