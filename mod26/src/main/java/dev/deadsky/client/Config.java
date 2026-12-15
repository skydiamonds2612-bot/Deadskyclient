package dev.deadsky.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Speichert, welche Module an sind und wo die HUD-Elemente liegen (config/deadsky.json). */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Data {
        public final Map<String, Boolean> enabled = new HashMap<>();
        public final Map<String, int[]> positions = new HashMap<>();
        public final Map<String, Map<String, String>> settings = new HashMap<>();
        public final java.util.List<String> favorites = new java.util.ArrayList<>();
    }

    private Config() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("deadsky.json");
    }

    public static Data load() {
        Data data = new Data();
        try (Reader reader = Files.newBufferedReader(file())) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null) {
                return data;
            }
            // Altes Format: flache Liste Name -> true/false
            JsonObject modules = root.has("modules") && root.get("modules").isJsonObject()
                    ? root.getAsJsonObject("modules") : root;
            for (Map.Entry<String, JsonElement> e : modules.entrySet()) {
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isBoolean()) {
                    data.enabled.put(e.getKey(), e.getValue().getAsBoolean());
                }
            }
            if (root.has("hud") && root.get("hud").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("hud").entrySet()) {
                    if (e.getValue().isJsonObject()) {
                        JsonObject o = e.getValue().getAsJsonObject();
                        if (o.has("x") && o.has("y")) {
                            data.positions.put(e.getKey(), new int[]{o.get("x").getAsInt(), o.get("y").getAsInt()});
                        }
                    }
                }
            }
            if (root.has("settings") && root.get("settings").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("settings").entrySet()) {
                    if (e.getValue().isJsonObject()) {
                        Map<String, String> m = new HashMap<>();
                        for (Map.Entry<String, JsonElement> v : e.getValue().getAsJsonObject().entrySet()) {
                            if (v.getValue().isJsonPrimitive()) {
                                m.put(v.getKey(), v.getValue().getAsString());
                            }
                        }
                        data.settings.put(e.getKey(), m);
                    }
                }
            }
            if (root.has("favorites") && root.get("favorites").isJsonArray()) {
                for (JsonElement e : root.getAsJsonArray("favorites")) {
                    if (e.isJsonPrimitive()) {
                        data.favorites.add(e.getAsString());
                    }
                }
            }
        } catch (Exception e) {
            // keine oder kaputte Datei: Standardwerte
        }
        return data;
    }

    public static void save(Data data) {
        JsonObject root = new JsonObject();
        JsonObject modules = new JsonObject();
        data.enabled.forEach(modules::addProperty);
        root.add("modules", modules);
        JsonObject hud = new JsonObject();
        data.positions.forEach((name, p) -> {
            JsonObject o = new JsonObject();
            o.addProperty("x", p[0]);
            o.addProperty("y", p[1]);
            hud.add(name, o);
        });
        root.add("hud", hud);
        JsonObject settings = new JsonObject();
        data.settings.forEach((module, values) -> {
            JsonObject o = new JsonObject();
            values.forEach(o::addProperty);
            settings.add(module, o);
        });
        root.add("settings", settings);
        com.google.gson.JsonArray fav = new com.google.gson.JsonArray();
        data.favorites.forEach(fav::add);
        root.add("favorites", fav);
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            DeadSkyClient.LOGGER.warn("Konnte deadsky.json nicht speichern", e);
        }
    }
}
