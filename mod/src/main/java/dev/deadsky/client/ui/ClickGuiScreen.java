package dev.deadsky.client.ui;

import dev.deadsky.client.DeadSkyClient;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.module.impl.RainbowGuiModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.MinecraftClient;
import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.gfx.DsScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** DeadSky-Menue (Rechts-Shift): Kategorien links, Funktionen als Schalter rechts. */
public class ClickGuiScreen extends DsScreen {
    private static final String[] CATEGORIES = {"Favoriten", "HUD", "Info", "PvP", "Bauen", "Render", "Bewegung"};
    private static int selected = 1;
    private static String query = "";
    private static final int W = 360, H = 262, SIDE = 90, ROW = 13, PER_PAGE = 15;

    private int px, py, page;

    public ClickGuiScreen() {
        super(Text.literal("DeadSky Client"));
    }

    @Override
    protected void init() {
        px = (width - W) / 2;
        py = (height - H) / 2;
        page = 0;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private List<Module> current() {
        List<Module> out = new ArrayList<>();
        String q = query.trim().toLowerCase(java.util.Locale.ROOT);
        for (Module m : ModuleManager.all()) {
            if (!q.isEmpty()) {
                if (m.name.toLowerCase(java.util.Locale.ROOT).contains(q)
                        || m.description.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    out.add(m);
                }
            } else if (selected == 0 ? ModuleManager.isFavorite(m.name) : m.category.equals(CATEGORIES[selected])) {
                out.add(m);
            }
        }
        return out;
    }

    private int accent() {
        return RainbowGuiModule.active ? Rainbow.argb(0f) : 0xFF6C5CE7;
    }

    @Override
    protected void draw(Gfx ctx, int mouseX, int mouseY, float delta) {
        widgets(ctx, mouseX, mouseY, delta);
        Ui.panel(ctx, px, py, W, H, accent());
        Ui.gradient(ctx, px + 3, py + 4, SIDE - 3, H - 8, 5, 0xFF1B1540, 0xFF100C26);

        Text title = RainbowGuiModule.active ? Rainbow.text("DeadSky") : Text.literal("§lDeadSky");
        ctx.drawTextWithShadow(textRenderer, title, px + 10, py + 10, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, DeadSkyClient.VERSION, px + 10, py + 22, 0xFF8A86B0);

        int y = py + 44;
        for (int i = 0; i < CATEGORIES.length; i++) {
            boolean sel = i == selected && query.isEmpty();
            boolean hover = inside(mouseX, mouseY, px + 4, y, SIDE - 8, 18);
            if (sel) {
                Ui.gradient(ctx, px + 6, y, SIDE - 12, 18, 4, 0xAA6C5CE7, 0x553B2FA0);
                Ui.round(ctx, px + 6, y + 3, 2, 12, 1, accent());
            } else if (hover) {
                Ui.round(ctx, px + 6, y, SIDE - 12, 18, 4, 0x22FFFFFF);
            }
            ctx.drawTextWithShadow(textRenderer, CATEGORIES[i], px + 14, y + 5, sel ? 0xFFFFFFFF : 0xFFAAA6D0);
            y += 20;
        }
        boolean rh = inside(mouseX, mouseY, px + 4, py + H - 76, SIDE - 8, 20);
        Ui.button(ctx, px + 6, py + H - 76, SIDE - 12, 20, 0xE17055, rh, true);
        ctx.drawCenteredTextWithShadow(textRenderer, "Replay", px + SIDE / 2, py + H - 70, 0xFFFFFFFF);
        boolean eh = inside(mouseX, mouseY, px + 4, py + H - 52, SIDE - 8, 20);
        Ui.button(ctx, px + 6, py + H - 52, SIDE - 12, 20, 0x6C5CE7, eh, true);
        ctx.drawCenteredTextWithShadow(textRenderer, "HUD-Editor", px + SIDE / 2, py + H - 46, 0xFFFFFFFF);
        boolean fh = inside(mouseX, mouseY, px + 4, py + H - 28, SIDE - 8, 20);
        Ui.button(ctx, px + 6, py + H - 28, SIDE - 12, 20, 0x00B894, fh, true);
        ctx.drawCenteredTextWithShadow(textRenderer, "Freunde", px + SIDE / 2, py + H - 22, 0xFFFFFFFF);

        List<Module> all = current();
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        List<Module> mods = all.subList(page * PER_PAGE, Math.min(all.size(), (page + 1) * PER_PAGE));
        int x0 = px + SIDE + 10, x1 = px + W - 10;
        int top = py + 12;
        int ry = top;
        for (Module m : mods) {
            boolean on = m.isEnabled();
            boolean hover = inside(mouseX, mouseY, x0, ry, x1 - x0, ROW - 1);
            Ui.gradient(ctx, x0, ry, x1 - x0, ROW - 1, 4, hover ? 0xFF2A2352 : 0xFF1F1943, hover ? 0xFF1C1640 : 0xFF151030);
            if (on) {
                Ui.round(ctx, x0, ry + 2, 2, ROW - 5, 1, accent());
            }
            ctx.drawTextWithShadow(textRenderer, m.name, x0 + 8, ry + 2, 0xFFFFFFFF);
            boolean hasSet = !m.settings().isEmpty();
            int dx = x0 + 8 + textRenderer.getWidth(m.name) + 8;
            int dw = x1 - (hasSet ? 92 : 52) - dx;
            if (dw > 24) {
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.description, dw), dx, ry + 2, 0xFF6F6A99);
            }
            if (hasSet) {
                ctx.drawTextWithShadow(textRenderer, "§7Einst.", x1 - 88, ry + 2, 0xFFFFFFFF);
            }
            ctx.drawTextWithShadow(textRenderer, "★", x1 - 48, ry + 2, ModuleManager.isFavorite(m.name) ? 0xFFFFD84D : 0xFF55507A);
            int tx = x1 - 34, ty = ry;
            Ui.toggle(ctx, tx, ty, on, accent());
            ry += ROW;
        }
        if (all.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, query.isEmpty() && selected == 0 ? "Noch keine Favoriten: auf den Stern bei einer Funktion klicken." : "Keine Funktionen.", x0, top, 0xFF8A86B0);
        }
        int sy = py + H - 44;
        Ui.round(ctx, x0, sy, 190, 14, 4, 0xFF1B1735);
        Ui.border(ctx, x0, sy, 190, 14, 4, query.isEmpty() ? 0xFF3A3560 : accent());
        ctx.drawTextWithShadow(textRenderer, query.isEmpty() ? "§8Suchen: einfach tippen ..." : query + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), x0 + 4, sy + 3, 0xFFFFFFFF);
        if (pages > 1) {
            int by = py + H - 24;
            Ui.button(ctx, x0, by, 18, 14, 0x6C5CE7, inside(mouseX, mouseY, x0, by, 18, 14), page > 0);
            ctx.drawCenteredTextWithShadow(textRenderer, "<", x0 + 9, by + 3, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, (page + 1) + " / " + pages, x0 + 48, by + 3, 0xFFB9B4E6);
            Ui.button(ctx, x0 + 78, by, 18, 14, 0x6C5CE7, inside(mouseX, mouseY, x0 + 78, by, 18, 14), page < pages - 1);
            ctx.drawCenteredTextWithShadow(textRenderer, ">", x0 + 87, by + 3, 0xFFFFFFFF);
        }
        ctx.drawTextWithShadow(textRenderer, "Rechtsklick: Einstellungen · Rechts-Shift: schließen", px + W - 205, py + H - 11, 0x66FFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected boolean onClick(double mx, double my, int button) {
        if (button == 1) {
            int x0r = px + SIDE + 10, x1r = px + W - 10, ryr = py + 12;
            List<Module> allr = current();
            int pagesr = Math.max(1, (allr.size() + PER_PAGE - 1) / PER_PAGE);
            int pg = Math.min(page, pagesr - 1);
            for (Module m : allr.subList(pg * PER_PAGE, Math.min(allr.size(), (pg + 1) * PER_PAGE))) {
                if (inside(mx, my, x0r, ryr, x1r - x0r, ROW - 1) && !m.settings().isEmpty()) {
                    MinecraftClient.getInstance().setScreen(new ModuleSettingsScreen(this, m));
                    return true;
                }
                ryr += ROW;
            }
        }
        if (button == 0) {
            int y = py + 44;
            for (int i = 0; i < CATEGORIES.length; i++) {
                if (inside(mx, my, px + 4, y, SIDE - 8, 18)) {
                    selected = i;
                    query = "";
                    page = 0;
                    return true;
                }
                y += 20;
            }
            if (inside(mx, my, px + 4, py + H - 28, SIDE - 8, 20)) {
                MinecraftClient.getInstance().setScreen(new FriendsScreen(this));
                return true;
            }
            if (inside(mx, my, px + 4, py + H - 76, SIDE - 8, 20)) {
                MinecraftClient.getInstance().setScreen(new ReplayScreen(this));
                return true;
            }
            if (inside(mx, my, px + 4, py + H - 52, SIDE - 8, 20)) {
                MinecraftClient.getInstance().setScreen(new HudEditorScreen(this));
                return true;
            }
            int x0 = px + SIDE + 10, x1 = px + W - 10, top = py + 12;
            List<Module> all = current();
            int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
            int by = py + H - 24;
            if (pages > 1 && inside(mx, my, x0, by, 18, 14) && page > 0) {
                page--;
                return true;
            }
            if (pages > 1 && inside(mx, my, x0 + 78, by, 18, 14) && page < pages - 1) {
                page++;
                return true;
            }
            int ry = top;
            for (Module m : all.subList(Math.min(page, pages - 1) * PER_PAGE,
                    Math.min(all.size(), (Math.min(page, pages - 1) + 1) * PER_PAGE))) {
                if (inside(mx, my, x1 - 52, ry, 16, ROW - 1)) {
                    ModuleManager.toggleFavorite(m.name);
                    return true;
                }
                if (inside(mx, my, x0, ry, x1 - x0, ROW - 1)) {
                    m.toggle();
                    return true;
                }
                ry += ROW;
            }
        }
        return false;
    }

    @Override
    protected boolean onKey(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
            query = "";
            page = 0;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            page = 0;
            return true;
        }
        char typed = 0;
        if (keyCode >= GLFW.GLFW_KEY_A && keyCode <= GLFW.GLFW_KEY_Z) {
            typed = (char) ('a' + keyCode - GLFW.GLFW_KEY_A);
        } else if (keyCode >= 48 && keyCode <= 57) {
            typed = (char) ('0' + keyCode - 48);
        } else if (keyCode == GLFW.GLFW_KEY_SPACE && !query.isEmpty()) {
            typed = ' ';
        } else if (keyCode == GLFW.GLFW_KEY_MINUS) {
            typed = '-';
        }
        if (typed != 0 && query.length() < 24) {
            query += typed;
            page = 0;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return false;
    }
}
