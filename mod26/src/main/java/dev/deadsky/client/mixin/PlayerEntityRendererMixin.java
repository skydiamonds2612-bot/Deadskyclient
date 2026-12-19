package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.RainbowNamesModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Regenbogen-Spielernamen (26.x): der Name steckt im Render-State (nameTag) und wird dort eingefaerbt. */
@Mixin(EntityRenderer.class)
public class PlayerEntityRendererMixin {
    private void deadsky$paint(EntityRenderState state) {
        if (RainbowNamesModule.active && (Object) this instanceof AvatarRenderer<?> && state != null && state.nameTag != null) {
            state.nameTag = Rainbow.text(state.nameTag.getString());
        }
    }

    @Inject(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
            at = @At("RETURN"), require = 0)
    private void deadsky$rainbow5(Entity e, EntityRenderState state, float f, double a, double b, CallbackInfo ci) {
        deadsky$paint(state);
    }

    @Inject(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
            at = @At("RETURN"), require = 0)
    private void deadsky$rainbow3(Entity e, EntityRenderState state, float f, CallbackInfo ci) {
        deadsky$paint(state);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
            at = @At("RETURN"), require = 0)
    private void deadsky$rainbowState(Entity e, EntityRenderState state, float f, CallbackInfo ci) {
        deadsky$paint(state);
    }
}
