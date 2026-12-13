package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.TextHudModule;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingModule extends TextHudModule {
    public PingModule() {
        super("Ping", "Zeigt die Latenz zum Server (nur im Mehrspieler).", false, 52);
    }

    @Override
    protected void lines(Minecraft mc, List<String> out, boolean preview) {
        if (preview || mc.player == null) {
            out.add("Ping: 25 ms");
            return;
        }
        if (mc.getConnection() == null) {
            return;
        }
        PlayerInfo entry = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        if (entry != null) {
            out.add("Ping: " + entry.getLatency() + " ms");
        }
    }
}
