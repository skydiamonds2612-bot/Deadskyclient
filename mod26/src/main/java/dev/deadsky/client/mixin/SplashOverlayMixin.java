package dev.deadsky.client.mixin;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.gfx.LoadingScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Eigener DeadSky-Ladebildschirm mit Balken (ueber dem normalen Mojang-Ladebildschirm). */
@Mixin(LoadingOverlay.class)
public class SplashOverlayMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void deadsky$render(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        LoadingScreen.draw(new Gfx(ctx));
    }
}
