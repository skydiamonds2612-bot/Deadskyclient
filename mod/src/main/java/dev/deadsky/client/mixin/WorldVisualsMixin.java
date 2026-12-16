package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.ClientWorldModule;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Regen und Gewitter nur auf dem eigenen Bildschirm ausblenden. */
@Mixin(World.class)
public class WorldVisualsMixin {
    @Inject(method = "getRainGradient(F)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void deadsky$rain(float delta, CallbackInfoReturnable<Float> cir) {
        if (ClientWorldModule.hideRain(this)) {
            cir.setReturnValue(0.0f);
        }
    }

    @Inject(method = "getThunderGradient(F)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void deadsky$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (ClientWorldModule.hideRain(this)) {
            cir.setReturnValue(0.0f);
        }
    }
}
