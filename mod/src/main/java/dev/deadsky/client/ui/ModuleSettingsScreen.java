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

    private int top() {
        List<Setting> list = module.settings();
        int h = 44 + list.size() * ROW + 34;
        return Math.max(8, (height - h) / 2);
    }

    @Override
    protected void init() {
        int x = px();
        int y = top() + 40;
        for (Setting s : module.settings()) {
            final Setting st = s;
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
        int h = 44 + module.settings().size() * ROW + 34;
        g.fill(0, 0, width, height, 0x90000000);
        g.fill(x, t, x + PW, t + h, 0xEE0E0B1E);
        g.fill(x, t, x + PW, t + 2, RainbowGuiModule.active ? Rainbow.argb(0f) : 0xFF6C5CE7);
        g.drawTextWithShadow(textRenderer, module.name, x + 10, t + 10, 0xFFFFFFFF);
        g.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(module.description, PW - 20), x + 10, t + 22, 0xFF8A86B0);
        int y = t + 40;
        for (Setting s : module.settings()) {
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
