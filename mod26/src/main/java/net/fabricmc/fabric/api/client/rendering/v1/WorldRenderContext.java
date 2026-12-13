package net.fabricmc.fabric.api.client.rendering.v1;

import net.minecraft.world.phys.Vec3;

/** Platzhalter fuer Minecraft 1.21.11: die 3D-Hilfen laufen dort noch nicht (neue Welt-Render-API). */
public interface WorldRenderContext {
    Object consumers();

    Object matrixStack();

    Cam camera();

    interface Cam {
        Vec3 getPos();
    }

    interface BlockOutlineContext {
    }
}
