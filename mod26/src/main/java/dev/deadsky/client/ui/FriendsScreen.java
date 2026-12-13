package dev.deadsky.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.deadsky.client.friends.HubApi;
import dev.deadsky.client.module.impl.RainbowGuiModule;
import dev.deadsky.client.util.Rainbow;
import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.gfx.DsScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

/** Freundesliste: Freunde hinzufuegen, in die eigene Welt einladen, Einladungen annehmen. */
public class FriendsScreen extends DsScreen {
    private final Screen parent;
    private EditBox codeField;
    private int codeX, codeY;
    private int shownVersion = -1;
    private int page;
    private final List<String> lines = new ArrayList<>();
    private int lineY;

    public FriendsScreen(Screen parent) {
        super(Component.literal("DeadSky Freunde"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        HubApi.refresh(Minecraft.getInstance());
        build();
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static JsonArray arr(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private void build() {
        clearWidgets();
        lines.clear();
        shownVersion = HubApi.version();
        JsonObject s = HubApi.snapshot();
        int left = width / 2 - 150;
        int y = 36;

        if (!HubApi.available()) {
            lines.add("Bitte den DeadSky-Launcher zum Starten benutzen.");
        } else if (!s.has("configured") || !s.get("configured").getAsBoolean()) {
            lines.add("Kein Hub eingetragen. Im Launcher unter Freunde die Hub-Adresse setzen.");
        } else if (!s.get("connected").getAsBoolean()) {
            lines.add("Nicht mit dem Hub verbunden: " + str(s, "error"));
        }

        if (s.has("me") && s.get("me").isJsonObject()) {
            JsonObject me = s.getAsJsonObject("me");
            String code = str(me, "code");
            lines.add("Dein Freundescode: " + code);
            addRenderableWidget(Gfx.button("Kopieren", left + 230, y + 16, 70, 18, () ->
                    Minecraft.getInstance().keyboardHandler.setClipboard(code)));
        }
        y += 40;

        codeX = left;
        codeY = y;
        codeField = new EditBox(font, left, y, 220, 18, Component.literal("Code"));
        codeField.setMaxLength(32);
        addRenderableWidget(codeField);
        addRenderableWidget(Gfx.button("Hinzufügen", left + 230, y, 70, 18, () -> {
            String c = codeField.getValue().trim();
            if (!c.isEmpty()) {
                HubApi.post("add", HubApi.obj("code", c), () -> codeField.setValue(""));
            }
        }));
        y += 26;

        List<Row> rows = new ArrayList<>();
        for (JsonElement e : arr(s, "invites")) {
            JsonObject o = e.getAsJsonObject();
            String iid = str(o, "iid");
            rows.add(new Row(str(o, "from") + " lädt dich ein: " + str(o, "world"), "Beitreten", null,
                    () -> join(iid), "Ablehnen", () -> HubApi.post("dismiss", HubApi.obj("iid", iid), null)));
        }
        for (JsonElement e : arr(s, "incoming")) {
            JsonObject o = e.getAsJsonObject();
            String id = str(o, "id");
            rows.add(new Row("Anfrage von " + str(o, "name"), "Annehmen", null,
                    () -> HubApi.post("accept", HubApi.obj("id", id), null), "Ablehnen",
                    () -> HubApi.post("decline", HubApi.obj("id", id), null)));
        }
        for (JsonElement e : arr(s, "friends")) {
            JsonObject o = e.getAsJsonObject();
            String id = str(o, "id");
            boolean online = o.has("online") && o.get("online").getAsBoolean();
            String world = str(o, "world");
            String label = (online ? "§a●§r " : "§7● ") + str(o, "name")
                    + (world.isEmpty() ? "" : " §8(" + world + ")");
            rows.add(new Row(label, "Einladen", online ? Boolean.TRUE : Boolean.FALSE,
                    () -> HubApi.invite(id), "Entfernen", () -> HubApi.post("remove", HubApi.obj("id", id), null)));
        }

        int perPage = Math.max(1, (height - y - 50) / 22);
        int pages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));
        lineY = y;
        for (int i = page * perPage; i < Math.min(rows.size(), (page + 1) * perPage); i++) {
            Row r = rows.get(i);
            final int ry = y;
            lines.add("@" + ry + "|" + r.label);
            addRenderableWidget(Gfx.button(r.main, left + 160, ry, 65, 18, () -> r.mainAction.run())).active = r.enabled == null || r.enabled;
            addRenderableWidget(Gfx.button(r.second, left + 230, ry, 70, 18, () -> r.secondAction.run()));
            y += 22;
        }
        if (rows.isEmpty()) {
            lines.add("@" + y + "|§7Noch keine Freunde – gib oben den Code eines Freundes ein.");
        }
        if (pages > 1) {
            addRenderableWidget(Gfx.button("<", left, height - 44, 20, 18, () -> { page--; build(); })).active = page > 0;
            addRenderableWidget(Gfx.button(">", left + 280, height - 44, 20, 18, () -> { page++; build(); })).active = page < pages - 1;
        }
        addRenderableWidget(Gfx.button("Zurück", width / 2 - 50, height - 24, 100, 18, this::onClose));
    }

    private void join(String iid) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            HubApi.setMessage("Zum Beitreten zuerst die aktuelle Welt verlassen.");
            return;
        }
        HubApi.post("join", HubApi.obj("iid", iid), () ->
                mc.setScreen(new JoinMultiplayerScreen(parent instanceof JoinMultiplayerScreen ? new net.minecraft.client.gui.screens.TitleScreen() : parent)));
    }

    @Override
    public void tick() {
        if (shownVersion != HubApi.version()) {
            String keep = codeField == null ? "" : codeField.getValue();
            build();
            if (codeField != null) {
                codeField.setValue(keep);
            }
        }
    }

    @Override
    protected void draw(Gfx ctx, int mouseX, int mouseY, float delta) {
        widgets(ctx, mouseX, mouseY, delta);
        int left = width / 2 - 150;
        Component title = RainbowGuiModule.active ? Rainbow.text("DeadSky Freunde") : Component.literal("§bDeadSky§r Freunde");
        ctx.drawCenteredTextWithShadow(font, title, width / 2, 12, 0xFFFFFFFF);
        int y = 36;
        for (String l : lines) {
            if (l.startsWith("@")) {
                int bar = l.indexOf('|');
                ctx.drawTextWithShadow(font, l.substring(bar + 1), left, Integer.parseInt(l.substring(1, bar)) + 5, 0xFFFFFFFF);
            } else {
                ctx.drawTextWithShadow(font, l, left, y + 5, 0xFFDDDDDD);
                y += 12;
            }
        }
        if (codeField != null && codeField.getValue().isEmpty() && !codeField.isFocused()) {
            ctx.drawTextWithShadow(font, "Freundescode eingeben", codeX + 4, codeY + 5, 0xFF777777);
        }
        String m = HubApi.message();
        if (!m.isEmpty()) {
            ctx.drawCenteredTextWithShadow(font, m, width / 2, height - 38, 0xFFFF8888);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private record Row(String label, String main, Boolean enabled, Runnable mainAction, String second, Runnable secondAction) {
    }
}
