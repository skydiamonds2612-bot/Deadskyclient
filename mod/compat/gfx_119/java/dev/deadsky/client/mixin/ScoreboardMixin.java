package dev.deadsky.client.mixin;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.impl.LayoutModule;
import dev.deadsky.client.module.ModuleManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scoreboard verschieben, skalieren oder ausblenden. */
@Mixin(InGameHud.class)
public class ScoreboardMixin {
    private boolean deadsky$pushed;

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$sbHead(MatrixStack ctx, net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
        deadsky$pushed = false;
        LayoutModule m = ModuleManager.layout("Scoreboard");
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

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("RETURN"), require = 0)
    private void deadsky$sbTail(MatrixStack ctx, net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
        if (deadsky$pushed) {
            deadsky$pushed = false;
            LayoutModule m = ModuleManager.layout("Scoreboard");
            if (m != null) {
                m.end(new Gfx(ctx));
            }
        }
    }
}
