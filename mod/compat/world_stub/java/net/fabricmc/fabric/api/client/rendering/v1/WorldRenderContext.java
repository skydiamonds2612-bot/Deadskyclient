package net.fabricmc.fabric.api.client.rendering.v1;

import net.minecraft.client.render.Camera;

/** Platzhalter fuer Minecraft 1.21.11: die 3D-Hilfen laufen dort noch nicht (neue Welt-Render-API). */
public interface WorldRenderContext {
    Object consumers();

    Object matrixStack();

    Camera camera();

    interface BlockOutlineContext {
    }
}
