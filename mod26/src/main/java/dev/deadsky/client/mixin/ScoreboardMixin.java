package dev.deadsky.client.mixin;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.module.impl.LayoutModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scoreboard in 26.1 und 26.2 (Klasse "Gui"). In 26.3/26.4 heisst die Klasse "Hud", siehe ScoreboardHudMixin. */
@Mixin(targets = "net.minecraft.client.gui.Gui")
public class ScoreboardMixin {
    private boolean deadsky$pushed;

    @Inject(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$sbHead(GuiGraphicsExtractor ctx, Objective objective, CallbackInfo ci) {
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

    @Inject(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V", at = @At("RETURN"), require = 0)
    private void deadsky$sbTail(GuiGraphicsExtractor ctx, Objective objective, CallbackInfo ci) {
        if (deadsky$pushed) {
            deadsky$pushed = false;
            LayoutModule m = ModuleManager.layout("Scoreboard");
            if (m != null) {
                m.end(new Gfx(ctx));
            }
        }
    }
}
