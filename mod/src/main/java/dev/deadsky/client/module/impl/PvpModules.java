package dev.deadsky.client.module.impl;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import dev.deadsky.client.module.TextHudModule;
import dev.deadsky.client.util.CombatTracker;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Alle PvP-Anzeigen (HUD, nur Informationen - keine Eingriffe ins Spiel). */
public final class PvpModules {
    private PvpModules() {
    }

    private static String fmt(double v, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", v);
    }

    // ------------------------------------------------------------------ Combo
    public static class Combo extends TextHudModule {
        private final Setting best = bool("Beste Combo zeigen", true);

        public Combo() {
            super("Combo-Zähler", "Zählt deine Treffer in Folge, bis du getroffen wirst.", false, 120);
            cat("PvP");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            out.add("Combo: " + (preview ? 3 : CombatTracker.combo));
            if (best.bool()) {
                out.add("Beste: " + (preview ? 7 : CombatTracker.bestCombo));
            }
        }
    }

    // ------------------------------------------------------------------ Reach
    public static class Reach extends TextHudModule {
        private final Setting digits = num("Nachkommastellen", 2, 1, 3, 1);
        private final Setting hold = num("Anzeigedauer (s)", 5, 1, 30, 1);

        public Reach() {
            super("Reichweiten-Anzeige", "Zeigt, aus welcher Entfernung dein letzter Treffer kam (nur Anzeige).", false, 145);
            cat("PvP");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview) {
                out.add("Reach: 2.84");
                return;
            }
            boolean fresh = CombatTracker.lastReach >= 0
                    && System.currentTimeMillis() - CombatTracker.lastReachMs < hold.intValue() * 1000L;
            out.add("Reach: " + (fresh ? fmt(CombatTracker.lastReach, digits.intValue()) : "-"));
        }
    }

    // ------------------------------------------------------------------ Ziel-HUD
    public static class TargetHud extends Module {
        private final Setting onlyPlayers = bool("Nur Spieler", false);
        private final Setting hold = num("Haltezeit (s)", 5, 1, 30, 1);

        public TargetHud() {
            super("Ziel-HUD", "Name, Leben und Rüstung des Gegners, den du anschaust oder zuletzt getroffen hast.", false);
            cat("PvP");
        }

        @Override
        public boolean isHud() {
            return true;
        }

        @Override
        public int hudWidth(MinecraftClient mc) {
            return 120;
        }

        @Override
        public int hudHeight(MinecraftClient mc) {
            return 34;
        }

        @Override
        protected int defaultX(int sw, int sh) {
            return sw / 2 + 20;
        }

        @Override
        protected int defaultY(int sw, int sh) {
            return sh / 2 + 20;
        }

        private LivingEntity target(MinecraftClient mc) {
            Entity looked = mc.targetedEntity;
            if (looked instanceof LivingEntity le && (!onlyPlayers.bool() || le instanceof PlayerEntity)) {
                return le;
            }
            LivingEntity last = CombatTracker.lastTarget;
            if (last != null && last.isAlive() && (!onlyPlayers.bool() || last instanceof PlayerEntity)
                    && System.currentTimeMillis() - CombatTracker.lastAttackMs < hold.intValue() * 1000L) {
                return last;
            }
            return null;
        }

        @Override
        public void renderHud(Gfx g, MinecraftClient mc, int x, int y) {
            LivingEntity t = mc.player == null ? null : target(mc);
            g.fill(x, y, x + 120, y + 34, 0x99000000);
            g.fill(x, y, x + 2, y + 34, RainbowHudTextModule.active ? Rainbow.argb(0f) : 0xFF6C5CE7);
            String name = t == null ? "Kein Ziel" : t.getName().getString();
            g.drawTextWithShadow(mc.textRenderer, mc.textRenderer.trimToWidth(name, 110), x + 6, y + 4, 0xFFFFFFFF);
            float hp = t == null ? 20f : t.getHealth();
            float max = t == null ? 20f : Math.max(1f, t.getMaxHealth());
            float frac = Math.max(0f, Math.min(1f, hp / max));
            int color = frac > 0.6f ? 0xFF55FF55 : frac > 0.3f ? 0xFFFFFF55 : 0xFFFF5555;
            g.fill(x + 6, y + 16, x + 114, y + 22, 0xFF333333);
            g.fill(x + 6, y + 16, x + 6 + (int) (108 * frac), y + 22, color);
            String info = t == null ? "-" : fmt(hp / 2f, 1) + " Herzen  Rüstung " + t.getArmor();
            g.drawTextWithShadow(mc.textRenderer, mc.textRenderer.trimToWidth(info, 110), x + 6, y + 24, 0xFFB9B4E6);
        }
    }

    // ------------------------------------------------------------------ Angriffs-Cooldown
    public static class AttackCooldown extends Module {
        private final Setting percent = bool("Prozent zeigen", true);
        private final Setting color = mode("Farbe", "Standard", "Standard", "Regenbogen");

        public AttackCooldown() {
            super("Angriffs-Cooldown", "Balken, der zeigt, wann dein nächster Schlag volle Stärke hat.", false);
            cat("PvP");
        }

        @Override
        public boolean isHud() {
            return true;
        }

        @Override
        public int hudWidth(MinecraftClient mc) {
            return 70;
        }

        @Override
        public int hudHeight(MinecraftClient mc) {
            return 16;
        }

        @Override
        protected int defaultX(int sw, int sh) {
            return sw / 2 - 35;
        }

        @Override
        protected int defaultY(int sw, int sh) {
            return sh / 2 + 34;
        }

        @Override
        public void renderHud(Gfx g, MinecraftClient mc, int x, int y) {
            float p = mc.player == null ? 0.7f : Math.max(0f, Math.min(1f, mc.player.getAttackCooldownProgress(0f)));
            int c = color.modeIndex() == 1 ? Rainbow.argb(0f) : p >= 1f ? 0xFF55FF55 : 0xFFFFFF55;
            g.fill(x, y + 10, x + 70, y + 16, 0x99000000);
            g.fill(x + 1, y + 11, x + 1 + (int) (68 * p), y + 15, c);
            if (percent.bool()) {
                g.drawCenteredTextWithShadow(mc.textRenderer, Math.round(p * 100) + "%", x + 35, y, 0xFFFFFFFF);
            }
        }
    }

    // ------------------------------------------------------------------ Crit
    public static class CritIndicator extends TextHudModule {
        private final Setting always = bool("Immer anzeigen", false);

        public CritIndicator() {
            super("Crit-Anzeige", "Zeigt, ob dein nächster Schlag ein kritischer Treffer wäre.", false, 170);
            cat("PvP");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            ClientPlayerEntity p = mc.player;
            boolean crit = p != null && p.fallDistance > 0.0f && !p.isOnGround() && !p.isClimbing()
                    && !p.isTouchingWater() && !p.hasVehicle() && p.getAttackCooldownProgress(0.5f) > 0.9f;
            if (preview || crit) {
                out.add("§aCRIT bereit");
            } else if (always.bool()) {
                out.add("§7Crit: nein");
            } else {
                out.add("");
            }
        }
    }

    // ------------------------------------------------------------------ Kampf-Timer
    public static class CombatTimer extends TextHudModule {
        private final Setting duration = num("Kampfdauer (s)", 15, 5, 60, 5);

        public CombatTimer() {
            super("Kampf-Timer", "Zeigt, wie lange du noch „im Kampf“ bist (wichtig bei Combat-Log-Regeln).", false, 195);
            cat("PvP");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            double left = preview ? 12 : duration.intValue() - CombatTracker.secondsSinceCombat();
            out.add(left > 0 ? "§cIm Kampf: " + (int) Math.ceil(left) + "s" : "§aKein Kampf");
        }
    }

    // ------------------------------------------------------------------ Kill-Statistik
    public static class KillStats extends TextHudModule {
        private final Setting kd = bool("K/D zeigen", true);
        private final Setting bestCombo = bool("Beste Combo zeigen", false);

        public KillStats() {
            super("Kill-Statistik", "Kills und Tode dieser Sitzung.", false, 220);
            cat("PvP");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            int k = preview ? 5 : CombatTracker.kills;
            int d = preview ? 2 : CombatTracker.deaths;
            out.add("Kills: " + k + "  Tode: " + d);
            if (kd.bool()) {
                out.add("K/D: " + fmt(d == 0 ? k : k / (double) d, 2));
            }
            if (bestCombo.bool()) {
                out.add("Beste Combo: " + (preview ? 7 : CombatTracker.bestCombo));
            }
        }
    }

    // ------------------------------------------------------------------ Verbrauchs-HUD
    public static class Consumables extends Module {
        private final Setting totems = bool("Totems", true);
        private final Setting gapples = bool("Goldene Äpfel", true);
        private final Setting pearls = bool("Enderperlen", true);
        private final Setting crystals = bool("End-Kristalle", true);
        private final Setting potions = bool("Wurftränke", true);
        private final Setting hideEmpty = bool("Leere ausblenden", false);

        public Consumables() {
            super("PvP-Vorrat", "Zeigt Totems, Äpfel, Perlen, Kristalle und Wurftränke im Inventar.", false);
            cat("PvP");
        }

        private List<Object[]> rows(MinecraftClient mc) {
            List<Object[]> r = new ArrayList<>();
            PlayerEntity p = mc.player;
            if (totems.bool()) {
                r.add(new Object[]{Items.TOTEM_OF_UNDYING, p == null ? 2 : count(p, Items.TOTEM_OF_UNDYING)});
            }
            if (gapples.bool()) {
                r.add(new Object[]{Items.GOLDEN_APPLE, p == null ? 8 : count(p, Items.GOLDEN_APPLE) + count(p, Items.ENCHANTED_GOLDEN_APPLE)});
            }
            if (pearls.bool()) {
                r.add(new Object[]{Items.ENDER_PEARL, p == null ? 16 : count(p, Items.ENDER_PEARL)});
            }
            if (crystals.bool()) {
                r.add(new Object[]{Items.END_CRYSTAL, p == null ? 4 : count(p, Items.END_CRYSTAL)});
            }
            if (potions.bool()) {
                r.add(new Object[]{Items.SPLASH_POTION, p == null ? 6 : count(p, Items.SPLASH_POTION)});
            }
            if (hideEmpty.bool() && p != null) {
                r.removeIf(o -> (Integer) o[1] == 0);
            }
            return r;
        }

        static int count(PlayerEntity p, Item item) {
            int n = 0;
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (s.isOf(item)) {
                    n += s.getCount();
                }
            }
            return n;
        }

        @Override
        public boolean isHud() {
            return true;
        }

        @Override
        public int hudWidth(MinecraftClient mc) {
            return 20 + mc.textRenderer.getWidth("x0000");
        }

        @Override
        public int hudHeight(MinecraftClient mc) {
            return Math.max(18, rows(mc).size() * 18);
        }

        @Override
        protected int defaultX(int sw, int sh) {
            return 4;
        }

        @Override
        protected int defaultY(int sw, int sh) {
            return sh / 2 - 40;
        }

        @Override
        public void renderHud(Gfx g, MinecraftClient mc, int x, int y) {
            int yy = y;
            for (Object[] row : rows(mc)) {
                int n = (Integer) row[1];
                g.drawItem(new ItemStack((Item) row[0]), x, yy);
                g.drawTextWithShadow(mc.textRenderer, "x" + n, x + 20, yy + 4, n > 0 ? 0xFFFFFFFF : 0xFFFF5555);
                yy += 18;
            }
        }
    }

    // ------------------------------------------------------------------ Perlen-Timer
    public static class PearlTimer extends TextHudModule {
        private final Setting cooldown = num("Cooldown (Ticks)", 20, 10, 100, 5);
        private final Setting hideReady = bool("Ausblenden wenn bereit", false);
        private long lastUse;
        private boolean useWasDown;

        public PearlTimer() {
            super("Perlen-Timer", "Zeigt die Wartezeit nach dem Werfen einer Enderperle.", false, 245);
            cat("PvP");
        }

        @Override
        public void tick(MinecraftClient mc) {
            if (mc.player == null) {
                return;
            }
            boolean down = mc.options.useKey.isPressed();
            boolean pearl = mc.player.getMainHandStack().isOf(Items.ENDER_PEARL)
                    || mc.player.getOffHandStack().isOf(Items.ENDER_PEARL);
            if (down && !useWasDown && pearl && mc.currentScreen == null && remainingMs() <= 0) {
                lastUse = System.currentTimeMillis();
            }
            useWasDown = down;
        }

        private long remainingMs() {
            return lastUse + cooldown.intValue() * 50L - System.currentTimeMillis();
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            long left = preview ? 600 : remainingMs();
            if (left > 0) {
                out.add("§cPerle: " + fmt(left / 1000.0, 1) + "s");
            } else if (!hideReady.bool()) {
                out.add("§aPerle: bereit");
            } else {
                out.add("");
            }
        }
    }

    // ------------------------------------------------------------------ Effekt-HUD
    public static class Effects extends TextHudModule {
        private final Setting max = num("Max. Zeilen", 8, 3, 12, 1);
        private final Setting sort = mode("Sortierung", "Dauer", "Dauer", "Name");

        public Effects() {
            super("Effekt-HUD", "Aktive Tränke und Effekte mit Restzeit.", false, 270);
            cat("PvP");
        }

        private static String time(int ticks) {
            int s = ticks / 20;
            return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
        }

        private static String roman(int level) {
            String[] r = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
            return level >= 1 && level <= r.length ? r[level - 1] : String.valueOf(level);
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview || mc.player == null) {
                out.add("Geschwindigkeit II 1:30");
                out.add("Stärke I 0:45");
                return;
            }
            List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
            if (sort.modeIndex() == 0) {
                list.sort(Comparator.comparingInt(StatusEffectInstance::getDuration));
            } else {
                list.sort(Comparator.comparing((StatusEffectInstance e) -> I18n.translate(e.getTranslationKey())));
            }
            int n = 0;
            for (StatusEffectInstance e : list) {
                if (n++ >= max.intValue()) {
                    break;
                }
                String t = e.getDuration() < 0 ? "∞" : time(e.getDuration());
                out.add(I18n.translate(e.getTranslationKey()) + " " + roman(e.getAmplifier() + 1) + " " + t);
            }
            if (out.isEmpty()) {
                out.add("§7Keine Effekte");
            }
        }
    }

    // ------------------------------------------------------------------ Low-HP
    public static class LowHealth extends Module {
        private final Setting hearts = num("Schwelle (Herzen)", 4, 1, 10, 1);
        private final Setting edge = bool("Roter Rand", true);

        public LowHealth() {
            super("Low-HP-Warnung", "Roter Rand und Hinweis, wenn dein Leben niedrig ist.", false);
            cat("PvP");
        }

        @Override
        public boolean isHud() {
            return true;
        }

        @Override
        public int hudWidth(MinecraftClient mc) {
            return 90;
        }

        @Override
        public int hudHeight(MinecraftClient mc) {
            return 10;
        }

        @Override
        protected int defaultX(int sw, int sh) {
            return sw / 2 - 45;
        }

        @Override
        protected int defaultY(int sw, int sh) {
            return sh / 2 - 60;
        }

        @Override
        public void renderHud(Gfx g, MinecraftClient mc, int x, int y) {
            boolean editor = mc.currentScreen != null && mc.currentScreen.getClass().getSimpleName().equals("HudEditorScreen");
            boolean low = mc.player != null && mc.player.isAlive() && mc.player.getHealth() <= hearts.intValue() * 2f;
            if (!low && !editor) {
                return;
            }
            double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0);
            if (low && edge.bool()) {
                int a = (int) (40 + 70 * pulse);
                int c = (a << 24) | 0xFF0000;
                int w = g.scaledWidth(), h = g.scaledHeight(), t = 14;
                g.fill(0, 0, w, t, c);
                g.fill(0, h - t, w, h, c);
                g.fill(0, t, t, h - t, c);
                g.fill(w - t, t, w, h - t, c);
            }
            g.drawCenteredTextWithShadow(mc.textRenderer, "Niedrige Leben!", x + 45, y, 0xFFFF5555);
        }
    }

    // ------------------------------------------------------------------ Spieler-Radar
    public static class NearbyPlayers extends TextHudModule {
        private final Setting radius = num("Radius (Blöcke)", 40, 10, 100, 10);
        private final Setting count = num("Max. Spieler", 5, 3, 10, 1);
        private final Setting health = bool("Leben zeigen", true);

        public NearbyPlayers() {
            super("Spieler in der Nähe", "Liste der Spieler in deiner Umgebung mit Abstand (nur geladene Spieler).", false, 295);
            cat("PvP");
        }

        @Override
        protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
            if (preview || mc.player == null || mc.world == null) {
                out.add("Steve 12m");
                out.add("Alex 31m");
                return;
            }
            List<AbstractClientPlayerEntity> list = new ArrayList<>();
            for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
                if (p != mc.player && mc.player.distanceTo(p) <= radius.intValue()) {
                    list.add(p);
                }
            }
            list.sort(Comparator.comparingDouble(p -> mc.player.distanceTo(p)));
            int n = 0;
            for (AbstractClientPlayerEntity p : list) {
                if (n++ >= count.intValue()) {
                    break;
                }
                String hp = health.bool() ? "  " + fmt(p.getHealth() / 2f, 1) + "♥" : "";
                out.add(p.getName().getString() + " " + Math.round(mc.player.distanceTo(p)) + "m" + hp);
            }
            if (out.isEmpty()) {
                out.add("§7Niemand in der Nähe");
            }
        }
    }
}
