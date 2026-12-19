package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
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

    private static Object lines;

    private static Object linesLayer() throws Exception {
        if (lines == null) {
            Class<?> layerType = Class.forName("net.minecraft.client.render.RenderLayer");
            StringBuilder seen = new StringBuilder();
            for (String cn : new String[]{"net.minecraft.client.render.RenderLayers", "net.minecraft.client.render.RenderLayer"}) {
                Class<?> c;
                try {
                    c = Class.forName(cn);
                } catch (ClassNotFoundException e) {
                    seen.append(cn).append(":fehlt ");
                    continue;
                }
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    String n = f.getName().toLowerCase();
                    if (Modifier.isStatic(f.getModifiers()) && layerType.isAssignableFrom(f.getType())
                            && n.contains("line") && !n.contains("outline") && !n.contains("translucent")) {
                        f.setAccessible(true);
                        lines = f.get(null);
                        return lines;
                    }
                }
                for (Method m : c.getDeclaredMethods()) {
                    String n = m.getName().toLowerCase();
                    if (Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0 && layerType.isAssignableFrom(m.getReturnType())) {
                        if (n.contains("line") && !n.contains("outline") && !n.contains("translucent")) {
                            m.setAccessible(true);
                            lines = m.invoke(null);
                            return lines;
                        }
                        seen.append(m.getName()).append(' ');
                    }
                }
            }
            throw new IllegalStateException("Linien-Layer nicht gefunden; Kandidaten: " + seen);
        }
        return lines;
    }

    private static Method named(Object o, String name, int params) {
        for (Method m : o.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == params) {
                return m;
            }
        }
        return null;
    }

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

    public static void flush(Object consumers) throws Exception {
        if (consumers == null) {
            return;
        }
        Method m = null;
        for (Method c : consumers.getClass().getMethods()) {
            if (c.getName().equals("draw") && c.getParameterCount() == 1
                    && c.getParameterTypes()[0].isInstance(linesLayer())) {
                m = c;
                break;
            }
        }
        if (m != null) {
            m.invoke(consumers, linesLayer());
        }
        if (drawn && !reported) {
            reported = true;
            report("Formen gezeichnet, flush=" + (m != null ? "ja" : "NEIN (" + consumers.getClass().getName() + ")"));
        }
    }

    private static boolean drawn;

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
            VertexConsumer vc = (VertexConsumer) named(vcp, "getBuffer", 1).invoke(vcp, linesLayer());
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
            drawn = true;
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
