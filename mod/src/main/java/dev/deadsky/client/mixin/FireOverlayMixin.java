package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.FireOverlayModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low Fire. Je nach Minecraft-Version heisst die Methode anders, deshalb drei Varianten mit exakter Signatur. */
@Mixin(InGameOverlayRenderer.class)
public class FireOverlayMixin {
    // 1.19.2 bis 1.21.1
    @Inject(method = "renderFireOverlay(Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/client/util/math/MatrixStack;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void deadsky$fireAHead(MinecraftClient mc, MatrixStack m, CallbackInfo ci) {
        if (FireOverlayModule.head(m)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFireOverlay(Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/client/util/math/MatrixStack;)V", at = @At("RETURN"), require = 0)
    private static void deadsky$fireATail(MinecraftClient mc, MatrixStack m, CallbackInfo ci) {
        FireOverlayModule.tail(m);
    }

    // 1.21.2 bis 1.21.x
    @Inject(method = "renderFireOverlay(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void deadsky$fireBHead(MatrixStack m, VertexConsumerProvider vcp, CallbackInfo ci) {
        if (FireOverlayModule.head(m)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFireOverlay(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V", at = @At("RETURN"), require = 0)
    private static void deadsky$fireBTail(MatrixStack m, VertexConsumerProvider vcp, CallbackInfo ci) {
        FireOverlayModule.tail(m);
    }

    // 1.21.11
    @Inject(method = "renderFireOverlay(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/texture/Sprite;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void deadsky$fireCHead(MatrixStack m, VertexConsumerProvider vcp, Sprite s, CallbackInfo ci) {
        if (FireOverlayModule.head(m)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFireOverlay(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/texture/Sprite;)V", at = @At("RETURN"), require = 0)
    private static void deadsky$fireCTail(MatrixStack m, VertexConsumerProvider vcp, Sprite s, CallbackInfo ci) {
        FireOverlayModule.tail(m);
    }
}
