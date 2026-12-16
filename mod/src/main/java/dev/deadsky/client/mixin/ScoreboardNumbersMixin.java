package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.LayoutModule;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rote Zahlen der Scoreboard-Seitenleiste ausblenden (ab 1.20.4; frueher gibt es die Klasse nicht, dann passiert nichts). */
@Mixin(targets = "net.minecraft.scoreboard.ScoreboardEntry")
public class ScoreboardNumbersMixin {
    @Inject(method = "formatted", at = @At("RETURN"), cancellable = true, require = 0)
    private void deadsky$noNumbers(@org.spongepowered.asm.mixin.injection.Coerce Object f, CallbackInfoReturnable<MutableText> cir) {
        if (LayoutModule.numbersOff()) {
            cir.setReturnValue(Text.empty());
        }
    }
}
