package dev.deadsky.client.mixin;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.impl.LayoutModule;
import dev.deadsky.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bossbar verschieben, skalieren oder ausblenden. */
@Mixin(BossHealthOverlay.class)
public class BossBarMixin {
    private boolean deadsky$pushed;

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$bbHead(GuiGraphicsExtractor ctx, CallbackInfo ci) {
        deadsky$pushed = false;
        LayoutModule m = ModuleManager.layout("Bossbar");
        if (m == null || !m.isEnabled()) {
            return;
        }
        if (m.hidden()) {
            ci.cancel();
            return;
        }
        m.begin(new Gfx(ctx));
        deadsky$pushed = true;
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"), require = 0)
    private void deadsky$bbTail(GuiGraphicsExtractor ctx, CallbackInfo ci) {
        if (deadsky$pushed) {
            deadsky$pushed = false;
            LayoutModule m = ModuleManager.layout("Bossbar");
            if (m != null) {
                m.end(new Gfx(ctx));
            }
        }
    }
}
