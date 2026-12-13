package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hilfsfunktionen zum Zeichnen von Rahmen-Kaesten in Weltkoordinaten. */
public final class WorldDraw {
    private WorldDraw() {
    }

    /** Zeichnet den Rahmen eines Quaders von (x1,y1,z1) bis (x2,y2,z2) in Weltkoordinaten. */
    public static void box(WorldRenderContext ctx, double x1, double y1, double z1,
                           double x2, double y2, double z2, float[] rgb) {
        if (ctx.consumers() == null || ctx.matrixStack() == null) {
            return;
        }
        Vec3 cam = ctx.camera().getPos();
        VoxelShape shape = Shapes.box(0, 0, 0, x2 - x1, y2 - y1, z2 - z1);
        OutlineCompat.drawShape(ctx, shape, x1 - cam.x, y1 - cam.y, z1 - cam.z, rgb[0], rgb[1], rgb[2], 1.0f);
    }

    public static float[] rgb(float r, float g, float b) {
        return new float[]{r, g, b};
    }
}
