package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import dev.deadsky.client.module.TextHudModule;
import dev.deadsky.client.module.WorldRenderable;
import dev.deadsky.client.util.Rainbow;
import dev.deadsky.client.util.WorldDraw;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bau- und Welt-Hilfen. Alles nur Anzeigen oder Komfort - keine Vorteile gegenueber anderen Spielern. */
public final class BuildModules {
    private BuildModules() {
    }

    private static float[] color(Setting mode) {
        switch (mode.modeIndex()) {
            case 1:
                return Rainbow.floats(0f);
            case 2:
                return WorldDraw.rgb(1f, 0.25f, 0.25f);
            case 3:
                return WorldDraw.rgb(0.3f, 1f, 0.4f);
            default:
                return WorldDraw.rgb(0.45f, 0.4f, 1f);
        }
    }

    private static BlockHitResult targetBlock(MinecraftClient mc) {
        if (mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            return hit;
        }
        return null;
    }

    // ------------------------------------------------------------------ Chunk-Grenzen
    public static class ChunkBorders extends Module implements WorldRenderable {
        private final Setting sections = num("Abschnitte (je 16 Blöcke)", 3, 1, 8, 1);
        private final Setting neighbours = bool("Nachbar-Chunks", false);
        private final Setting col = mode("Farbe", "Blau", "Blau", "Regenbogen", "Rot", "Grün");

        public ChunkBorders() {
            super("Chunk-Grenzen", "Zeigt die Grenzen des Chunks, in dem du stehst.", false);
            cat("Bauen");
        }

        @Override
        public void renderWorld(WorldRenderContext ctx, MinecraftClient mc) {
            if (mc.player == null || mc.world == null) {
                return;
            }
            int cx = (mc.player.getBlockX() >> 4) << 4;
            int cz = (mc.player.getBlockZ() >> 4) << 4;
            int baseY = ((mc.player.getBlockY() >> 4) << 4);
            int bottom = mc.world.getBottomY(), top = bottom + mc.world.getHeight();
            int r = neighbours.bool() ? 1 : 0;
            float[] c = color(col);
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int i = -sections.intValue(); i <= sections.intValue(); i++) {
                        int y1 = baseY + i * 16;
                        if (y1 + 16 <= bottom || y1 >= top) {
                            continue;
                        }
                        WorldDraw.box(ctx, cx + dx * 16, y1, cz + dz * 16, cx + dx * 16 + 16, y1 + 16, cz + dz * 16 + 16, c);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Platzier-Vorschau
    public static class PlacePreview extends Module implements WorldRenderable {
        private final Setting onlyAir = bool("Nur über freien Platz", true);
        private final Setting col = mode("Farbe", "Grün", "Blau", "Regenbogen", "Rot", "Grün");

        public PlacePreview() {
            super("Platzier-Vorschau", "Zeigt, wo dein Block landen würde, wenn du ihn setzt.", false);
            cat("Bauen");
        }

        @Override
        public void renderWorld(WorldRenderContext ctx, MinecraftClient mc) {
            if (mc.player == null || mc.world == null || !(mc.player.getMainHandStack().getItem() instanceof BlockItem)) {
                return;
            }
            BlockHitResult hit = targetBlock(mc);
            if (hit == null) {
                return;
            }
            BlockPos pos = hit.getBlockPos().offset(hit.getSide());
            if (onlyAir.bool() && !mc.world.getBlockState(pos).isAir()) {
                return;
            }
            WorldDraw.box(ctx, pos.getX() + 0.01, pos.getY() + 0.01, pos.getZ() + 0.01,
                    pos.getX() + 0.99, pos.getY() + 0.99, pos.getZ() + 0.99, color(col));
        }
    }

    // ------------------------------------------------------------------ Linien-Hilfe
    public static class LineGuide extends Module implements WorldRenderable {
        private final Setting length = num("Länge (Blöcke)", 8, 2, 32, 2);
        private final Setting ax = bool("X-Achse", true);
        private final Setting ay = bool("Höhe (Y)", false);
        private final Setting az = bool("Z-Achse", true);
        private final Setting col = mode("Farbe", "Blau", "Blau", "Regenbogen", "Rot", "Grün");

        public LineGuide() {
            super("Linien-Hilfe", "Zeigt die Blockreihen durch den angeschauten Block, damit du gerade baust.", false);
            cat("Bauen");
        }

        @Override
        public void renderWorld(WorldRenderContext ctx, MinecraftClient mc) {
            BlockHitResult hit = targetBlock(mc);
            if (hit == null) {
                return;
            }
            BlockPos p = hit.getBlockPos();
            int l = length.intValue();
            float[] c = color(col);
            double e = 0.02;
            if (ax.bool()) {
                WorldDraw.box(ctx, p.getX() - l + e, p.getY() + e, p.getZ() + e, p.getX() + l + 1 - e, p.getY() + 1 - e, p.getZ() + 1 - e, c);
            }
            if (ay.bool()) {
                WorldDraw.box(ctx, p.getX() + e, p.getY() - l + e, p.getZ() + e, p.getX() + 1 - e, p.getY() + l + 1 - e, p.getZ() + 1 - e, c);
            }
            if (az.bool()) {
                WorldDraw.box(ctx, p.getX() + e, p.getY() + e, p.getZ() - l + e, p.getX() + 1 - e, p.getY() + 1 - e, p.getZ() + l + 1 - e, c);
            }
        }
    }

    // ------------------------------------------------------------------ Licht-Overlay
    public static class LightOverlay extends Module implements WorldRenderable {
        private final Setting radius = num("Radius (Blöcke)", 8, 4, 16, 2);
        private final Setting max = num("Max. Lichtstufe", 0, 0, 7, 1);
        private final Setting limit = num("Max. Markierungen", 300, 100, 800, 100);
        private final List<BlockPos> cache = new ArrayList<>();
        private long lastScan;

        public LightOverlay() {
            super("Licht-Overlay", "Markiert dunkle Stellen, an denen Monster spawnen können.", false);
            cat("Bauen");
        }

        private void scan(MinecraftClient mc) {
            cache.clear();
            World w = mc.world;
            BlockPos origin = mc.player.getBlockPos();
            int r = radius.intValue();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dy = -4; dy <= 4; dy++) {
                        if (cache.size() >= limit.intValue()) {
                            return;
                        }
                        BlockPos pos = origin.add(dx, dy, dz);
                        BlockPos below = pos.down();
                        if (!w.getBlockState(below).isSolidBlock(w, below)) {
                            continue;
                        }
                        if (!w.getBlockState(pos).getCollisionShape(w, pos).isEmpty()
                                || !w.getBlockState(pos).getFluidState().isEmpty()) {
                            continue;
                        }
                        if (w.getLightLevel(LightType.BLOCK, pos) <= max.intValue()) {
                            cache.add(pos.toImmutable());
                        }
                    }
                }
            }
        }

