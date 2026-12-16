package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.LayoutModule;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rote Zahlen der Scoreboard-Seitenleiste ausblenden (nur waehrend die Seitenleiste gezeichnet wird). */
@Mixin(PlayerScoreEntry.class)
public class ScoreboardNumbersMixin {
    @Inject(method = "formatValue(Lnet/minecraft/network/chat/numbers/NumberFormat;)Lnet/minecraft/network/chat/MutableComponent;", at = @At("RETURN"), cancellable = true, require = 0)
    private void deadsky$noNumbers(NumberFormat f, CallbackInfoReturnable<MutableComponent> cir) {
        if (LayoutModule.numbersOff()) {
            cir.setReturnValue(Component.empty());
        }
    }
}
