package dev.deadsky.client.util;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.client.network.ClientPlayerEntity;

/** Sammelt Kampf-Daten (Treffer, Combo, Reichweite, Kills, Tode) fuer die PvP-Anzeigen. */
public final class CombatTracker {
    public static int combo;
    public static int bestCombo;
    public static int kills;
    public static int deaths;
    public static double lastReach = -1;
    public static long lastReachMs;
    public static long lastAttackMs;
    public static long lastHurtMs;
    public static LivingEntity lastTarget;

    private static boolean killCounted;
    private static int prevHurt;
    private static boolean wasAlive = true;
    private static boolean registered;

    private CombatTracker() {
    }

    public static void init() {
        if (registered) {
            return;
        }
        registered = true;
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity target) {
                long now = System.currentTimeMillis();
                if (target.hurtTime <= 0) {
                    combo++;
                    bestCombo = Math.max(bestCombo, combo);
                    lastReach = hit != null ? player.getEyePos().distanceTo(hit.getPos()) : player.distanceTo(entity);
                    lastReachMs = now;
                }
                lastTarget = target;
                lastAttackMs = now;
                killCounted = false;
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(CombatTracker::tick);
    }

    /** Sekunden seit dem letzten Kampf-Ereignis (Treffer gemacht oder bekommen). */
    public static double secondsSinceCombat() {
        long last = Math.max(lastAttackMs, lastHurtMs);
        return last == 0 ? Double.MAX_VALUE : (System.currentTimeMillis() - last) / 1000.0;
    }

    private static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            combo = 0;
            lastTarget = null;
            prevHurt = 0;
            wasAlive = true;
            return;
        }
        long now = System.currentTimeMillis();
        if (p.hurtTime > 0 && prevHurt == 0) {
            combo = 0;
            lastHurtMs = now;
        }
        prevHurt = p.hurtTime;
        if (combo > 0 && now - lastAttackMs > 4000) {
            combo = 0;
        }
        boolean alive = p.isAlive();
        if (!alive && wasAlive) {
            deaths++;
            combo = 0;
        }
        wasAlive = alive;
        LivingEntity t = lastTarget;
        if (t != null && !killCounted && t.isDead() && now - lastAttackMs < 8000) {
            kills++;
            killCounted = true;
        }
    }
}
