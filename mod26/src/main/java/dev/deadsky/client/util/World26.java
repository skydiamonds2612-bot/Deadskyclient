package dev.deadsky.client.util;

import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.module.impl.RainbowBlockOutlineModule;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.reflect.Method;

/**
 * 3D-Zeichnen fuer Minecraft 26.x (neue Level-Render-API). Alles Versionsabhaengige laeuft ueber Reflection,
 * damit dieselbe Datei in 26.1 bis 26.4 uebersetzt werden kann.
 */
public final class World26 {
    private World26() {
    }

    private static boolean broken;
    private static Vec3 camCache = Vec3.ZERO;
    private static boolean logged;
    private static Object lines;
    private static Method renderShape;
    private static Method getBuffer;
    private static Method endBatch;

    public static void init() {
        LevelRenderEvents.BEFORE_GIZMOS.register(ctx -> {
            if (broken) {
                return;
            }
            try {
                final Object ps = tryCall(ctx, "poseStack");
                final Object bs = tryCall(ctx, "bufferSource");
                final Vec3 cam = camPos();
                camCache = cam;

                WorldRenderContext adapter = new WorldRenderContext() {
                    @Override
                    public Object consumers() {
                        return bs;
                    }

                    @Override
                    public Object matrixStack() {
                        return ps;
                    }

                    @Override
                    public Cam camera() {
                        return () -> cam;
                    }
                };
                ModuleManager.renderWorld(adapter);
                if (pendingPos != null && pendingShape != null && RainbowBlockOutlineModule.active) {
                    float[] c = Rainbow.floats(0f);
                    draw(ps, bs, pendingShape, pendingPos.getX() - cam.x, pendingPos.getY() - cam.y, pendingPos.getZ() - cam.z,
                            c[0], c[1], c[2], 1.0f);
                }
                pendingPos = null;
                pendingShape = null;
                flush(bs);
            } catch (Throwable t) {
                fail(t);
            }
        });
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, state) -> {
            if (!RainbowBlockOutlineModule.active || broken) {
                return true;
            }
            try {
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
                    return true;
                }
                // Gizmos sind nur waehrend BEFORE_GIZMOS aktiv: Umrandung merken, dort zeichnen
                pendingPos = pos;
                pendingShape = shape;
                return false;
            } catch (Throwable t) {
                fail(t);
                return true;
            }
        });
    }

    private static BlockPos pendingPos;
    private static VoxelShape pendingShape;
    private static boolean told;
    private static boolean gizmoOff;

    private static void say(String msg) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("\u00a7b[DeadSky 3D] \u00a7f" + msg));
            }
        } catch (Throwable ignored) {
            // Diagnose darf nie abstuerzen
        }
    }

    private static void fail(Throwable t) {
        if (!logged) {
            logged = true;
            System.err.println("[DeadSky] 3D-Zeichnen deaktiviert: " + t);
            t.printStackTrace();
            Throwable r = t;
            while (r.getCause() != null) {
                r = r.getCause();
            }
            say("Fehler: " + r);
        }
        broken = true;
    }

    private static Object tryCall(Object o, String name) {
        try {
            return call(o, name);
        } catch (Exception e) {
            return null;
        }
    }

    private static Object call(Object o, String name) throws Exception {
        for (Method m : o.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 0) {
                m.setAccessible(true);
                return m.invoke(o);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Method find(Class<?> c, String name, int params) {
        for (Method m : c.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == params) {
                return m;
            }
        }
        return null;
    }

    private static Object linesType() throws Exception {
        if (lines == null) {
            Class<?> c = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes");
            lines = c.getMethod("lines").invoke(null);
        }
        return lines;
    }

    private static void flush(Object bs) throws Exception {
        if (bs == null || !gizmoOff) {
            return;
        }
        if (endBatch == null) {
            endBatch = find(bs.getClass(), "endBatch", 1);
        }
        if (endBatch != null) {
            endBatch.invoke(bs, linesType());
        }
    }

    /** Zeichnet den Rahmen einer Form; Position relativ zur Kamera. */
    public static void draw(Object poseStack, Object bufferSource, VoxelShape shape, double x, double y, double z,
                            float r, float g, float b, float a) throws Exception {
        if (!gizmoOff) {
            try {
                net.minecraft.world.phys.AABB bb = shape.bounds().move(x + camCache.x, y + camCache.y, z + camCache.z);
                int col = (Math.round(a * 255f) << 24) | (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
                net.minecraft.gizmos.Gizmos.cuboid(bb, net.minecraft.gizmos.GizmoStyle.stroke(col, 2.0f));
                return;
            } catch (Throwable t) {
                gizmoOff = true;
                say("Gizmos nicht nutzbar: " + t);
            }
        }
        if (renderShape == null) {
            Class<?> sr = Class.forName("net.minecraft.client.renderer.ShapeRenderer");
            for (Method m : sr.getMethods()) {
                if (m.getName().equals("renderShape")) {
                    renderShape = m;
                }
            }
            getBuffer = find(bufferSource.getClass(), "getBuffer", 1);
        }
        Object vc = getBuffer.invoke(bufferSource, linesType());
        int argb = (Math.round(a * 255f) << 24) | (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
        if (renderShape.getParameterCount() == 8) {
            renderShape.invoke(null, poseStack, vc, shape, x, y, z, argb, 2.0f);
        } else {
            renderShape.invoke(null, poseStack, vc, shape, x, y, z, argb);
        }
    }

    private static Method circleM, styleM;
    private static Object planeFlat;
    private static boolean circleInit, circleOff;

    /** Flache, gefuellte Kreisscheibe auf dem Boden (nur 26.x mit Gizmos). Liefert false, wenn nicht moeglich. */
    public static boolean disc(double x, double y, double z, float radius, int strokeArgb, int fillArgb) {
        if (circleOff || gizmoOff) {
            return false;
        }
        try {
            if (!circleInit) {
                circleInit = true;
                Class<?> gz = Class.forName("net.minecraft.gizmos.Gizmos");
                Class<?> st = Class.forName("net.minecraft.gizmos.GizmoStyle");
                styleM = st.getMethod("strokeAndFill", int.class, float.class, int.class);
                try {
                    Class<?> pl = Class.forName("net.minecraft.gizmos.CircleGizmo$Plane");
                    for (Object k : pl.getEnumConstants()) {
                        String n = k.toString().toUpperCase();
                        if (n.contains("XZ") || n.contains("HORIZ") || n.contains("FLAT") || n.contains("GROUND")) {
                            planeFlat = k;
                            break;
                        }
                    }
                    if (planeFlat != null) {
                        circleM = gz.getMethod("circle", Vec3.class, float.class, pl, st);
                    }
                } catch (Throwable ignored) {
                    planeFlat = null;
                }
                if (circleM == null) {
                    circleM = gz.getMethod("circle", Vec3.class, float.class, st);
                }
            }
            Object style = styleM.invoke(null, strokeArgb, 2.0f, fillArgb);
            Vec3 c = new Vec3(x, y, z);
            if (planeFlat != null && circleM.getParameterCount() == 4) {
                circleM.invoke(null, c, radius, planeFlat, style);
            } else {
                circleM.invoke(null, c, radius, style);
            }
            return true;
        } catch (Throwable t) {
            circleOff = true;
            return false;
        }
    }

    public static Vec3 camPos() throws Exception {
        Object gr = Minecraft.getInstance().gameRenderer;
        Object cam = null;
        for (Method m : gr.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == net.minecraft.client.Camera.class) {
                cam = m.invoke(gr);
                break;
            }
        }
        if (cam == null) {
            throw new IllegalStateException("Kamera nicht gefunden");
        }
        for (Method m : cam.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == Vec3.class
                    && m.getName().toLowerCase().contains("pos")) {
                return (Vec3) m.invoke(cam);
            }
        }
        throw new IllegalStateException("Kamera-Position nicht gefunden");
    }
}
