package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;

/** Wetter nur fuer dich (rein optisch). In 26.x gibt es noch keine Tageszeit-Aenderung, nur "Regen ausblenden". */
public final class ClientWorldModule extends Module {
    public static ClientWorldModule INSTANCE;
    private final Setting noRain = bool("Regen ausblenden", true);

    public ClientWorldModule() {
        super("Zeit und Wetter", "Blendet Regen und Gewitter nur optisch aus, und nur in einer eigenen Survival-Welt (nie auf Servern).", false);
        this.category = "Render";
        INSTANCE = this;
    }

    private static boolean allowed() {
        Minecraft mc = Minecraft.getInstance();
        return mc.isSameThread() && mc.hasSingleplayerServer() && mc.gameMode != null
                && mc.gameMode.getPlayerMode() == GameType.SURVIVAL;
    }

    public static boolean hideRain(Object world) {
        ClientWorldModule m = INSTANCE;
        return m != null && m.isEnabled() && m.noRain.bool() && allowed()
                && world == Minecraft.getInstance().level;
    }
}
