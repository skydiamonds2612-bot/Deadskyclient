package dev.deadsky.client;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.ui.ClickGuiScreen;
import dev.deadsky.client.ui.ScreenHooks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeadSkyClient implements ClientModInitializer {
    public static final String NAME = "DeadSky Client";
    public static final String VERSION = "v4";
    public static final Logger LOGGER = LoggerFactory.getLogger("DeadSky");

    public static KeyMapping menuKey;
    public static KeyMapping zoomKey;

    @Override
    public void onInitializeClient() {
        menuKey = dev.deadsky.client.gfx.KeyCompat.bind("key.deadsky.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        zoomKey = dev.deadsky.client.gfx.KeyCompat.bind("key.deadsky.zoom", GLFW.GLFW_KEY_C);

        dev.deadsky.client.util.CombatTracker.init();
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(ModuleManager::renderWorld);
        ModuleManager.init();

        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
        });
        ScreenHooks.register();
        ClientTickEvents.END_CLIENT_TICK.register(ScreenHooks::tick);
        Gfx.registerHud();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ModuleManager.shutdown());

        LOGGER.info("{} {} geladen", NAME, VERSION);
    }
}
