package net.fabricmc.fabric.api.client.rendering.v1;

/** Platzhalter fuer Minecraft 1.21.11: Ereignisse werden nie ausgeloest. */
public final class WorldRenderEvents {
    private WorldRenderEvents() {
    }

    public interface AfterEntities {
        void afterEntities(WorldRenderContext context);
    }

    public interface BlockOutline {
        boolean onBlockOutline(WorldRenderContext context, WorldRenderContext.BlockOutlineContext outline);
    }

    public static final class Reg<T> {
        public void register(T callback) {
        }
    }

    public static final Reg<AfterEntities> AFTER_ENTITIES = new Reg<>();
    public static final Reg<BlockOutline> BLOCK_OUTLINE = new Reg<>();
}
