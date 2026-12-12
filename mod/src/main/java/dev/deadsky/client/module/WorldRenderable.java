package dev.deadsky.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;

/** Module, die etwas in der 3D-Welt zeichnen (Rahmen, Hilfslinien). */
public interface WorldRenderable {
    void renderWorld(WorldRenderContext ctx, MinecraftClient mc);
}
