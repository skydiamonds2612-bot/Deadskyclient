package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.RainbowNamesModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(AvatarRenderer.class)
public class PlayerEntityRendererMixin {
    @ModifyVariable(method = "renderLabelIfPresent(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private Component deadsky$rainbowName(Component original) {
        return RainbowNamesModule.active ? Rainbow.text(original.getString()) : original;
    }
}
