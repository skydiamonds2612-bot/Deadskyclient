package dev.deadsky.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.module.impl.RainbowBlockOutlineModule;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.reflect.Method;

/** 3D-Zeichnen fuer Minecraft 26.x (neue Level-Render-API). Haelt unsere Module von den Versionsdetails fern. */
public final class World26 {
    private World26() {
    }

    private static boolean broken;
    private static boolean logged;
    private static RenderType lines;

    public static void init() {
        LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.register(ctx -> {
            if (broken) {
                return;
            }
            try {
                final PoseStack ps = ctx.poseStack();
                final MultiBufferSource.BufferSource bs = ctx.bufferSource();
                final Vec3 cam = camPos();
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
                bs.endBatch(linesType());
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
                Vec3 cam = camPos();
                float[] c = Rainbow.floats(0f);
                int argb = 0xFF000000 | ((int) (c[0] * 255) << 16) | ((int) (c[1] * 255) << 8) | (int) (c[2] * 255);
                MultiBufferSource.BufferSource bs = ctx.bufferSource();
                VertexConsumer vc = bs.getBuffer(linesType());
                ShapeRenderer.renderShape(ctx.poseStack(), vc, shape, pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z, argb, 2.0f);
                bs.endBatch(linesType());
                return false;
            } catch (Throwable t) {
                fail(t);
                return true;
            }
        });
    }

    private static void fail(Throwable t) {
        if (!logged) {
            logged = true;
            System.err.println("[DeadSky] 3D-Zeichnen deaktiviert: " + t);
            t.printStackTrace();
        }
        broken = true;
    }

    public static RenderType linesType() throws Exception {
        if (lines == null) {
            Class<?> c = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes");
            lines = (RenderType) c.getMethod("lines").invoke(null);
        }
        return lines;
    }

    public static Vec3 camPos() throws Exception {
        Object cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        for (Method m : cam.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == Vec3.class
                    && (m.getName().equals("position") || m.getName().equals("getPosition") || m.getName().equals("getPos"))) {
                return (Vec3) m.invoke(cam);
            }
        }
        throw new IllegalStateException("Kamera-Position nicht gefunden");
    }
}
