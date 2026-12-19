package com.gadomancyawakened;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Startup switches (config/gadomancyawakened-startup.toml), read once before anything registers. The switches, the ids
 * each one owns and what each needs are listed in {@code gadomancyawakened_switches.json}. A part that is off registers
 * nothing, and every recipe, loot table, tag entry, data map entry and research entry naming one of its ids is skipped
 * (see {@link GDConditions}). An id that no switch owns, such as the Aura Core, is always on.
 */
public final class GDSwitches {
    public static final ModConfigSpec SPEC;
    private static final Map<String, Switch> SWITCHES = new LinkedHashMap<>();
    private static final Map<String, String> OWNER = new HashMap<>();

    private record Switch(String name, ModConfigSpec.BooleanValue value, List<String> requires, String mod) {
    }

    static {
        JsonObject table;
        try (var in = GDSwitches.class.getResourceAsStream("/gadomancyawakened_switches.json")) {
            table = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException | NullPointerException ex) {
            throw new IllegalStateException("gadomancyawakened_switches.json is missing", ex);
        }
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        for (JsonElement s : table.getAsJsonArray("sections")) {
            JsonObject section = s.getAsJsonObject();
            b.comment(section.get("comment").getAsString()).push(section.get("name").getAsString());
            for (JsonElement e : section.getAsJsonArray("switches")) {
                JsonObject row = e.getAsJsonObject();
                String name = row.get("name").getAsString();
                List<String> requires = new ArrayList<>();
                if (row.has("requires")) {
                    row.getAsJsonArray("requires").forEach(r -> requires.add(r.getAsString()));
                }
                String mod = row.has("mod") ? row.get("mod").getAsString() : null;
                SWITCHES.put(name, new Switch(name, b.comment(row.get("what").getAsString()).define(name, true), List.copyOf(requires), mod));
                for (JsonElement id : row.getAsJsonArray("ids")) {
                    if (OWNER.put(id.getAsString(), name) != null) {
                        throw new IllegalStateException("Id " + id.getAsString() + " is in two switches");
                    }
                }
            }
            b.pop();
        }
        SPEC = b.build();
        for (Switch sw : SWITCHES.values()) {
            for (String r : sw.requires()) {
                if (!SWITCHES.containsKey(r)) {
                    throw new IllegalStateException("Switch " + sw.name() + " needs unknown switch " + r);
                }
            }
        }
    }

    private GDSwitches() {
    }

    /** Whether a switch is on, and every switch it needs. */
    public static boolean on(String name) {
        Switch sw = SWITCHES.get(name);
        if (sw == null) {
            throw new IllegalArgumentException("No switch named " + name);
        }
        if (SPEC.isLoaded() && !sw.value().get()) {
            return false;
        }
        for (String r : sw.requires()) {
            if (!on(r)) {
                return false;
            }
        }
        return sw.mod() == null || ModList.get().isLoaded(sw.mod());
    }

    /** Whether the thing with this id (a path in this mod's namespace) is on. Ids no switch owns are always on. */
    public static boolean idOn(String path) {
        String owner = OWNER.get(path);
        return owner == null || on(owner);
    }

    /** Whether the mod is loaded and its compat switch is on. */
    public static boolean compat(String mod) {
        return ModList.get().isLoaded(mod) && on(mod);
    }

    /** The switches that are off, by their own value or through one they need. */
    public static List<String> off() {
        return SWITCHES.keySet().stream().filter(n -> SWITCHES.get(n).mod() == null && !on(n)).toList();
    }

    /** Whether every switch is on, as the self tests and game tests expect. */
    public static boolean allOn() {
        return SWITCHES.values().stream().allMatch(sw -> !SPEC.isLoaded() || sw.value().get());
    }
}
