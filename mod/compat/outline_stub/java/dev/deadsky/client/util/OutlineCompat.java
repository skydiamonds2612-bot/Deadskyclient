package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.lang.reflect.Field;

/**
 * Minecraft 1.21.11: zeichnet Rahmen ueber die neue Render-API.
 * Wichtig: Im echten Spiel heissen die Klassen und Methoden anders als beim Bauen (Intermediary),
 * deshalb nur direkte Aufrufe, keine Reflection ueber Namen.
 */
public final class OutlineCompat {
    private OutlineCompat() {
    }

    private static boolean drawn;
    private static boolean reported;

    private static void report(String msg) {
        try {
            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
            if (mc.inGameHud != null) {
                mc.inGameHud.getChatHud().addMessage(net.minecraft.text.Text.literal("\u00a7b[DeadSky 3D] \u00a7f" + msg));
            }
        } catch (Throwable ignored) {
            // Diagnose
        }
    }

    public static void flush(Object consumers) {
        if (consumers instanceof VertexConsumerProvider.Immediate im) {
            im.draw(RenderLayers.lines());
        }
        if (drawn && !reported) {
            reported = true;
            report("Formen gezeichnet (" + (consumers == null ? "?" : consumers.getClass().getSimpleName()) + ")");
        }
    }

    public static void draw(WorldRenderContext ctx, WorldRenderContext.BlockOutlineContext o, float[] c) {
        try {
            Object state = o.raw();
            BlockPos pos = null;
            VoxelShape shape = null;
            for (Field f : state.getClass().getDeclaredFields()) {
                f.setAccessible(true);
                if (pos == null && BlockPos.class.isAssignableFrom(f.getType())) {
                    pos = (BlockPos) f.get(state);
                } else if (shape == null && f.getType() == VoxelShape.class) {
                    shape = (VoxelShape) f.get(state);
                }
            }
            if (pos == null || shape == null) {
                return;
            }
            Vec3d cam = ctx.camera().getPos();
            drawShape(ctx, shape, pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z, c[0], c[1], c[2], 1.0f);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void drawShape(WorldRenderContext ctx, VoxelShape shape, double x, double y, double z,
                                 float r, float g, float b, float a) {
        VertexConsumerProvider vcp = (VertexConsumerProvider) ctx.consumers();
        VertexConsumer vc = vcp.getBuffer(RenderLayers.lines());
        int argb = (Math.round(a * 255f) << 24) | (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
        drawn = true;
        VertexRendering.drawOutline((MatrixStack) ctx.matrixStack(), vc, shape, x, y, z, argb, 2.0f);
    }
}
