package dev.deadsky.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deadsky.client.module.impl.FireOverlayModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low Fire in 26.x. 26.1/26.2 heisst die Methode renderFire, 26.3/26.4 submitFire. */
@Mixin(targets = "net.minecraft.client.renderer.ScreenEffectRenderer")
public class ScreenFireMixin {
    @Inject(method = "renderFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void deadsky$fireAHead(PoseStack m, @org.spongepowered.asm.mixin.injection.Coerce Object b, TextureAtlasSprite s, CallbackInfo ci) {
        if (FireOverlayModule.head(m)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V", at = @At("RETURN"), require = 0)
    private static void deadsky$fireATail(PoseStack m, @org.spongepowered.asm.mixin.injection.Coerce Object b, TextureAtlasSprite s, CallbackInfo ci) {
        FireOverlayModule.tail(m);
    }

    @Inject(method = "submitFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void deadsky$fireBHead(PoseStack m, SubmitNodeCollector c, TextureAtlasSprite s, CallbackInfo ci) {
        if (FireOverlayModule.head(m)) {
            ci.cancel();
        }
    }

    @Inject(method = "submitFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V", at = @At("RETURN"), require = 0)
    private static void deadsky$fireBTail(PoseStack m, SubmitNodeCollector c, TextureAtlasSprite s, CallbackInfo ci) {
        FireOverlayModule.tail(m);
    }
}
