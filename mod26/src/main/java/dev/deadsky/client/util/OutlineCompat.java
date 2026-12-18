package dev.deadsky.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Minecraft 26.x: zeichnet Rahmen ueber die Level-Render-API (siehe World26). */
public final class OutlineCompat {
    private OutlineCompat() {
    }

    public static void draw(WorldRenderContext ctx, WorldRenderContext.BlockOutlineContext o, float[] c) {
        // Der Block-Rahmen wird in World26 direkt gezeichnet.
    }

    public static void drawShape(WorldRenderContext ctx, VoxelShape shape, double x, double y, double z,
                                 float r, float g, float b, float a) {
        try {
            MultiBufferSource.BufferSource bs = (MultiBufferSource.BufferSource) ctx.consumers();
            VertexConsumer vc = bs.getBuffer(World26.linesType());
            int argb = (Math.round(a * 255f) << 24) | (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
            ShapeRenderer.renderShape((PoseStack) ctx.matrixStack(), vc, shape, x, y, z, argb, 2.0f);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
