package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.RainbowNamesModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Regenbogen-Spielernamen: der Namensschild-Text von Spielern wird eingefaerbt. */
@Mixin(EntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 0)
    private void deadsky$rainbowName(Object entity, CallbackInfoReturnable<Component> cir) {
        if (RainbowNamesModule.active && (Object) this instanceof AvatarRenderer<?> && cir.getReturnValue() != null) {
            cir.setReturnValue(Rainbow.text(cir.getReturnValue().getString()));
        }
    }
}
