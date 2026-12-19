package net.fabricmc.fabric.api.client.rendering.v1;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

import java.lang.reflect.Method;

/**
 * Minecraft 1.21.11: Bruecke von unserer alten Schnittstelle auf die neue Fabric-Welt-Render-API
 * (net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents).
 */
public final class WorldRenderEvents {
    private WorldRenderEvents() {
    }

    public interface AfterEntities {
        void afterEntities(WorldRenderContext context);
    }

    public interface BlockOutline {
        boolean onBlockOutline(WorldRenderContext context, WorldRenderContext.BlockOutlineContext outline);
    }

    private static boolean broken;

    private static void say(String msg) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.inGameHud != null) {
                mc.inGameHud.getChatHud().addMessage(net.minecraft.text.Text.literal("\u00a7b[DeadSky 3D] \u00a7f" + msg));
            }
        } catch (Throwable ignored) {
            // Diagnose darf nie abstuerzen
        }
    }

    private static boolean told;

    private static void fail(Throwable t) {
        if (!broken) {
            broken = true;
            System.err.println("[DeadSky] 3D-Zeichnen deaktiviert: " + t);
            t.printStackTrace();
            Throwable r = t;
            while (r.getCause() != null) {
                r = r.getCause();
            }
            say("Fehler: " + r);
        }
    }

    private static Vec3d camPos() throws Exception {
        Object cam = MinecraftClient.getInstance().gameRenderer.getCamera();
        for (Method m : cam.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == Vec3d.class && m.getName().toLowerCase().contains("pos")) {
                return (Vec3d) m.invoke(cam);
            }
        }
        for (Method m : cam.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == Vec3d.class) {
                return (Vec3d) m.invoke(cam);
            }
        }
        throw new IllegalStateException("Kamera-Position nicht gefunden");
    }

    private static WorldRenderContext adapt(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext real) throws Exception {
        final Object consumers = real.consumers();
        final Object matrices = real.matrices();
        if (!told) {
            told = true;
            say("Hook aktiv. consumers=" + (consumers == null ? "FEHLT" : consumers.getClass().getSimpleName())
                    + ", matrices=" + (matrices == null ? "FEHLT" : "ok"));
        }
        final Vec3d cam = camPos();
        return new WorldRenderContext() {
            @Override
            public Object consumers() {
                return consumers;
            }

            @Override
            public Object matrixStack() {
                return matrices;
            }

            @Override
            public Cam camera() {
                return () -> cam;
            }
        };
    }

    public static final class Reg<T> {
        private final boolean outline;

        Reg(boolean outline) {
            this.outline = outline;
        }

        @SuppressWarnings("unchecked")
        public void register(T callback) {
            if (!outline) {
                final AfterEntities cb = (AfterEntities) callback;
                net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(real -> {
                    if (broken) {
                        return;
                    }
                    try {
                        cb.afterEntities(adapt(real));
                        dev.deadsky.client.util.OutlineCompat.flush(real.consumers());
                    } catch (Throwable t) {
                        fail(t);
                    }
                });
            } else {
                final BlockOutline cb = (BlockOutline) callback;
                net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((real, state) -> {
                    if (broken) {
                        return true;
                    }
                    try {
                        boolean keep = cb.onBlockOutline(adapt(real), () -> state);
                        dev.deadsky.client.util.OutlineCompat.flush(real.consumers());
                        return keep;
                    } catch (Throwable t) {
                        fail(t);
                        return true;
                    }
                });
            }
        }
    }

    public static final Reg<AfterEntities> AFTER_ENTITIES = new Reg<>(false);
    public static final Reg<BlockOutline> BLOCK_OUTLINE = new Reg<>(true);
}
