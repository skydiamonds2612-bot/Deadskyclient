package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Minecraft 1.21.11: 3D-Rahmen sind noch nicht umgesetzt (Platzhalter). */
public final class OutlineCompat {
    private OutlineCompat() {
    }

    public static void draw(WorldRenderContext ctx, WorldRenderContext.BlockOutlineContext o, float[] c) {
    }

    public static void drawShape(WorldRenderContext ctx, VoxelShape shape, double x, double y, double z,
                                 float r, float g, float b, float a) {
    }
}
