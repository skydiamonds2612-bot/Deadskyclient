package dev.deadsky.client.ui;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.module.impl.RainbowGuiModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.gfx.DsScreen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** HUD-Editor: Elemente mit der Maus an die gewuenschte Stelle ziehen. Rechtsklick setzt zurueck. */
public class HudEditorScreen extends DsScreen {
    private final Screen parent;
    private Module dragging;
    private int grabX, grabY;
    private int guideX = -1, guideY = -1;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD bearbeiten"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private List<Module> elements() {
        List<Module> out = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m.isHud() && m.isEnabled()) {
                out.add(m);
            }
        }
        return out;
    }

    private int ex(Module m) {
        return m.hudX(client, width, height);
    }

    private int ey(Module m) {
        return m.hudY(client, width, height);
    }

    @Override
    protected void draw(Gfx ctx, int mouseX, int mouseY, float delta) {
        widgets(ctx, mouseX, mouseY, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        int accent = RainbowGuiModule.active ? Rainbow.argb(0f) : 0xFF6C5CE7;
        for (Module m : elements()) {
            int x = ex(m), y = ey(m), w = m.hudWidth(mc), h = m.hudHeight(mc);
            m.renderHud(ctx, mc, x, y);
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
            int c = m == dragging ? accent : hover ? 0xFFFFFFFF : 0x88FFFFFF;
            ctx.fill(x - 2, y - 2, x + w + 2, y - 1, c);
            ctx.fill(x - 2, y + h + 1, x + w + 2, y + h + 2, c);
            ctx.fill(x - 2, y - 2, x - 1, y + h + 2, c);
            ctx.fill(x + w + 1, y - 2, x + w + 2, y + h + 2, c);
            if (hover || m == dragging) {
                ctx.drawTextWithShadow(textRenderer, m.name, x, Math.max(0, y - 12), 0xFFFFFFFF);
            }
        }
        if (dragging != null) {
            if (guideX >= 0) {
                ctx.fill(guideX, 0, guideX + 1, height, 0xAAFFFFFF);
            }
            if (guideY >= 0) {
                ctx.fill(0, guideY, width, guideY + 1, 0xAAFFFFFF);
            }
        }
        Text title = RainbowGuiModule.active ? Rainbow.text("HUD bearbeiten") : Text.literal("§bHUD§r bearbeiten");
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                "Ziehen: verschieben (rastet an Rändern und anderen Elementen ein) · Rechtsklick: zurücksetzen · Esc: fertig", width / 2, 20, 0xFFB9B4E6);
        if (elements().isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                    "Keine HUD-Elemente aktiv. Im DeadSky-Menü unter HUD einschalten.", width / 2, height / 2, 0xFFFF8888);
        }
    }

    @Override
    protected boolean onClick(double mx, double my, int button) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<Module> list = elements();
        for (int i = list.size() - 1; i >= 0; i--) {
            Module m = list.get(i);
            int x = ex(m), y = ey(m);
            if (mx >= x && mx < x + m.hudWidth(mc) && my >= y && my < y + m.hudHeight(mc)) {
                if (button == 0) {
                    dragging = m;
                    grabX = (int) mx - x;
                    grabY = (int) my - y;
                } else if (button == 1) {
                    m.resetHudPos();
                    ModuleManager.save();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean onDrag(double mx, double my, int button, double dx, double dy) {
        if (dragging != null && button == 0) {
            MinecraftClient mc = MinecraftClient.getInstance();
            int x = (int) mx - grabX, y = (int) my - grabY;
            List<int[]> others = new ArrayList<>();
            for (Module o : elements()) {
                if (o != dragging) {
                    others.add(new int[]{ex(o), ey(o), o.hudWidth(mc), o.hudHeight(mc)});
                }
            }
            SnapHelper.Result r = SnapHelper.snap(x, y, dragging.hudWidth(mc), dragging.hudHeight(mc), width, height, others);
            dragging.setHudPos(r.x, r.y);
            guideX = r.lineX;
            guideY = r.lineY;
            return true;
        }
        return false;
    }

    @Override
    protected boolean onRelease(double mx, double my, int button) {
        if (dragging != null && button == 0) {
            dragging = null;
            guideX = guideY = -1;
            ModuleManager.save();
            return true;
        }
        return false;
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}
