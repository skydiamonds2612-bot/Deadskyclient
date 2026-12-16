package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.ClientWorldModule;
import net.minecraft.world.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Tageszeit nur fuer die Darstellung (Render-Thread) aendern, nie fuer den Server. */
@Mixin(DimensionType.class)
public class DimensionTimeMixin {
    @ModifyVariable(method = "getSkyAngle(J)F", at = @At("HEAD"), argsOnly = true, require = 0)
    private long deadsky$time(long time) {
        return ClientWorldModule.timeOverride(time);
    }
}
