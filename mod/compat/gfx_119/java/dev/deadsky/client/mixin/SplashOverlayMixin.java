package dev.deadsky.client.mixin;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.gfx.LoadingScreen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Eigener DeadSky-Ladebildschirm mit Balken (ueber dem normalen Mojang-Ladebildschirm). */
@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void deadsky$render(MatrixStack matrices, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        LoadingScreen.draw(new Gfx(matrices));
    }
}
