package dev.deadsky.client.ui;

import dev.deadsky.client.gfx.DsScreen;
import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import dev.deadsky.client.module.impl.RainbowGuiModule;
import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Einstellungen eines Moduls (Rechtsklick auf das Modul im DeadSky-Menue). */
public class ModuleSettingsScreen extends DsScreen {
    private static final int ROW = 24, PW = 260;
    private final Screen parent;
    private final Module module;

    public ModuleSettingsScreen(Screen parent, Module module) {
        super(Text.literal(module.name));
        this.parent = parent;
        this.module = module;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int px() {
        return (width - PW) / 2;
    }

    private static final String[] CH = {"Rot", "Gruen", "Blau", "Deckkraft"};

    private int rows() {
        int n = 0;
        for (Setting s : module.settings()) {
            n += s.type == Setting.Type.COLOR ? 5 : 1;
        }
        return n;
    }

    private int top() {
        int h = 44 + rows() * ROW + 34;
        return Math.max(8, (height - h) / 2);
    }

    @Override
    protected void init() {
        int x = px();
        int y = top() + 40;
        for (Setting s : module.settings()) {
            final Setting st = s;
            if (st.type == Setting.Type.COLOR) {
                for (int c = 0; c < 4; c++) {
                    final int ch = c;
                    addDrawableChild(Gfx.button("-", x + PW - 100, y, 20, 18, () -> st.adjustChannel(ch, -1)));
                    addDrawableChild(Gfx.button("+", x + PW - 30, y, 20, 18, () -> st.adjustChannel(ch, 1)));
                    y += ROW;
                }
                addDrawableChild(Gfx.button("Chroma: " + (st.chroma() ? "AN" : "AUS"), x + PW - 100, y, 90, 18, () -> {
                    st.toggleChroma();
                    rebuild();
                }));
                y += ROW;
                continue;
            }
            if (st.type == Setting.Type.NUM) {
                addDrawableChild(Gfx.button("-", x + PW - 100, y, 20, 18, () -> st.adjust(-1)));
                addDrawableChild(Gfx.button("+", x + PW - 30, y, 20, 18, () -> st.adjust(1)));
            } else {
                addDrawableChild(Gfx.button(st.display(), x + PW - 100, y, 90, 18, () -> {
                    st.cycle();
                    rebuild();
                }));
            }
            y += ROW;
        }
        addDrawableChild(Gfx.button("Fertig", x + PW / 2 - 50, y + 8, 100, 20, this::close));
    }

    private void rebuild() {
        clearChildren();
        init();
    }

    @Override
    protected void draw(Gfx g, int mouseX, int mouseY, float delta) {
        int x = px(), t = top();
        int h = 44 + rows() * ROW + 34;
        g.fill(0, 0, width, height, 0x90000000);
        g.fill(x, t, x + PW, t + h, 0xEE0E0B1E);
        g.fill(x, t, x + PW, t + 2, RainbowGuiModule.active ? Rainbow.argb(0f) : 0xFF6C5CE7);
        g.drawTextWithShadow(textRenderer, module.name, x + 10, t + 10, 0xFFFFFFFF);
        g.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(module.description, PW - 20), x + 10, t + 22, 0xFF8A86B0);
        int y = t + 40;
        for (Setting s : module.settings()) {
            if (s.type == Setting.Type.COLOR) {
                g.fill(x + PW - 124, y - 1, x + PW - 106, y + 17, 0xFFFFFFFF);
                g.fill(x + PW - 123, y, x + PW - 107, y + 16, 0xFF000000 | s.color());
                for (int c = 0; c < 4; c++) {
                    g.drawTextWithShadow(textRenderer, c == 0 ? s.name + " " + CH[c] : CH[c], x + 10, y + 5, 0xFFFFFFFF);
                    g.drawCenteredTextWithShadow(textRenderer, String.valueOf(s.channel(c)), x + PW - 55, y + 5, 0xFFB9B4E6);
                    y += ROW;
                }
                g.drawTextWithShadow(textRenderer, s.name, x + 10, y + 5, 0xFFFFFFFF);
                y += ROW;
                continue;
            }
            g.drawTextWithShadow(textRenderer, s.name, x + 10, y + 5, 0xFFFFFFFF);
            if (s.type == Setting.Type.NUM) {
                g.drawCenteredTextWithShadow(textRenderer, s.display(), x + PW - 55, y + 5, 0xFFB9B4E6);
            }
            y += ROW;
        }
        widgets(g, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}
