package net.fabricmc.fabric.api.client.rendering.v1;

import net.minecraft.util.math.Vec3d;

/** Minecraft 1.21.11: Huelle um die neue Welt-Render-API (siehe WorldRenderEvents). */
public interface WorldRenderContext {
    Object consumers();

    Object matrixStack();

    Cam camera();

    interface Cam {
        Vec3d getPos();
    }

    interface BlockOutlineContext {
        Object raw();
    }
}