        @Override
        public void renderWorld(WorldRenderContext ctx, MinecraftClient mc) {
            if (mc.player == null || mc.world == null) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - lastScan > 800) {
                lastScan = now;
                scan(mc);
            }
            float[] red = WorldDraw.rgb(1f, 0.2f, 0.2f);
            for (BlockPos p : new ArrayList<>(cache)) {
                WorldDraw.box(ctx, p.getX() + 0.1, p.getY() + 0.02, p.getZ() + 0.1, p.getX() + 0.9, p.getY() + 0.04, p.getZ() + 0.9, red);
            }
        }
    }

    // ------------------------------------------------------------------ Bau-Messer
    public static class Measure extends TextHudModule implements WorldRenderable {
        private final Setting circle = num("Kreis-Radius um Punkt A (0 = aus)", 0, 0, 24, 1);
        private final Setting col = mode("Farbe", "Regenbogen", "Blau", "Regenbogen", "Rot", "Grün");
        private KeyBinding key;
        private BlockPos a;
        private BlockPos b;

        public Measure() {
            super("Bau-Messer", "Taste J: Punkt A, dann Punkt B setzen, dann löschen. Zeigt die Größe und den Bereich.", false, 320);
            cat("Bauen");
            key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.deadsky.measure", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.deadsky"));
        }

        @Override
        public void tick(MinecraftClient mc) {
            while (key.wasPressed()) {
                if (mc.player == null || mc.currentScreen != null) {
                    continue;
                }
                BlockHitResult hit = targetBlock(mc);
                BlockPos pos = hit != null ? hit.getBlockPos() : mc.player.getBlockPos();
                if (a == null) {
                    a = pos;
                } else if (b == null) {
                    b = pos;
                } else {
                    a = null;
                    b = null;
                }
            }
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview) {
                out.add("A: 10 64 20");
                out.add("Größe: 5 x 3 x 8 (120)");
                return;
            }
            out.add(a == null ? "§7Taste J: Punkt A setzen" : "A: " + a.getX() + " " + a.getY() + " " + a.getZ());
            if (a != null && b == null) {
                out.add("§7Taste J: Punkt B setzen");
            }
            if (a != null && b != null) {
                int dx = Math.abs(a.getX() - b.getX()) + 1, dy = Math.abs(a.getY() - b.getY()) + 1, dz = Math.abs(a.getZ() - b.getZ()) + 1;
                out.add("B: " + b.getX() + " " + b.getY() + " " + b.getZ());
                out.add("Größe: " + dx + " x " + dy + " x " + dz + " (" + (dx * dy * dz) + ")");
            }
        }

        @Override
        public void renderWorld(WorldRenderContext ctx, MinecraftClient mc) {
            if (a == null) {
                return;
            }
            float[] c = color(col);
            if (b != null) {
                WorldDraw.box(ctx, Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                        Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1, c);
            } else {
                WorldDraw.box(ctx, a.getX(), a.getY(), a.getZ(), a.getX() + 1, a.getY() + 1, a.getZ() + 1, c);
            }
            int r = circle.intValue();
            if (r > 0) {
                int drawn = 0;
                for (int dx = -r; dx <= r && drawn < 200; dx++) {
                    for (int dz = -r; dz <= r && drawn < 200; dz++) {
                        double d = Math.sqrt(dx * (double) dx + dz * (double) dz);
                        if (Math.abs(d - r) < 0.5) {
                            WorldDraw.box(ctx, a.getX() + dx + 0.05, a.getY(), a.getZ() + dz + 0.05,
                                    a.getX() + dx + 0.95, a.getY() + 0.1, a.getZ() + dz + 0.95, c);
                            drawn++;
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Block-Nachschub
    public static class Refill extends Module {
        private final Setting onlyBlocks = bool("Nur Blöcke", true);
        private final Setting delay = num("Verzögerung (Ticks)", 1, 0, 10, 1);
        private Item lastItem;
        private int lastSlot = -1;
        private int wait = -1;

        public Refill() {
            super("Block-Nachschub", "Legt Nachschub in die Hand, wenn dein Stapel aufgebraucht ist. Auf manchen Servern verboten.", false);
            cat("Bauen");
        }

        @Override
        public void tick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.interactionManager == null || mc.currentScreen != null || p.isCreative() || p.isSpectator()) {
                lastItem = null;
                return;
            }
            int slot = p.getInventory().selectedSlot;
            ItemStack held = p.getMainHandStack();
            if (wait >= 0) {
                if (wait-- == 0 && held.isEmpty() && lastItem != null && slot == lastSlot) {
                    refill(mc, p, slot);
                }
                return;
            }
            if (held.isEmpty() && lastItem != null && slot == lastSlot) {
                wait = delay.intValue();
                if (wait == 0) {
                    wait = -1;
                    refill(mc, p, slot);
                }
                return;
            }
            lastItem = held.isEmpty() || (onlyBlocks.bool() && !(held.getItem() instanceof BlockItem)) ? null : held.getItem();
            lastSlot = slot;
        }

        private void refill(MinecraftClient mc, ClientPlayerEntity p, int hotbarSlot) {
            for (int i = 9; i < 36; i++) {
                if (p.getInventory().getStack(i).isOf(lastItem)) {
                    mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i, hotbarSlot, SlotActionType.SWAP, p);
                    break;
                }
            }
            lastItem = null;
            wait = -1;
        }
    }

    // ------------------------------------------------------------------ Haltbarkeits-Warnung
    public static class DurabilityWarning extends TextHudModule {
        private final Setting percent = num("Warnung unter (%)", 15, 5, 50, 5);

        public DurabilityWarning() {
            super("Haltbarkeits-Warnung", "Warnt, wenn das Werkzeug in deiner Hand bald kaputtgeht.", false, 345);
            cat("Bauen");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview) {
                out.add("§cSpitzhacke: 9% übrig");
                return;
            }
            ItemStack s = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandStack();
            if (!s.isEmpty() && s.isDamageable()) {
                int left = s.getMaxDamage() - s.getDamage();
                int pct = Math.round(100f * left / s.getMaxDamage());
                if (pct <= percent.intValue()) {
                    out.add("§c" + s.getName().getString() + ": " + pct + "% übrig");
                    return;
                }
            }
            out.add("");
        }
    }

    // ------------------------------------------------------------------ Inventar-Warnung
    public static class InventoryWarning extends TextHudModule {
        private final Setting free = num("Warnung ab freien Plätzen", 3, 0, 10, 1);

        public InventoryWarning() {
            super("Inventar-Warnung", "Warnt, wenn dein Inventar fast voll ist.", false, 360);
            cat("Bauen");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview) {
                out.add("§eInventar: 2 frei");
                return;
            }
            if (mc.player == null) {
                out.add("");
                return;
            }
            int n = 0;
            for (int i = 0; i < 36; i++) {
                if (mc.player.getInventory().getStack(i).isEmpty()) {
                    n++;
                }
            }
            out.add(n <= free.intValue() ? (n == 0 ? "§cInventar voll!" : "§eInventar: " + n + " frei") : "");
        }
    }

    // ------------------------------------------------------------------ Kompass
    public static class Compass extends TextHudModule {
        private final Setting axis = bool("Achse zeigen (+X, -Z)", true);
        private final Setting degrees = bool("Grad zeigen", false);
        private final Setting biome = bool("Biom zeigen", true);

        public Compass() {
            super("Kompass", "Blickrichtung (Nord, Ost, ...) und Biom.", false, 375);
            cat("Bauen");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview || mc.player == null || mc.world == null) {
                out.add("Blick: Nord (-Z)");
                out.add("Biom: plains");
                return;
            }
            Direction d = mc.player.getHorizontalFacing();
            String name;
            String ax;
            switch (d) {
                case NORTH:
                    name = "Nord";
                    ax = "-Z";
                    break;
                case EAST:
                    name = "Ost";
                    ax = "+X";
                    break;
                case SOUTH:
                    name = "Süd";
                    ax = "+Z";
                    break;
                default:
                    name = "West";
                    ax = "-X";
                    break;
            }
            float yaw = ((mc.player.getYaw() % 360f) + 360f) % 360f;
            out.add("Blick: " + name + (axis.bool() ? " (" + ax + ")" : "")
                    + (degrees.bool() ? " " + Math.round(yaw) + "°" : ""));
            if (biome.bool()) {
                String b = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
                out.add("Biom: " + b.replace('_', ' '));
            }
        }
    }

    // ------------------------------------------------------------------ Blockvorrat
    public static class BlockSupply extends TextHudModule {
        private final Setting stacks = bool("Stapel zeigen", true);

        public BlockSupply() {
            super("Blockvorrat", "Wie viele Blöcke du insgesamt dabei hast.", false, 395);
            cat("Bauen");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            int blocks = preview ? 412 : 0;
            int st = preview ? 7 : 0;
            if (!preview && mc.player != null) {
                for (int i = 0; i < 36; i++) {
                    ItemStack s = mc.player.getInventory().getStack(i);
                    if (!s.isEmpty() && s.getItem() instanceof BlockItem) {
                        blocks += s.getCount();
                        st++;
                    }
                }
            }
            out.add("Blöcke: " + blocks + (stacks.bool() ? " (" + st + " Stapel)" : ""));
        }
    }

    // ------------------------------------------------------------------ Fall-Anzeige
    public static class FallInfo extends TextHudModule {
        private final Setting damage = bool("Schaden schätzen", true);
        private final Setting min = num("Ab Fallhöhe (Blöcke)", 3, 1, 10, 1);

        public FallInfo() {
            super("Fall-Anzeige", "Zeigt die Fallhöhe und den erwarteten Schaden.", false, 410);
            cat("Bauen");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            float f = preview ? 8.4f : (mc.player == null ? 0f : mc.player.fallDistance);
            if (f < min.intValue()) {
                out.add("");
                return;
            }
            String s = "Fall: " + String.format(Locale.ROOT, "%.1f", f) + " Blöcke";
            if (damage.bool()) {
                double hearts = Math.max(0, Math.ceil(f - 3)) / 2.0;
                s += "  (" + String.format(Locale.ROOT, "%.1f", hearts) + "♥)";
            }
            out.add(f >= 23 ? "§c" + s : s);
        }
    }

    // ------------------------------------------------------------------ Wegpunkte
    public static class Waypoints extends TextHudModule {
        private final Setting max = num("Max. Punkte", 3, 1, 8, 1);
        private final Setting distance = bool("Entfernung zeigen", true);
        private final List<int[]> points = new ArrayList<>();
        private KeyBinding key;

        public Waypoints() {
            super("Wegpunkte", "Taste K: Punkt setzen, Shift+K: alle löschen. Zeigt Richtung und Entfernung.", false, 430);
            cat("Bauen");
            key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.deadsky.waypoint", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.deadsky"));
        }

        @Override
        public void tick(MinecraftClient mc) {
            while (key.wasPressed()) {
                if (mc.player == null || mc.currentScreen != null) {
                    continue;
                }
                if (Screen.hasShiftDown()) {
                    points.clear();
                } else {
                    points.add(new int[]{mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()});
                    while (points.size() > max.intValue()) {
                        points.remove(0);
                    }
                }
            }
        }

        private static String arrow(double relDeg) {
            String[] a = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            int i = (int) Math.round(((relDeg % 360 + 360) % 360) / 45.0) % 8;
            return a[i];
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview || mc.player == null) {
                out.add("Punkt 1: ↑ 42m");
                return;
            }
            if (points.isEmpty()) {
                out.add("§7Taste K: Punkt setzen");
                return;
            }
            int n = 1;
            for (int[] p : points) {
                double dx = p[0] + 0.5 - mc.player.getX(), dz = p[2] + 0.5 - mc.player.getZ();
                double bearing = Math.toDegrees(Math.atan2(-dx, dz));
                double rel = bearing - mc.player.getYaw();
                out.add("Punkt " + n++ + ": " + arrow(rel)
                        + (distance.bool() ? " " + Math.round(Math.sqrt(dx * dx + dz * dz)) + "m" : "")
                        + " (" + p[0] + " " + p[1] + " " + p[2] + ")");
            }
        }
    }
}
