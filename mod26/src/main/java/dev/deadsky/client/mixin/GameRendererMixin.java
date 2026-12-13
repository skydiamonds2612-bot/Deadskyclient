package dev.deadsky.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deadsky.client.module.impl.NoHurtCamModule;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$noHurtCam(PoseStack matrices, float tickDelta, CallbackInfo ci) {
        if (NoHurtCamModule.active) {
            ci.cancel();
        }
    }
}
