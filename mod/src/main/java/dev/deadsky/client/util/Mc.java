package dev.deadsky.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

/** Duenne, versionsfeste Schicht fuer die Info-Module (Yarn-Namen). Gleiche Methoden wie in mod26. */
public final class Mc {
    private Mc() {
    }

    private static MinecraftClient c(Object o) {
        return (MinecraftClient) o;
    }

    public static boolean ready(Object o) {
        return c(o).player != null && c(o).world != null;
    }

    public static double x(Object o) {
        return c(o).player.getX();
    }

    public static double y(Object o) {
        return c(o).player.getY();
    }

    public static double z(Object o) {
        return c(o).player.getZ();
    }

    public static float yaw(Object o) {
        return c(o).player.getYaw();
    }

    public static float pitch(Object o) {
        return c(o).player.getPitch();
    }

    public static float health(Object o) {
        return c(o).player.getHealth();
    }

    public static int food(Object o) {
        return c(o).player.getHungerManager().getFoodLevel();
    }

    public static float saturation(Object o) {
        return c(o).player.getHungerManager().getSaturationLevel();
    }

    public static int xpLevel(Object o) {
        return c(o).player.experienceLevel;
    }

    public static float xpProgress(Object o) {
        return c(o).player.experienceProgress;
    }

    public static int air(Object o) {
        return c(o).player.getAir();
    }

    public static int maxAir(Object o) {
        return c(o).player.getMaxAir();
    }

    public static String gameMode(Object o) {
        return c(o).interactionManager == null ? "?" : c(o).interactionManager.getCurrentGameMode().name().toLowerCase(java.util.Locale.ROOT);
    }

    public static String biome(Object o) {
        BlockPos p = new BlockPos((int) Math.floor(x(o)), (int) Math.floor(y(o)), (int) Math.floor(z(o)));
        return after(c(o).world.getBiome(p).getKey().map(Object::toString).orElse("?"));
    }

    public static String dimension(Object o) {
        return after(c(o).world.getRegistryKey().toString());
    }

    /** Aus "ResourceKey[a / b:c]" wird "c". */
    private static String after(String s) {
        int i = s.lastIndexOf("/ ");
        String t = i >= 0 ? s.substring(i + 2) : s;
        t = t.replace("]", "").replace("Optional[", "").trim();
        int k = t.indexOf(':');
        return k >= 0 ? t.substring(k + 1) : t;
    }

    public static long dayTime(Object o) {
        return c(o).world.getTimeOfDay();
    }

    public static long gameTicks(Object o) {
        return c(o).world.getTime();
    }

    public static boolean raining(Object o) {
        return c(o).world.isRaining();
    }

    public static boolean thundering(Object o) {
        return c(o).world.isThundering();
    }

    public static String blockBelow(Object o) {
        BlockPos p = new BlockPos((int) Math.floor(x(o)), (int) Math.floor(y(o) - 0.2), (int) Math.floor(z(o)));
        String s = c(o).world.getBlockState(p).getBlock().toString();
        return s.replace("Block{", "").replace("}", "").replace("minecraft:", "");
    }

    public static String heldItem(Object o) {
        return c(o).player.getMainHandStack().getItem().toString();
    }

    public static int heldCount(Object o) {
        return c(o).player.getMainHandStack().getCount();
    }

    public static int freeSlots(Object o) {
        int n = 0;
        for (int i = 0; i < 36; i++) {
            if (c(o).player.getInventory().getStack(i).isEmpty()) {
                n++;
            }
        }
        return n;
    }

    public static boolean riding(Object o) {
        return c(o).player.getVehicle() != null;
    }

    public static String vehicleName(Object o) {
        String s = c(o).player.getVehicle().getType().toString();
        int i = s.lastIndexOf('.');
        return i >= 0 ? s.substring(i + 1) : s;
    }

    public static float vehicleHealth(Object o) {
        net.minecraft.entity.Entity v = c(o).player.getVehicle();
        return v instanceof net.minecraft.entity.LivingEntity ? ((net.minecraft.entity.LivingEntity) v).getHealth() : -1f;
    }

    public static float vehicleMaxHealth(Object o) {
        net.minecraft.entity.Entity v = c(o).player.getVehicle();
        return v instanceof net.minecraft.entity.LivingEntity ? ((net.minecraft.entity.LivingEntity) v).getMaxHealth() : -1f;
    }

    public static double vehicleSpeed(Object o) {
        net.minecraft.util.math.Vec3d d = c(o).player.getVehicle().getVelocity();
        return Math.sqrt(d.x * d.x + d.z * d.z) * 20.0;
    }

    public static String tntFuse(Object o) {
        net.minecraft.client.MinecraftClient mc = c(o);
        double best = 1e9;
        int fuse = -1;
        for (net.minecraft.entity.Entity e : mc.world.getEntities()) {
            if (e instanceof net.minecraft.entity.TntEntity && mc.player.canSee(e)) {
                double d = mc.player.squaredDistanceTo(e);
                if (d < best && d < 32 * 32) {
                    best = d;
                    fuse = ((net.minecraft.entity.TntEntity) e).getFuse();
                }
            }
        }
        return fuse < 0 ? null : String.format(java.util.Locale.ROOT, "%.1f s (%d Bloecke)", fuse / 20.0, (int) Math.sqrt(best));
    }

    public static boolean onGround(Object o) {
        return c(o).player.isOnGround();
    }

    public static double velY(Object o) {
        return c(o).player.getVelocity().y;
    }
}
