package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Minecraft 26.x: zeichnet Rahmen ueber World26. */
public final class OutlineCompat {
    private OutlineCompat() {
    }

    public static void draw(WorldRenderContext ctx, WorldRenderContext.BlockOutlineContext o, float[] c) {
        // Der Block-Rahmen wird in World26 direkt gezeichnet.
    }

    public static void drawShape(WorldRenderContext ctx, VoxelShape shape, double x, double y, double z,
                                 float r, float g, float b, float a) {
        try {
            World26.draw(ctx.matrixStack(), ctx.consumers(), shape, x, y, z, r, g, b, a);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
