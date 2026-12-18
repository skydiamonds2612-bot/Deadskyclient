package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Minecraft 1.21.11: zeichnet Rahmen ueber die neue Render-API (mit Reflection gegen Namensabweichungen). */
public final class OutlineCompat {
    private OutlineCompat() {
    }

    private static Method outlineMethod;

    public static void flush(Object consumers) {
        if (consumers instanceof VertexConsumerProvider.Immediate im) {
            im.draw(RenderLayer.getLines());
        }
    }

    public static void draw(WorldRenderContext ctx, WorldRenderContext.BlockOutlineContext o, float[] c) {
        try {
            Object state = o.raw();
            BlockPos pos = null;
            VoxelShape shape = null;
            for (Method m : state.getClass().getMethods()) {
                if (m.getParameterCount() != 0) {
                    continue;
                }
                if (pos == null && BlockPos.class.isAssignableFrom(m.getReturnType())) {
                    pos = (BlockPos) m.invoke(state);
                } else if (shape == null && m.getReturnType() == VoxelShape.class && m.getName().toLowerCase().contains("shape")) {
                    shape = (VoxelShape) m.invoke(state);
                }
            }
            if (pos == null || shape == null) {
                return;
            }
            Vec3d cam = ctx.camera().getPos();
            drawShape(ctx, shape, pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z, c[0], c[1], c[2], 1.0f);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static void drawShape(WorldRenderContext ctx, VoxelShape shape, double x, double y, double z,
                                 float r, float g, float b, float a) {
        try {
            VertexConsumerProvider vcp = (VertexConsumerProvider) ctx.consumers();
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getLines());
            int argb = (Math.round(a * 255f) << 24) | (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
            if (outlineMethod == null) {
                Class<?> vr = Class.forName("net.minecraft.client.render.VertexRendering");
                for (Method m : vr.getMethods()) {
                    if (Modifier.isStatic(m.getModifiers()) && m.getName().equals("drawOutline")
                            && (outlineMethod == null || m.getParameterCount() > outlineMethod.getParameterCount())) {
                        outlineMethod = m;
                    }
                }
            }
            if (outlineMethod.getParameterCount() == 8) {
                outlineMethod.invoke(null, (MatrixStack) ctx.matrixStack(), vc, shape, x, y, z, argb, 2.0f);
            } else {
                outlineMethod.invoke(null, (MatrixStack) ctx.matrixStack(), vc, shape, x, y, z, argb);
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
