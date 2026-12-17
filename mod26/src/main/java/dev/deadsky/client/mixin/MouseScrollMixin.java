package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.ZoomModule;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sanfter Zoom: Mausrad aendert die Zoomstufe, solange die Zoom-Taste gehalten wird. */
@Mixin(MouseHandler.class)
public class MouseScrollMixin {
    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void deadsky$scroll(long window, double x, double y, CallbackInfo ci) {
        if (ZoomModule.onScroll(y)) {
            ci.cancel();
        }
    }
}
