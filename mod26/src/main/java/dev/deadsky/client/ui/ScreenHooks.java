package dev.deadsky.client.ui;

import dev.deadsky.client.friends.HubApi;
import dev.deadsky.client.gfx.Gfx;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Fuegt dem Hauptmenue und dem Pausemenue die DeadSky-Knoepfe hinzu. */
public final class ScreenHooks {
    private ScreenHooks() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            Gfx.registerDarkMode(screen);
            Gfx.registerTitleBranding(screen);
            if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
                Screens.getWidgets(screen).add(Gfx.button("§bDeadSky§r Freunde", w - 112, 6, 106, 20,
                        () -> client.setScreen(new FriendsScreen(screen))));
                Screens.getWidgets(screen).add(Gfx.button("§bDeadSky§r Menü", w - 112, 30, 106, 20,
                        () -> client.setScreen(new ClickGuiScreen())));
            }
        });
    }

    public static void tick(Minecraft mc) {
        HubApi.tick(mc);
    }
}
